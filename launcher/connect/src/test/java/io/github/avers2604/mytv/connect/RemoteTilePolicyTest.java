package io.github.avers2604.mytv.connect;
import org.junit.Test;
import static org.junit.Assert.*;
public class RemoteTilePolicyTest {
    @Test public void tileKeepsOnlyCurrentExactIdentity(){
        String pin="ab".repeat(32);
        RemoteWidgetTarget saved=RemoteWidgetTarget.of("192.168.1.5",pin);
        assertNotNull(saved);
        assertEquals(saved.nonce,RemoteTilePolicy.verified(saved.encode(),address->address.equals(saved.address)?pin:null).nonce);
        assertNull(RemoteTilePolicy.verified(saved.encode(),address->null));
        assertNull(RemoteTilePolicy.verified(saved.encode(),address->"cd".repeat(32)));
        assertNull(RemoteTilePolicy.verified("invalid",address->pin));
        assertNull(RemoteTilePolicy.verified(null,address->pin));
    }
}
