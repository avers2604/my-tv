"""Source-manifest security regression guard. Not a merged APK manifest audit."""
import pathlib
import xml.etree.ElementTree as ET

ROOT=pathlib.Path(__file__).resolve().parents[2]
A="{http://schemas.android.com/apk/res/android}"
POLICY={
    "launcher/app/src/main/AndroidManifest.xml":(
        {"INTERNET","FOREGROUND_SERVICE","FOREGROUND_SERVICE_CONNECTED_DEVICE","CHANGE_NETWORK_STATE",
         "REQUEST_INSTALL_PACKAGES","ACCESS_NETWORK_STATE","MODIFY_AUDIO_SETTINGS","ACCESS_WIFI_STATE",
         "READ_TV_LISTINGS","ACCESS_FINE_LOCATION","WRITE_SECURE_SETTINGS","RECEIVE_BOOT_COMPLETED"},
        {"yandex.tv.permission.ACCESS_TV_SOURCE"},
        {".MainActivity":None,".InputsRequestActivity":None,".AppLaunchActivity":None,
         ".HomeKeyService":"BIND_ACCESSIBILITY_SERVICE",".ClockDream":"BIND_DREAM_SERVICE",
         ".ThemeProvider":"WRITE_SECURE_SETTINGS",".GuardRevival":"BIND_NOTIFICATION_LISTENER_SERVICE",
         ".GuardConfig":"WRITE_SECURE_SETTINGS"}),
    "launcher/connect/src/main/AndroidManifest.xml":(
        {"INTERNET","BLUETOOTH","BLUETOOTH_CONNECT","CAMERA"},set(),
        {".ConnectActivity":None,".RemoteWidgetConfigActivity":None,
         ".RemoteTileService":"BIND_QUICK_SETTINGS_TILE"}),
    "addons/winter-cabin/app/src/main/AndroidManifest.xml":(
        set(),set(),{".CabinActivity":None,".WinterCabinDream":"BIND_DREAM_SERVICE"})
}
def validate(root,policy):
    platform,other,allowed=policy
    expected={"android.permission."+x for x in platform}|other
    actual={e.get(A+"name") for e in root if e.tag.startswith("uses-permission")}
    if actual!=expected:
        raise ValueError("Permission drift: "+str(actual^expected))
    app=root.find("application")
    if app is None or app.get(A+"allowBackup")!="false" or app.get(A+"usesCleartextTraffic")!="false":
        raise ValueError("Backup or cleartext policy drift")
    actual_export={}
    for e in app:
        if e.tag not in ("activity","activity-alias","service","receiver","provider"):
            continue
        name=e.get(A+"name")
        exported=e.get(A+"exported")
        if exported not in ("true","false"):
            raise ValueError("Missing explicit exported: "+str(name))
        if exported=="true":
            actual_export[name]=e.get(A+"permission")
        if e.tag=="provider" and exported=="true" and e.get(A+"grantUriPermissions")=="true":
            raise ValueError("Exported provider grants URI access")
    wanted={name:None if perm is None else "android.permission."+perm for name,perm in allowed.items()}
    if actual_export!=wanted:
        raise ValueError("Exported component or permission drift: "+str(actual_export))
    return True

def main():
    for path,policy in POLICY.items():
        validate(ET.parse(ROOT/path).getroot(),policy)
        print("Source manifest OK:",path)
if __name__=="__main__":
    main()
