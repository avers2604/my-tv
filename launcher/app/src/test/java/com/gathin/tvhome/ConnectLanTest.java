package com.gathin.tvhome;
import org.junit.Test;
import java.net.InetAddress;
import static org.junit.Assert.*;
public class ConnectLanTest {
    private InetAddress ip(String s)throws Exception{return InetAddress.getByName(s);}
    @Test public void restrictsToLocalPrivateSubnet()throws Exception{
        assertTrue(ConnectLan.sameSubnet(ip("192.168.1.3"),ip("192.168.1.8"),24));
        assertFalse(ConnectLan.sameSubnet(ip("192.168.1.3"),ip("192.168.2.8"),24));
        assertFalse(ConnectLan.sameSubnet(ip("192.168.1.3"),ip("8.8.8.8"),24));
        assertFalse(ConnectLan.sameSubnet(ip("192.168.1.3"),ip("192.168.1.3"),24));
        assertFalse(ConnectLan.sameSubnet(ip("192.168.1.3"),ip("192.168.1.8"),0));
        assertFalse(ConnectLan.privateV4(ip("127.0.0.1")));
    }
}
