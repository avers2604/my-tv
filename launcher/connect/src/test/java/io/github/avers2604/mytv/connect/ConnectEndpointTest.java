package io.github.avers2604.mytv.connect;
import java.net.InetAddress;
import org.junit.Test;
import static org.junit.Assert.*;
public class ConnectEndpointTest {
    @Test public void acceptsOnlyPrivateIpv4AndUnprivilegedPort() throws Exception {
        assertEquals("192.168.1.8", ConnectEndpoint.address(InetAddress.getByName("192.168.1.8"), 43210));
        assertNull(ConnectEndpoint.address(InetAddress.getByName("8.8.8.8"), 43210));
        assertNull(ConnectEndpoint.address(InetAddress.getByName("::1"), 43210));
        assertNull(ConnectEndpoint.address(InetAddress.getByName("127.0.0.1"), 43210));
        assertNull(ConnectEndpoint.address(InetAddress.getByName("192.168.1.8"), 80));
        assertNull(ConnectEndpoint.address(InetAddress.getByName("192.168.1.8"), 65536));
        assertNull(ConnectEndpoint.address(null, 43210));
    }
}
