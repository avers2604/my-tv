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

/** Foreground discovery only; candidate names are untrusted. No command connection yet. */
public final class ConnectActivity extends Activity {
    private static final String TYPE = "_mytvconnect._tcp.";
    private static final int LIMIT = 32;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, NsdServiceInfo> names = new LinkedHashMap<>();
    private NsdManager.ResolveListener resolving;
    private Runnable resolveDeadline;
    private NsdManager nsd;
    private NsdManager.DiscoveryListener discovery;
    private TextView status;
    private LinearLayout devices;
    private Button scan;
    private LinearLayout controls;
    private boolean commandBusy;
    private boolean started;
    private final Runnable timeout = () -> stopDiscovery(R.string.scan_finished);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        nsd = (NsdManager) getSystemService(Context.NSD_SERVICE);
        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24), dp(28), dp(24), dp(24));
        layout.setBackgroundColor(0xff111720);
        scroll.addView(layout);
        TextView title = label(30, 0xfff0f3f8);
        title.setText(R.string.app_name);
        layout.addView(title);
        TextView hint = label(16, 0xffb5c3d4);
        hint.setText(R.string.intro);
        layout.addView(hint);
        scan = new Button(this);
        scan.setText(R.string.scan);
        scan.setOnClickListener(v -> {
            if (discovery == null) startDiscovery(); else stopDiscovery(R.string.scan_finished);
        });
        layout.addView(scan);
        Button probe=new Button(this);
        probe.setText(R.string.probe_title);
        probe.setOnClickListener(v->showProbe("", 0));
        layout.addView(probe);
        Button qr = new Button(this);
        qr.setText(R.string.qr_scan);
        qr.setOnClickListener(v -> scanQr());
        layout.addView(qr);
        status = label(16, 0xffcbd9e8);
        status.setText(R.string.ready);
        layout.addView(status);
        devices = new LinearLayout(this);
        devices.setOrientation(LinearLayout.VERTICAL);
        layout.addView(devices);
        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        layout.addView(controls);
        setContentView(scroll);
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
    private void showProbe(String selectedAddress, int selectedPort) {
        showProbe(selectedAddress, selectedPort, "");
    }

    private void showProbe(String selectedAddress, int selectedPort, String selectedPin){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),dp(8));
        android.widget.EditText address=new android.widget.EditText(this),port=new android.widget.EditText(this),pin=new android.widget.EditText(this);
        address.setHint(R.string.probe_address);address.setSingleLine(true);
        port.setHint(R.string.probe_port);port.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        pin.setHint(R.string.probe_pin);pin.setSingleLine(true);
        address.setText(selectedAddress);
        pin.setText(selectedPin);
        if (selectedPort > 0) port.setText(Integer.toString(selectedPort));
        android.widget.EditText code = new android.widget.EditText(this);
        code.setHint(R.string.pair_code); code.setSingleLine(true);
        code.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        form.addView(address);form.addView(port);form.addView(pin);form.addView(code);
        new android.app.AlertDialog.Builder(this).setTitle(R.string.probe_title)
            .setMessage(R.string.probe_help).setView(form).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,w)->{
                disconnect();
                ConnectProbe probe=new ConnectProbe();activeProbe=probe;
                String ip=address.getText().toString().trim(),number=port.getText().toString().trim(),fingerprint=pin.getText().toString().trim();
                String pairing = code.getText().toString();
                boolean pairingRequested = !pairing.isEmpty();
                status.setText(pairingRequested ? R.string.pair_wait : R.string.probe_running);
                Runnable deadline=probe::close;main.postDelayed(deadline,pairingRequested ? 70000 : 10000);
                new Thread(()->{
                    boolean ok=false;
                    try{ok=pairingRequested ? probe.pair(ip,Integer.parseInt(number),fingerprint,pairing)
                            : probe.check(ip,Integer.parseInt(number),fingerprint);}catch(Exception ignored){}
                    final boolean verified=ok;
                    main.post(()->{
                        main.removeCallbacks(deadline);
                        if(activeProbe!=probe)return;
                        if (verified && pairingRequested && started) {
                            status.setText(R.string.pair_connected);
                            showControls(probe);
                        } else {
                            disconnect();
                            if(started)status.setText(verified?R.string.probe_ok:R.string.probe_error);
                        }
                    });
                },"MyTV-phone-probe").start();
            }).show();
    }
    private void disconnect() {
        if(activeProbe!=null){activeProbe.close();activeProbe=null;}
        commandBusy=false;
        if(controls!=null)controls.removeAllViews();
    }

    private void showControls(ConnectProbe probe) {
        controls.removeAllViews();
        String[] ids={"mytv:volume_down","mytv:mute","mytv:volume_up"};
        int[] labels={R.string.pair_volume_down,R.string.pair_mute,R.string.pair_volume_up};
        for(int i=0;i<ids.length;i++){
            String action=ids[i];Button b=new Button(this);b.setText(labels[i]);
            b.setOnClickListener(v->send(probe,action));controls.addView(b);
        }
        Button end=new Button(this);end.setText(R.string.pair_disconnect);
        end.setOnClickListener(v->{disconnect();status.setText(R.string.ready);});controls.addView(end);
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
                if(response==null){disconnect();status.setText(R.string.probe_error);}
                else status.setText("SENT".equals(response)?R.string.pair_sent:
                        "FIXED_VOLUME".equals(response)?R.string.pair_fixed:R.string.pair_unavailable);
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
        disconnect();
        cancelResolve();
        stopDiscovery(R.string.ready);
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
                });
            }
            @Override public void onServiceLost(NsdServiceInfo service) {
                String raw = service.getServiceName();
                main.post(() -> { if (discovery == this && names.remove(raw) != null) render(); });
            }
        };
        discovery = listener;
        status.setText(R.string.scanning); scan.setText(R.string.stop_scan);
        try {
            nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener);
            main.postDelayed(timeout, 15_000);
        } catch (RuntimeException unavailable) { stopDiscovery(R.string.scan_error); }
    }

    private void finishDiscovery(int message) {
        discovery = null; main.removeCallbacks(timeout);
        status.setText(message); scan.setText(R.string.scan);
    }
    private void stopDiscovery(int message) {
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
            row.setAllCaps(false);
            row.setText(getString(R.string.unverified_device, safe));
            row.setOnClickListener(v -> resolve(candidate));
            devices.addView(row);
        }
    }

    private void cancelResolve() {
        // Old API has no public cancellation method on API 26; discard stale callbacks.
        resolving = null;
        if (resolveDeadline != null) main.removeCallbacks(resolveDeadline);
        resolveDeadline = null;
    }

    @SuppressWarnings("deprecation")
    private void resolve(NsdServiceInfo candidate) {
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
                    showProbe(ip, service.getPort()); // pin remains empty; never trust discovery data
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
