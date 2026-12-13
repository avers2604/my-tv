package io.github.avers2604.mytv.connect;

import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectRecoveryTest {
    @Test public void onlyOneRecoveryUntilNewSuccessfulOperation() {
        ConnectRecovery r = new ConnectRecovery();
        r.connected(true);
        assertTrue(r.take(true, true));
        assertFalse(r.take(true, true));
        r.connected(true);
        assertTrue(r.take(true, true));
    }
    @Test public void noRecoveryForTemporaryOrBackgroundConnection() {
        ConnectRecovery r = new ConnectRecovery();
        r.connected(false);
        assertFalse(r.take(true, true));
        r.connected(true);
        assertFalse(r.take(false, true));
        assertFalse(r.take(true, false));
        r.clear();
        assertFalse(r.take(true, true));
    }
}
