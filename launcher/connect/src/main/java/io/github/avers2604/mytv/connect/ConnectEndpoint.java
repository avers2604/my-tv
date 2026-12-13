package io.github.avers2604.mytv.connect;

import java.net.InetAddress;

final class ConnectEndpoint {
    private ConnectEndpoint() {}
    static String address(InetAddress host, int port) {
        if (host == null || port < 1024 || port > 65535 || host.getAddress().length != 4) return null;
        String ip = host.getHostAddress();
        try { return ConnectProbe.privateAddress(ip).getHostAddress(); }
        catch (Exception invalid) { return null; }
    }
}
