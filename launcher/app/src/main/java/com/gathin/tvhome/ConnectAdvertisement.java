package com.gathin.tvhome;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;
import io.github.avers2604.mytv.protocol.ConnectDiscoveryId;
import java.util.function.Consumer;

/** Publishes only an untrusted, ephemeral discovery hint. All state is main-thread owned. */
final class ConnectAdvertisement implements AutoCloseable {
    private final NsdManager nsd;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean closed, registered;
    private NsdManager.RegistrationListener listener;

    ConnectAdvertisement(Context context) {
        nsd = (NsdManager) context.getSystemService(Context.NSD_SERVICE);
    }

    void start(int port, String fingerprint, Consumer<String> result) {
        if (closed || listener != null || nsd == null) { result.accept(null); return; }
        NsdServiceInfo info = new NsdServiceInfo();
        info.setServiceType("_mytvconnect._tcp.");
        String name = ConnectDiscoveryId.serviceName(fingerprint);
        if (name == null) { result.accept(null); return; }
        info.setServiceName(name);
        info.setPort(port);
        listener = new NsdManager.RegistrationListener() {
            @Override public void onServiceRegistered(NsdServiceInfo service) {
                main.post(() -> {
                    registered = true;
                    if (closed) unregister();
                    else result.accept(service.getServiceName());
                });
            }
            @Override public void onRegistrationFailed(NsdServiceInfo service, int error) {
                main.post(() -> { listener = null; registered = false; if (!closed) result.accept(null); });
            }
            @Override public void onServiceUnregistered(NsdServiceInfo service) {
                main.post(() -> { registered = false; listener = null; });
            }
            @Override public void onUnregistrationFailed(NsdServiceInfo service, int error) {
                // A stale discovery record is not an open endpoint; socket is closed separately.
                main.post(() -> { registered = false; listener = null; });
            }
        };
        try { nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener); }
        catch (RuntimeException unavailable) { listener = null; result.accept(null); }
    }

    private void unregister() {
        if (!registered || listener == null) return;
        registered = false;
        try { nsd.unregisterService(listener); } catch (RuntimeException ignored) { listener = null; }
    }

    @Override public void close() {
        closed = true;
        unregister(); // a late successful registration also unregisters itself
    }
}
