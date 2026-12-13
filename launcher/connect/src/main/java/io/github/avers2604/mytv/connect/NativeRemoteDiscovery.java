package io.github.avers2604.mytv.connect;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;
import java.util.LinkedHashSet;
import java.util.Set;

/** Explicit 15-second native Remote v2 discovery. No connection or pairing is attempted. */
final class NativeRemoteDiscovery implements AutoCloseable {
    private final Activity activity;
    private final NsdManager nsd;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> names = new LinkedHashSet<>();
    private AlertDialog dialog;
    private NsdManager.DiscoveryListener listener;
    private boolean closed;
    private final Runnable timeout = () -> finish(R.string.native_finished);

    private NativeRemoteDiscovery(Activity activity) {
        this.activity = activity;
        nsd = (NsdManager) activity.getSystemService(Context.NSD_SERVICE);
    }

    static NativeRemoteDiscovery show(Activity activity) {
        NativeRemoteDiscovery d = new NativeRemoteDiscovery(activity);
        d.dialog = new AlertDialog.Builder(activity).setTitle(R.string.native_title)
                .setMessage(R.string.native_searching)
                .setPositiveButton(android.R.string.ok, null).create();
        d.dialog.setOnDismissListener(x -> d.close());
        d.dialog.show();
        d.start();
        return d;
    }

    private void start() {
        if (nsd == null) { finish(R.string.native_error); return; }
        listener = new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String type) {}
            @Override public void onDiscoveryStopped(String type) {
                main.post(() -> { if (listener == this) finish(R.string.native_finished); });
            }
            @Override public void onStartDiscoveryFailed(String type, int error) {
                main.post(() -> { if (listener == this) finish(R.string.native_error); });
            }
            @Override public void onStopDiscoveryFailed(String type, int error) {
                main.post(() -> { if (listener == this) finish(R.string.native_error); });
            }
            @Override public void onServiceFound(NsdServiceInfo service) {
                String type = service.getServiceType(), name = service.getServiceName();
                main.post(() -> {
                    if (closed || listener != this || !NativeRemoteHint.accepts(type,name)) return;
                    if (names.size() < 32 && names.add(name)) render(R.string.native_searching);
                });
            }
            @Override public void onServiceLost(NsdServiceInfo service) {
                String name = service.getServiceName();
                main.post(() -> {
                    if (!closed && listener == this && names.remove(name)) render(R.string.native_searching);
                });
            }
        };
        try {
            nsd.discoverServices(NativeRemoteHint.TYPE,NsdManager.PROTOCOL_DNS_SD,listener);
            main.postDelayed(timeout,15000);
        } catch (RuntimeException unavailable) { finish(R.string.native_error); }
    }

    private void render(int message) {
        if (closed || !dialog.isShowing()) return;
        StringBuilder text = new StringBuilder(activity.getString(message));
        for (String name : names) text.append("\n\n").append(NativeRemoteHint.label(name));
        if (!names.isEmpty()) text.append("\n\n").append(activity.getString(R.string.native_unverified));
        dialog.setMessage(text.toString());
    }
    private void stop() {
        main.removeCallbacks(timeout);
        NsdManager.DiscoveryListener old = listener;
        listener = null;
        if (old != null && nsd != null) {
            try { nsd.stopServiceDiscovery(old); } catch (RuntimeException ignored) {}
        }
    }
    private void finish(int message) { stop(); render(message); }
    @Override public void close() {
        if (closed) return;
        closed = true; stop();
        if (dialog != null && dialog.isShowing()) dialog.dismiss();
    }
}
