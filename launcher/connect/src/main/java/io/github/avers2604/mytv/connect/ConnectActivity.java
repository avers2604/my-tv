package io.github.avers2604.mytv.connect;

import android.app.Activity;
import android.content.Intent;
import io.github.avers2604.mytv.protocol.ConnectQr;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.Map;

/** Foreground discovery, saved identity book and temporary approved control. */
public final class ConnectActivity extends Activity {
    private static final String TYPE = "_mytvconnect._tcp.";
    private static final int LIMIT = 32;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, NsdServiceInfo> names = new LinkedHashMap<>();
    private NsdManager.ResolveListener resolving;
    private Runnable resolveDeadline;
    private NsdManager nsd;
    private NativeRemoteDiscovery nativeDiscovery;
    private NativePairingDialog nativePairing;
    private NativeRemoteDialog nativeRemote;
    private HidRemoteDialog hidRemote;
    private static final int HID_PERMISSION=701;
    private NsdManager.DiscoveryListener discovery;
    private TextView status, savedTitle;
    private LinearLayout devices, savedDevices;
    private SavedTv reconnectTarget, connectedTv;
    private boolean recovering;
    private final ConnectRecovery recovery = new ConnectRecovery();
    private Button scan;
    private LinearLayout controls;
    private boolean commandBusy;
    private boolean started;
    private final Runnable timeout = () -> stopDiscovery(R.string.scan_finished);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        nsd = (NsdManager) getSystemService(Context.NSD_SERVICE);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setDescendantFocusability(android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS);
        scroll.setClipToPadding(false);
        scroll.setBackground(ConnectUi.page(this));
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24), dp(24), dp(24), dp(24));
        scroll.addView(layout,new ScrollView.LayoutParams(-1,-2));
        int columns=ConnectLayoutPolicy.columns(getResources().getConfiguration().screenWidthDp,
                getResources().getConfiguration().fontScale);
        LinearLayout header=new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.ImageView logo=new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.connect_ic_tv);
        logo.setColorFilter(0xffb9e5ff);
        logo.setPadding(dp(12),dp(12),dp(12),dp(12));
        logo.setBackground(ConnectUi.panel(this));
        logo.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        header.addView(logo,new LinearLayout.LayoutParams(dp(54),dp(54)));
        LinearLayout heading=new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams headingLp=new LinearLayout.LayoutParams(0,-2,1);
        headingLp.setMarginStart(dp(14));
        header.addView(heading,headingLp);
        TextView title=label(30,0xfff4f8ff);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));
        title.setText(R.string.app_name);
        title.setPadding(0,0,0,0);
        heading.addView(title);
        TextView hint=label(15,0xffb9cde0);
        hint.setPadding(0,dp(3),0,0);
        hint.setText(R.string.connect_subtitle);
        heading.addView(hint);
        ConnectUi.full(layout,header);
        scan = new Button(this);
        scan.setText(R.string.scan);
        scan.setOnClickListener(v -> {
            if (discovery == null) startDiscovery(); else stopDiscovery(R.string.scan_finished);
        });

        Button nativeScan = new Button(this);
        nativeScan.setText(R.string.native_title);
        nativeScan.setOnClickListener(v -> {
            cancelResolve(); stopDiscovery(R.string.ready); disconnect();
            if (nativeDiscovery != null) nativeDiscovery.close();
            nativeDiscovery = NativeRemoteDiscovery.show(this, this::nativeSelected);
        });

        Button nativePair=new Button(this);
        nativePair.setText(R.string.native_pair_title);
        nativePair.setOnClickListener(v->{
            cancelResolve();stopDiscovery(R.string.ready);disconnect();
            if(nativeDiscovery!=null){nativeDiscovery.close();nativeDiscovery=null;}
            if(nativePairing!=null)nativePairing.close();
            nativePairing=NativePairingDialog.show(this, "", this::openNativeRemote);
        });

        Button nativeControl=new Button(this);
        nativeControl.setText(R.string.native_control_title);
        nativeControl.setOnClickListener(v->{
            cancelResolve();stopDiscovery(R.string.ready);disconnect();
            if(nativeDiscovery!=null){nativeDiscovery.close();nativeDiscovery=null;}
            if(nativePairing!=null){nativePairing.close();nativePairing=null;}
            if(nativeRemote!=null)nativeRemote.close();
            nativeRemote=NativeRemoteDialog.show(this);
        });

        Button tileConfig=new Button(this);tileConfig.setText(R.string.tile_settings);
        tileConfig.setOnClickListener(v->startActivity(new Intent(this,RemoteTileActivity.class)
            .putExtra(RemoteTileActivity.CONFIGURE,true)));

        Button hid=new Button(this);hid.setText(R.string.hid_title);
        hid.setOnClickListener(v->openHid());
        Button probe=new Button(this);
        probe.setText(R.string.probe_title);
        probe.setOnClickListener(v->showProbe("", 0));

        Button qr = new Button(this);
        qr.setText(R.string.qr_scan);
        qr.setOnClickListener(v -> scanQr());

        Button networkHelp = new Button(this);
        networkHelp.setText(R.string.network_help_title);
        networkHelp.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.network_help_title).setMessage(R.string.network_help_text)
                .setPositiveButton(android.R.string.ok,null).show());


        ConnectUi.card(scan,R.drawable.connect_ic_tv,true);
        ConnectUi.text(scan,R.string.scan,R.string.connect_scan_description);
        ConnectUi.full(layout,scan);
        status=label(15,0xffd0e4f4);
        status.setText(R.string.ready);
        status.setPadding(dp(14),dp(12),dp(14),dp(12));
        status.setBackground(ConnectUi.panel(this));
        status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ConnectUi.full(layout,status);
        // Keep discovered devices and active controls next to the search action, not below all tools.
        savedTitle=label(18,0xffedf5ff);
        savedTitle.setText(R.string.saved_title);
        layout.addView(savedTitle);
        savedDevices=new LinearLayout(this);savedDevices.setOrientation(LinearLayout.VERTICAL);
        layout.addView(savedDevices);
        devices=new LinearLayout(this);devices.setOrientation(LinearLayout.VERTICAL);
        layout.addView(devices);
        controls=new LinearLayout(this);controls.setOrientation(LinearLayout.VERTICAL);
        layout.addView(controls);
        renderSaved();

        addSection(layout,R.string.connect_section_devices);
        styleAction(nativeScan,R.drawable.connect_ic_search,R.string.native_title,R.string.connect_native_description);
        styleAction(nativePair,R.drawable.connect_ic_link,R.string.native_pair_title,R.string.connect_pair_description);
        styleAction(nativeControl,R.drawable.connect_ic_remote,R.string.native_control_title,R.string.connect_remote_description);
        styleAction(qr,R.drawable.connect_ic_qr,R.string.qr_scan,R.string.connect_qr_description);
        ConnectUi.grid(layout,columns,nativeScan,nativePair,nativeControl,qr);
        addSection(layout,R.string.connect_section_tools);
        styleAction(tileConfig,R.drawable.connect_ic_tiles,R.string.tile_settings,R.string.connect_tile_description);
        styleAction(hid,R.drawable.connect_ic_bluetooth,R.string.hid_title,R.string.connect_hid_description);
        styleAction(probe,R.drawable.connect_ic_check,R.string.probe_title,R.string.connect_probe_description);
        styleAction(networkHelp,R.drawable.connect_ic_network,R.string.network_help_title,R.string.connect_network_description);
        ConnectUi.grid(layout,columns,tileConfig,hid,probe,networkHelp);
        setContentView(scroll);
    }

    private void addSection(LinearLayout parent,int title) {
        TextView text=label(18,0xffdfecf8);
        text.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));
        text.setText(title);
        parent.addView(text);
    }

    private void styleAction(Button button,int icon,int title,int description) {
        ConnectUi.card(button,icon,false);
        ConnectUi.text(button,title,description);
    }

    private void openHid(){
        if(android.os.Build.VERSION.SDK_INT<28){status.setText(R.string.hid_unsupported);return;}
        if(android.os.Build.VERSION.SDK_INT>=31&&checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
            !=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.BLUETOOTH_CONNECT},HID_PERMISSION);return;
        }
        if(!started)return;
        cancelResolve();stopDiscovery(R.string.ready);disconnect();
        if(nativeDiscovery!=null){nativeDiscovery.close();nativeDiscovery=null;}
        if(nativePairing!=null){nativePairing.close();nativePairing=null;}
        if(nativeRemote!=null){nativeRemote.close();nativeRemote=null;}
        if(hidRemote!=null)hidRemote.close();
        hidRemote=HidRemoteDialog.show(this);
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==HID_PERMISSION){
            if(results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED){
                if(started)openHid();
            }else status.setText(R.string.hid_permission);
        }
    }

    private void nativeSelected(String address){
        if(!started)return;
        nativeDiscovery=null;
        NativePairedTv store=new NativePairedTv(this);
        if(ConnectIdentity.parse(store.pin(address))!=null){
            openNativeRemote(address);
        }else{
            if(nativePairing!=null)nativePairing.close();
            nativePairing=NativePairingDialog.show(this,address,this::openNativeRemote);
        }
    }

    private void openNativeRemote(String address){
        if(!started)return;
        if(nativePairing!=null){nativePairing.close();nativePairing=null;}
        if(nativeRemote!=null)nativeRemote.close();
        nativeRemote=NativeRemoteDialog.show(this,address);
    }

    @SuppressWarnings("deprecation")
    private void scanQr() {
        cancelResolve();
        stopDiscovery(R.string.ready);
        try {
            new IntentIntegrator(this)
                    .setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
                    .setPrompt(getString(R.string.qr_prompt))
                    .setBeepEnabled(false).setBarcodeImageEnabled(false)
                    .setTimeout(60_000L).initiateScan();
        } catch (RuntimeException unavailable) {
            status.setText(R.string.qr_error);
        }
    }

    @Override @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result == null) { super.onActivityResult(requestCode, resultCode, data); return; }
        if (result.getContents() == null) return;
        ConnectQr qr = ConnectQr.parse(result.getContents());
        if (qr == null) { status.setText(R.string.qr_error); return; }
        // Scan only fills the review form; the user explicitly confirms before network I/O.
        showProbe(qr.address, qr.port, qr.fingerprint);
    }

    private ConnectProbe activeProbe;

    private java.util.List<SavedTv> saved() {
        return SavedTv.read(getSharedPreferences("connect_identity_book", MODE_PRIVATE)
                .getStringSet("identities", java.util.Collections.emptySet()));
    }

    private SavedTv findSaved(String fingerprint) {
        byte[] bytes = ConnectIdentity.parse(fingerprint);
        if (bytes == null) return null;
        String canonical = ConnectIdentity.hex(bytes);
        for (SavedTv tv : saved()) if (tv.pin.equals(canonical)) return tv;
        return null;
    }

    private void store(java.util.Set<String> records) {
        getSharedPreferences("connect_identity_book", MODE_PRIVATE).edit().putStringSet("identities", records).apply();
        renderSaved();
    }

    private void renderSaved() {
        savedDevices.removeAllViews();
        java.util.List<SavedTv> entries=saved();
        savedTitle.setVisibility(entries.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
        for (SavedTv tv : entries) {
            Button button = new Button(this);
            ConnectUi.card(button,R.drawable.connect_ic_tv,false); button.setText(tv.name);
            button.setOnClickListener(v -> savedMenu(tv));
            ConnectUi.full(savedDevices,button);
        }
    }

    private void savedMenu(SavedTv tv) {
        String[] rows = {getString(R.string.saved_find), getString(R.string.saved_manual),
                getString(R.string.saved_rename), getString(R.string.saved_forget)};
        new android.app.AlertDialog.Builder(this).setTitle(tv.name).setItems(rows,(d,w)->{
            if (w == 0) {
                cancelResolve(); stopDiscovery(R.string.ready); disconnect();
                reconnectTarget = tv; startDiscovery();
            } else if (w == 1) {
                cancelResolve(); stopDiscovery(R.string.ready);
                showProbe("",0,tv.pin,true);
            } else if (w == 2) askSave(tv.pin,tv.name);
            else new android.app.AlertDialog.Builder(this).setMessage(R.string.saved_forget_confirm)
                    .setPositiveButton(android.R.string.ok,(x,y)->{
                        cancelResolve(); stopDiscovery(R.string.ready); disconnect();
                        new ConnectGrantVault(this).forget(tv.pin); store(SavedTv.forget(saved(),tv.pin));
                        status.setText(R.string.ready);
                    }).setNegativeButton(android.R.string.cancel,null).show();
        }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void askSave(String fingerprint,String existingName) {
        android.widget.EditText name = new android.widget.EditText(this);
        name.setSingleLine(true); name.setHint(R.string.saved_name);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        name.setText(existingName);
        new android.app.AlertDialog.Builder(this).setTitle(R.string.saved_save)
            .setView(name).setPositiveButton(android.R.string.ok,(d,w)->{
                SavedTv tv = SavedTv.of(name.getText().toString(),fingerprint);
                java.util.Set<String> records = SavedTv.save(saved(),tv);
                if (records == null) android.widget.Toast.makeText(this,R.string.saved_invalid,android.widget.Toast.LENGTH_LONG).show();
                else store(records);
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void offerSave(String fingerprint) {
        byte[] bytes = ConnectIdentity.parse(fingerprint);
        if (bytes == null) return;
        String canonical = ConnectIdentity.hex(bytes);
        for (SavedTv tv : saved()) if (tv.pin.equals(canonical)) return;
        askSave(canonical, "");
    }
    private void showProbe(String selectedAddress, int selectedPort) {
        showProbe(selectedAddress, selectedPort, "", false);
    }

    private void showProbe(String selectedAddress, int selectedPort, String selectedPin){
        showProbe(selectedAddress, selectedPort, selectedPin, false);
    }

    private void showProbe(String selectedAddress, int selectedPort, String selectedPin, boolean lockedPin){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),dp(8));
        android.widget.EditText address=new android.widget.EditText(this),port=new android.widget.EditText(this),pin=new android.widget.EditText(this);
        address.setHint(R.string.probe_address);address.setSingleLine(true);
        port.setHint(R.string.probe_port);port.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        pin.setHint(R.string.probe_pin);pin.setSingleLine(true);
        address.setText(selectedAddress);
        pin.setText(selectedPin);
        if (lockedPin) pin.setEnabled(false);
        if (selectedPort > 0) port.setText(Integer.toString(selectedPort));
        android.widget.EditText code = new android.widget.EditText(this);
        code.setHint(R.string.pair_code); code.setSingleLine(true);
        code.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        form.addView(address);form.addView(port);form.addView(pin);form.addView(code);
        android.widget.CheckBox remember = new android.widget.CheckBox(this);
        remember.setText(R.string.trust_remember);
        remember.setVisibility(lockedPin ? android.view.View.VISIBLE : android.view.View.GONE);
        form.addView(remember);
        android.widget.CheckBox resume = new android.widget.CheckBox(this);
        resume.setText(R.string.trust_resume);
        boolean hasGrant = lockedPin && new ConnectGrantVault(this).has(selectedPin);
        resume.setVisibility(hasGrant ? android.view.View.VISIBLE : android.view.View.GONE);
        form.addView(resume);
        resume.setOnCheckedChangeListener((b,on)->{
            code.setEnabled(!on);remember.setEnabled(!on);
            if(on)remember.setChecked(false);
        });
        new android.app.AlertDialog.Builder(this).setTitle(R.string.probe_title)
            .setMessage(R.string.probe_help).setView(form).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,w)->{
                disconnect();
                ConnectProbe probe=new ConnectProbe();activeProbe=probe;
                String ip=address.getText().toString().trim(),number=port.getText().toString().trim(),fingerprint=pin.getText().toString().trim();
                String pairing = code.getText().toString();
                boolean resumeRequested = hasGrant && resume.isChecked();
                boolean rememberRequested = lockedPin && remember.isChecked() && !resumeRequested && !pairing.isEmpty();
                boolean pairingRequested = resumeRequested || !pairing.isEmpty();
                status.setText(resumeRequested ? R.string.trust_connecting : pairingRequested ? R.string.pair_wait : R.string.probe_running);
                Runnable deadline=probe::close;main.postDelayed(deadline,pairingRequested ? 70000 : 10000);
                new Thread(()->{
                    boolean ok=false;
                    boolean grantStored = false;
                    try{
                        int portNumber=Integer.parseInt(number);
                        ConnectGrantVault vault=new ConnectGrantVault(this);
                        if(resumeRequested){
                            String grant=vault.read(fingerprint);
                            ok=grant!=null&&probe.resume(ip,portNumber,fingerprint,grant);
                        }else if(rememberRequested){
                            ok=probe.remember(ip,portNumber,fingerprint,pairing);
                            String grant=probe.takeGrant();
                            if(ok&&grant!=null)grantStored=vault.save(fingerprint,grant);
                        }else ok=pairingRequested ? probe.pair(ip,portNumber,fingerprint,pairing) : probe.check(ip,portNumber,fingerprint);
                    }catch(Exception ignored){}
                    final boolean verified=ok;
                    final boolean remembered=grantStored;
                    main.post(()->{
                        main.removeCallbacks(deadline);
                        if(activeProbe!=probe)return;
                        if (verified && pairingRequested && started) {
                            connectedTv = resumeRequested || remembered ? findSaved(fingerprint) : null;
                            recovery.connected(connectedTv != null);
                            status.setText(rememberRequested ? (remembered ? R.string.trust_saved : R.string.trust_not_saved) : R.string.pair_connected);
                            showControls(probe);
                            offerSave(fingerprint);
                        } else {
                            disconnect();
                            if(started) {
                                status.setText(verified?R.string.probe_ok:resumeRequested?R.string.trust_failed:R.string.probe_error);
                                if (verified) offerSave(fingerprint);
                            }
                        }
                    });
                },"MyTV-phone-probe").start();
            }).show();
    }
    private android.app.AlertDialog catalogDialog;

    private void disconnect() {
        if(catalogDialog!=null){catalogDialog.dismiss();catalogDialog=null;}
        if(activeProbe!=null){activeProbe.close();activeProbe=null;}
        commandBusy=false;
        connectedTv=null;
        recovery.clear();
        if(controls!=null)controls.removeAllViews();
    }

    private void showControls(ConnectProbe probe) {
        controls.removeAllViews();
        String[] ids={"mytv:volume_down","mytv:mute","mytv:volume_up"};
        int[] labels={R.string.pair_volume_down,R.string.pair_mute,R.string.pair_volume_up};
        for(int i=0;i<ids.length;i++){
            String action=ids[i];Button b=new Button(this);ConnectUi.card(b,0,false);b.setText(labels[i]);
            b.setOnClickListener(v->send(probe,action));ConnectUi.full(controls,b);
        }
        if(connectedTv!=null){
            Button catalog=new Button(this);ConnectUi.card(catalog,R.drawable.connect_ic_tiles,false);catalog.setText(R.string.tv_catalog_title);
            catalog.setOnClickListener(v->loadCatalog(probe));ConnectUi.full(controls,catalog);
        }
        Button end=new Button(this);ConnectUi.card(end,0,false);end.setText(R.string.pair_disconnect);
        end.setOnClickListener(v->{disconnect();status.setText(R.string.ready);});ConnectUi.full(controls,end);
    }

    private void loadCatalog(ConnectProbe probe){
        if(commandBusy||!started||activeProbe!=probe)return;
        commandBusy=true;status.setText(R.string.tv_catalog_loading);
        Runnable deadline=probe::close;main.postDelayed(deadline,7000);
        new Thread(()->{
            java.util.List<io.github.avers2604.mytv.protocol.ConnectCatalog.Entry> entries=null;
            boolean ok=false;
            try{entries=probe.catalog();ok=true;}catch(Exception ignored){}
            final java.util.List<io.github.avers2604.mytv.protocol.ConnectCatalog.Entry> list=entries;
            final boolean complete=ok;
            main.post(()->{
                main.removeCallbacks(deadline);
                if(activeProbe!=probe||!started)return;
                commandBusy=false;
                if(!complete){disconnect();status.setText(R.string.tv_catalog_error);return;}
                if(list==null){status.setText(R.string.tv_catalog_unavailable);return;}
                if(list.isEmpty()){status.setText(R.string.tv_catalog_empty);return;}
                status.setText(R.string.tv_catalog_ready);
                String[] rows=new String[list.size()];
                for(int i=0;i<rows.length;i++)rows[i]=list.get(i).label+"\n"+list.get(i).pkg;
                catalogDialog=new android.app.AlertDialog.Builder(this).setTitle(R.string.tv_catalog_title)
                    .setItems(rows,(d,w)->openCatalogApp(probe,w))
                    .setNegativeButton(android.R.string.cancel,null).create();
                catalogDialog.setOnDismissListener(d->catalogDialog=null);
                catalogDialog.show();
            });
        },"MyTV-catalog").start();
    }

    private void openCatalogApp(ConnectProbe probe,int index){
        if(commandBusy||!started||activeProbe!=probe)return;
        commandBusy=true;
        Runnable deadline=probe::close;main.postDelayed(deadline,5000);
        new Thread(()->{
            String result=null;
            try{result=probe.openApp(index);}catch(Exception ignored){}
            final String response=result;
            main.post(()->{
                main.removeCallbacks(deadline);
                if(activeProbe!=probe)return;
                commandBusy=false;
                if(response==null){disconnect();status.setText(R.string.recovery_uncertain);}
                else status.setText("HOME_REQUIRED".equals(response)?R.string.tv_catalog_home:
                    "SENT".equals(response)?R.string.tv_catalog_sent:R.string.tv_catalog_unavailable);
            });
        },"MyTV-catalog-open").start();
    }

    private void send(ConnectProbe probe,String action){
        if(commandBusy||!started||activeProbe!=probe)return;
        commandBusy=true;
        Runnable deadline=probe::close;main.postDelayed(deadline,5000);
        new Thread(()->{
            String result=null;
            try{result=probe.command(action);}catch(Exception ignored){}
            final String response=result;
            main.post(()->{
                main.removeCallbacks(deadline);
                if(activeProbe!=probe)return;
                commandBusy=false;
                if(response==null){
                    SavedTv target = connectedTv;
                    boolean retry = recovery.take(started, target != null);
                    disconnect();
                    if (retry) {
                        cancelResolve(); stopDiscovery(R.string.ready);
                        reconnectTarget = target; recovering = true;
                        startDiscovery();
                        if (discovery != null) status.setText(R.string.recovery_search);
                        else { reconnectTarget = null; recovering = false; status.setText(R.string.recovery_failed); }
                    } else status.setText(R.string.recovery_uncertain);
                } else {
                    recovery.connected(connectedTv != null);
                    status.setText("SENT".equals(response)?R.string.pair_sent:
                            "FIXED_VOLUME".equals(response)?R.string.pair_fixed:R.string.pair_unavailable);
                }
            });
        },"MyTV-volume-command").start();
    }

    private TextView label(int size, int color) {
        TextView v = new TextView(this);
        v.setTextSize(size); v.setTextColor(color);
        v.setPadding(0, dp(8), 0, dp(8));
        return v;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    @Override protected void onStart() { super.onStart(); started = true; }
    @Override protected void onStop() {
        started = false;
        if(hidRemote!=null){hidRemote.close();hidRemote=null;}
        if (nativeDiscovery != null) { nativeDiscovery.close(); nativeDiscovery = null; }
        if (nativePairing != null) { nativePairing.close(); nativePairing = null; }
        if (nativeRemote != null) { nativeRemote.close(); nativeRemote = null; }
        disconnect();
        cancelResolve();
        stopDiscovery(R.string.ready);
        reconnectTarget = null;
        names.clear(); render();
        super.onStop();
    }

    private void startDiscovery() {
        if (!started || nsd == null) { status.setText(R.string.scan_error); return; }
        if (resolving != null) return;
        names.clear(); render();
        NsdManager.DiscoveryListener listener = new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String type) { }
            @Override public void onDiscoveryStopped(String type) {
                main.post(() -> { if (discovery == this) finishDiscovery(R.string.scan_finished); });
            }
            @Override public void onStartDiscoveryFailed(String type, int error) {
                main.post(() -> { if (discovery == this) stopDiscovery(R.string.scan_error); });
            }
            @Override public void onStopDiscoveryFailed(String type, int error) {
                main.post(() -> { if (discovery == this) finishDiscovery(R.string.scan_error); });
            }
            @Override public void onServiceFound(NsdServiceInfo service) {
                String type = service.getServiceType(), raw = service.getServiceName();
                main.post(() -> {
                    if (discovery != this || !started || !TYPE.equalsIgnoreCase(type) || raw == null
                            || raw.isEmpty() || raw.length() > 128 || names.size() >= LIMIT) return;
                    names.put(raw, service); render();
                    if (reconnectTarget != null && reconnectTarget.matches(raw)) {
                        SavedTv target = reconnectTarget;
                        boolean auto = recovering;
                        reconnectTarget = null;
                        resolve(service, target, auto);
                    }
                });
            }
            @Override public void onServiceLost(NsdServiceInfo service) {
                String raw = service.getServiceName();
                main.post(() -> { if (discovery == this && names.remove(raw) != null) render(); });
            }
        };
        discovery = listener;
        status.setText(R.string.scanning); ConnectUi.text(scan,R.string.stop_scan,R.string.connect_scan_running);
        try {
            nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener);
            main.postDelayed(timeout, 15_000);
        } catch (RuntimeException unavailable) { stopDiscovery(R.string.scan_error); }
    }

    private void finishDiscovery(int message) {
        discovery = null; main.removeCallbacks(timeout);
        status.setText(message); ConnectUi.text(scan,R.string.scan,R.string.connect_scan_description);
    }
    private void stopDiscovery(int message) {
        if (recovering && message == R.string.scan_finished) message = R.string.recovery_failed;
        reconnectTarget = null;
        recovering = false;
        NsdManager.DiscoveryListener old = discovery;
        finishDiscovery(message);
        if (old != null && nsd != null) {
            try { nsd.stopServiceDiscovery(old); } catch (RuntimeException ignored) { }
        }
    }

    private void render() {
        devices.removeAllViews();
        for (Map.Entry<String, NsdServiceInfo> entry : names.entrySet()) {
            String safe = entry.getKey().replaceAll("[\\p{C}\\p{Zl}\\p{Zp}]", " ");
            NsdServiceInfo candidate = entry.getValue();
            Button row = new Button(this);
            ConnectUi.card(row,R.drawable.connect_ic_tv,false);
            row.setText(getString(R.string.unverified_device, safe));
            row.setOnClickListener(v -> resolve(candidate));
            ConnectUi.full(devices,row);
        }
    }

    private void resumeAfterLoss(String address, int port, SavedTv target) {
        if (!started || findSaved(target.pin) == null) { status.setText(R.string.recovery_failed); return; }
        disconnect();
        ConnectProbe probe = new ConnectProbe(); activeProbe = probe;
        status.setText(R.string.recovery_connecting);
        Runnable deadline = probe::close; main.postDelayed(deadline,10000);
        new Thread(() -> {
            boolean ok = false;
            try {
                String secret = new ConnectGrantVault(this).read(target.pin);
                ok = secret != null && probe.resume(address,port,target.pin,secret);
            } catch (Exception ignored) {}
            final boolean verified = ok;
            main.post(() -> {
                main.removeCallbacks(deadline);
                if (activeProbe != probe) return;
                if (verified && started) {
                    connectedTv = target;
                    // Do not rearm on recovery itself. Only a later successful user command rearms.
                    showControls(probe);
                    status.setText(R.string.recovery_restored);
                } else {
                    disconnect();
                    if (started) status.setText(R.string.recovery_failed);
                }
            });
        },"MyTV-connect-recovery").start();
    }

    private void cancelResolve() {
        // Old API has no public cancellation method on API 26; discard stale callbacks.
        resolving = null;
        if (resolveDeadline != null) main.removeCallbacks(resolveDeadline);
        resolveDeadline = null;
    }

    @SuppressWarnings("deprecation")
    private void resolve(NsdServiceInfo candidate) { resolve(candidate, null, false); }

    @SuppressWarnings("deprecation")
    private void resolve(NsdServiceInfo candidate, SavedTv target, boolean auto) {
        if (!started || nsd == null || resolving != null) return;
        stopDiscovery(R.string.resolving);
        NsdManager.ResolveListener listener = new NsdManager.ResolveListener() {
            @Override public void onResolveFailed(NsdServiceInfo service, int error) {
                main.post(() -> {
                    if (resolving != this) return;
                    cancelResolve(); status.setText(R.string.resolve_error);
                });
            }
            @Override public void onServiceResolved(NsdServiceInfo service) {
                main.post(() -> {
                    if (resolving != this || !started) return;
                    cancelResolve();
                    String ip = ConnectEndpoint.address(service.getHost(), service.getPort());
                    if (ip == null) { status.setText(R.string.resolve_error); return; }
                    status.setText(R.string.resolved_unverified);
                    if (target == null) showProbe(ip, service.getPort());
                    else if (auto) resumeAfterLoss(ip, service.getPort(), target);
                    else showProbe(ip, service.getPort(), target.pin, true); // stored pin cannot be replaced by NSD
                });
            }
        };
        resolving = listener;
        resolveDeadline = () -> {
            if (resolving == listener) { cancelResolve(); status.setText(R.string.resolve_error); }
        };
        main.postDelayed(resolveDeadline, 10000);
        try { nsd.resolveService(candidate, listener); }
        catch (RuntimeException unavailable) { cancelResolve(); status.setText(R.string.resolve_error); }
    }
}
