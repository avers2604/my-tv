package io.github.avers2604.mytv.connect;

import java.net.InetAddress;

/** Discovery is only a locator. Native protocol always uses the known service ports. */
final class NativeRemoteEndpoint {
    private NativeRemoteEndpoint() {}
    static String address(String type,String name,InetAddress host,int port) {
        if(!NativeRemoteHint.accepts(type,name)||port!=6466)return null;
        return ConnectEndpoint.address(host,port);
    }
}
