package io.github.avers2604.mytv.connect;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectLayoutPolicyTest {
    @Test public void wideTvAndPhone() {
        assertEquals(2,ConnectLayoutPolicy.columns(960,1));
        assertEquals(1,ConnectLayoutPolicy.columns(360,1));
        assertEquals(1,ConnectLayoutPolicy.columns(599,1));
        assertEquals(2,ConnectLayoutPolicy.columns(600,1.3f));
    }
    @Test public void accessibilityAndUnknownDimensions() {
        assertEquals(1,ConnectLayoutPolicy.columns(600,1.5f));
        assertEquals(1,ConnectLayoutPolicy.columns(0,1));
        assertEquals(1,ConnectLayoutPolicy.columns(600,Float.NaN));
        assertEquals(1,ConnectLayoutPolicy.columns(600,0));
    }
}
