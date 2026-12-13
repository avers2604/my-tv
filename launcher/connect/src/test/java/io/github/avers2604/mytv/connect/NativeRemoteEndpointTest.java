package io.github.avers2604.mytv.connect;
import java.net.InetAddress;
import org.junit.Test;
import static org.junit.Assert.*;

public class NativeRemoteEndpointTest {
    @Test public void acceptsOnlyNativeServiceOnPrivateIpv4()throws Exception{
        String type=NativeRemoteHint.TYPE;
        InetAddress local=InetAddress.getByName("192.168.1.23");
        assertEquals("192.168.1.23",NativeRemoteEndpoint.address(type,"TV",local,6466));
        assertNull(NativeRemoteEndpoint.address(type,"TV",local,6467));
        assertNull(NativeRemoteEndpoint.address("_googlecast._tcp.","TV",local,6466));
        assertNull(NativeRemoteEndpoint.address(type,"TV",InetAddress.getByName("8.8.8.8"),6466));
        assertNull(NativeRemoteEndpoint.address(type,"TV",InetAddress.getByName("::1"),6466));
        assertNull(NativeRemoteEndpoint.address(type,"TV",null,6466));
        assertNull(NativeRemoteEndpoint.address(type," ",local,6466));
    }
}
