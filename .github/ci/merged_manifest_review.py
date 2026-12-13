"""Inspect AGP's merged release manifest, not just application source XML."""
import argparse
import json
from pathlib import Path
import xml.etree.ElementTree as ET
from manifest_policy import A, POLICY

MODULES = {
    "tv": ("launcher/app/src/main/AndroidManifest.xml", "com.gathin.tvhome"),
    "connect": ("launcher/connect/src/main/AndroidManifest.xml", "io.github.avers2604.mytv.connect"),
    "winter": ("addons/winter-cabin/app/src/main/AndroidManifest.xml", "io.github.tylerbuza.wintercabin"),
}
HIGH_RISK = {"android.permission."+x for x in (
    "RECORD_AUDIO","CAMERA","ACCESS_FINE_LOCATION","ACCESS_COARSE_LOCATION",
    "ACCESS_BACKGROUND_LOCATION","READ_CONTACTS","WRITE_CONTACTS","READ_CALL_LOG",
    "WRITE_CALL_LOG","READ_SMS","SEND_SMS","RECEIVE_SMS","READ_PHONE_STATE",
    "QUERY_ALL_PACKAGES","MANAGE_EXTERNAL_STORAGE","SYSTEM_ALERT_WINDOW",
    "WRITE_SECURE_SETTINGS","REQUEST_INSTALL_PACKAGES","READ_MEDIA_IMAGES",
    "READ_MEDIA_VIDEO","READ_MEDIA_AUDIO","READ_EXTERNAL_STORAGE","WRITE_EXTERNAL_STORAGE",
    "INTERNET","BLUETOOTH_SCAN","BLUETOOTH_CONNECT","BLUETOOTH_ADVERTISE")}
# Do not assume arbitrary library-declared permissions are signature protected.
PROTECTED = {"android.permission."+x for x in (
    "DUMP","BIND_ACCESSIBILITY_SERVICE","BIND_DREAM_SERVICE",
    "BIND_NOTIFICATION_LISTENER_SERVICE","BIND_QUICK_SETTINGS_TILE","WRITE_SECURE_SETTINGS")}
KINDS = {"activity","activity-alias","service","receiver","provider"}

def inspect(root, module):
    path, namespace = MODULES[module]
    platform, other, exports = POLICY[path]
    expected_permissions = {"android.permission."+x for x in platform} | other
    expected_exports = {namespace+name: None if permission is None else "android.permission."+permission
                        for name,permission in exports.items()}
    perms = {e.get(A+"name") for e in root if e.tag.startswith("uses-permission")}
    if None in perms:
        raise ValueError("Unnamed permission")
    app = root.find("application")
    if app is None:
        raise ValueError("Missing application")
    errors = []
    if app.get(A+"allowBackup") != "false" or app.get(A+"usesCleartextTraffic") != "false":
        errors.append("Backup or cleartext policy drift")
    if app.get(A+"debuggable") == "true" or app.get(A+"testOnly") == "true":
        errors.append("Debug/test release manifest")
    added = perms-expected_permissions
    for permission in sorted(added & HIGH_RISK):
        errors.append("Unexpected high-impact permission: "+permission)
    reviewed_permissions = set()
    dynamic_suffix = ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
    for permission in sorted(added):
        if not permission.endswith(dynamic_suffix):
            continue
        declarations = [node for node in root.findall("permission") if node.get(A+"name")==permission]
        package = root.get("package")
        if (not package or permission!=package+dynamic_suffix or len(declarations)!=1
                or declarations[0].get(A+"protectionLevel")!="signature"):
            errors.append("Invalid AndroidX receiver protection: "+permission)
        else:
            reviewed_permissions.add(permission)
    actual = {}
    reviewed_exports = set()
    components = []
    for element in app:
        if element.tag not in KINDS:
            continue
        name=element.get(A+"name")
        if not name:
            raise ValueError("Unnamed component")
        if name.startswith("."):
            name=namespace+name
        elif "." not in name:
            name=namespace+"."+name
        exported=element.get(A+"exported")
        permission=element.get(A+"permission",app.get(A+"permission"))
        # Target >=31 mandates explicit exported for filtered activities/services/receivers.
        # Providers at this target default false; do not treat absent as an approval.
        if exported not in ("true","false",None):
            errors.append("Unresolved exported attribute: "+name)
        if exported is None and element.find("intent-filter") is not None:
            errors.append("Implicit export with intent filter: "+name)
        if exported=="true":
            actual[name]=permission
            if name=="androidx.profileinstaller.ProfileInstallReceiver":
                if element.tag!="receiver" or permission!="android.permission.DUMP":
                    errors.append("ProfileInstallReceiver protection changed")
                else:
                    reviewed_exports.add(name)
            if name not in expected_exports and permission not in PROTECTED:
                errors.append("Unreviewed exported component: "+name)
            if element.tag=="provider" and element.get(A+"grantUriPermissions")=="true":
                errors.append("Exported provider grants URI access: "+name)
        components.append({"name":name,"kind":element.tag,"exported":exported,
            "permission":permission,"readPermission":element.get(A+"readPermission"),
            "writePermission":element.get(A+"writePermission"),
            "grantUriPermissions":element.get(A+"grantUriPermissions"),
            "enabled":element.get(A+"enabled")})
    for name, permission in expected_exports.items():
        if name not in actual or actual[name]!=permission:
            errors.append("Expected exported component/protection changed: "+name)
    return {"module":module,"scope":"AGP merged release manifest before APK packaging",
            "permissions":sorted(perms),"addedPermissions":sorted(added),
            "missingSourcePermissions":sorted(expected_permissions-perms),
            "addedExportedComponents":sorted(set(actual)-set(expected_exports)),
            "components":sorted(components,key=lambda x:x["name"]),
            "reviewedPermissions":sorted(reviewed_permissions),
            "reviewedExportedComponents":sorted(reviewed_exports),
            "errors":errors,"status":"blocked" if errors else "review-required" if
            (added-reviewed_permissions or set(actual)-set(expected_exports)-reviewed_exports) else "policy-passed"}

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--module",required=True,choices=MODULES)
    parser.add_argument("--manifest",required=True,type=Path)
    parser.add_argument("--output",required=True,type=Path)
    args=parser.parse_args()
    report=inspect(ET.parse(args.manifest).getroot(),args.module)
    args.output.parent.mkdir(parents=True,exist_ok=True)
    args.output.write_text(json.dumps(report,indent=2)+"\n")
    print(json.dumps({key:report[key] for key in ("module","status","addedPermissions","addedExportedComponents","reviewedPermissions","reviewedExportedComponents","errors")}))
    if report["errors"]:
        raise SystemExit("Merged manifest security policy failed")
if __name__=="__main__":
    main()
