package io.github.avers2604.mytv.connect;

import android.app.Activity;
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
import java.util.LinkedHashSet;
import java.util.Set;

/** Foreground discovery only; candidate names are untrusted. No command connection yet. */
public final class ConnectActivity extends Activity {
    private static final String TYPE = "_mytvconnect._tcp.";
    private static final int LIMIT = 32;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> names = new LinkedHashSet<>();
    private NsdManager nsd;
    private NsdManager.DiscoveryListener discovery;
    private TextView status, devices;
    private Button scan;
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
        probe.setOnClickListener(v->showProbe());
        layout.addView(probe);
        status = label(16, 0xffcbd9e8);
        status.setText(R.string.ready);
        layout.addView(status);
        devices = label(18, Color.WHITE);
        devices.setGravity(Gravity.START);
        layout.addView(devices);
        setContentView(scroll);
    }

    private ConnectProbe activeProbe;
    private void showProbe(){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),dp(8));
        android.widget.EditText address=new android.widget.EditText(this),port=new android.widget.EditText(this),pin=new android.widget.EditText(this);
        address.setHint(R.string.probe_address);address.setSingleLine(true);
        port.setHint(R.string.probe_port);port.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        pin.setHint(R.string.probe_pin);pin.setSingleLine(true);
        form.addView(address);form.addView(port);form.addView(pin);
        new android.app.AlertDialog.Builder(this).setTitle(R.string.probe_title)
            .setMessage(R.string.probe_help).setView(form).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,w)->{
                if(activeProbe!=null)activeProbe.close();
                ConnectProbe probe=new ConnectProbe();activeProbe=probe;
                String ip=address.getText().toString().trim(),number=port.getText().toString().trim(),fingerprint=pin.getText().toString().trim();
                status.setText(R.string.probe_running);
                Runnable deadline=probe::close;main.postDelayed(deadline,10000);
                new Thread(()->{
                    boolean ok=false;
                    try{ok=probe.check(ip,Integer.parseInt(number),fingerprint);}catch(Exception ignored){}
                    final boolean verified=ok;
                    main.post(()->{
                        main.removeCallbacks(deadline);
                        if(activeProbe!=probe)return;
                        activeProbe=null;
                        if(started)status.setText(verified?R.string.probe_ok:R.string.probe_error);
                    });
                },"MyTV-phone-probe").start();
            }).show();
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
        if(activeProbe!=null){activeProbe.close();activeProbe=null;}
        stopDiscovery(R.string.ready);
        names.clear(); render();
        super.onStop();
    }

    private void startDiscovery() {
        if (!started || nsd == null) { status.setText(R.string.scan_error); return; }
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
                    names.add(raw); render();
                });
            }
            @Override public void onServiceLost(NsdServiceInfo service) {
                String raw = service.getServiceName();
                main.post(() -> { if (discovery == this && names.remove(raw)) render(); });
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
        StringBuilder text = new StringBuilder();
        for (String raw : names) {
            String safe = raw.replaceAll("[\\p{C}\\p{Zl}\\p{Zp}]", " ");
            text.append(getString(R.string.unverified_device, safe)).append("\n\n");
        }
        devices.setText(text.toString());
    }
}
