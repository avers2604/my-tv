package com.gathin.tvhome;

import org.junit.Test;
import java.security.SecureRandom;
import static org.junit.Assert.*;

public class ConnectSessionsTest {
    private long now;
    private final ConnectSessions sessions = new ConnectSessions(() -> now, new SecureRandom());

    private String pair(String peer) {
        String code = sessions.beginPairing();
        assertEquals(6, code.length());
        assertTrue(sessions.requestPairing(peer, code));
        assertNull(sessions.authorize(peer, code, 1, TvAction.MUTE.id));
        String token = sessions.approve(peer);
        assertNotNull(token);
        return token;
    }

    @Test public void requiresExplicitTvApprovalAndCorrectPeer() {
        String code = sessions.beginPairing();
        assertTrue(sessions.requestPairing("phone-a", code));
        assertNull(sessions.approve("phone-b"));
        assertFalse(sessions.requestPairing("phone-b", code));
        String token = sessions.approve("phone-a");
        assertNotNull(token);
        assertNull(sessions.approve("phone-a"));
        assertNull(sessions.authorize("phone-b", token, 1, TvAction.MUTE.id));
        assertEquals(TvAction.MUTE, sessions.authorize("phone-a", token, 1, TvAction.MUTE.id));
    }
    @Test public void expiresAndLocksPairingAfterFiveWrongAttempts() {
        String code = sessions.beginPairing();
        String wrong = "000000".equals(code) ? "111111" : "000000";
        for (int i = 0; i < 5; i++) assertFalse(sessions.requestPairing("p", wrong));
        assertFalse(sessions.requestPairing("p", code));
        code = sessions.beginPairing();
        now += 120_000;
        assertFalse(sessions.requestPairing("p", code));
        code = sessions.beginPairing();
        assertTrue(sessions.requestPairing("p", code));
        now += 60_000;
        assertNull(sessions.approve("p"));
    }
    @Test public void commandAllowlistReplayAndRevocation() {
        String token = pair("p");
        assertNull(sessions.authorize("p", token, 1, "action:android.settings.SETTINGS"));
        assertNull(sessions.authorize("p", token, 1, "app:com.example.video"));
        assertNull(sessions.authorize("p", token, 1, "mytv:unknown"));
        assertNull(sessions.authorize("p", "bad-token", 1, TvAction.MUTE.id));
        assertEquals(TvAction.VOLUME_UP, sessions.authorize("p", token, 1, TvAction.VOLUME_UP.id));
        assertNull(sessions.authorize("p", token, 1, TvAction.VOLUME_UP.id));
        assertEquals(TvAction.PICTURE, sessions.authorize("p", token, 2, TvAction.PICTURE.id));
        sessions.revoke("p");
        assertNull(sessions.authorize("p", token, 3, TvAction.MUTE.id));
    }
    @Test public void limitsCommandBurstsAndExpiresIdleSessions() {
        String token = pair("p");
        for (int i = 1; i <= 8; i++)
            assertEquals(TvAction.VOLUME_DOWN, sessions.authorize("p", token, i, TvAction.VOLUME_DOWN.id));
        assertNull(sessions.authorize("p", token, 9, TvAction.VOLUME_DOWN.id));
        now += 1000;
        assertEquals(TvAction.VOLUME_DOWN, sessions.authorize("p", token, 9, TvAction.VOLUME_DOWN.id));
        now += 30 * 60_000L;
        assertNull(sessions.authorize("p", token, 10, TvAction.VOLUME_DOWN.id));
    }
    @Test public void catalogSharesSequenceRateAndRevocation(){
        String token=pair("p");
        assertTrue(sessions.authorizeCatalog("p",token,1));
        assertNull(sessions.authorize("p",token,1,TvAction.MUTE.id));
        assertFalse(sessions.authorizeCatalog("other",token,2));
        for(int i=2;i<=8;i++)assertTrue(sessions.authorizeCatalog("p",token,i));
        assertFalse(sessions.authorizeCatalog("p",token,9));
        now+=1000;
        assertTrue(sessions.authorizeCatalog("p",token,9));
        sessions.revoke("p");
        assertFalse(sessions.authorizeCatalog("p",token,10));
    }
    @Test public void stopClearsSessionsAndPendingPairing() {
        String token = pair("p");
        String code = sessions.beginPairing();
        assertTrue(sessions.requestPairing("other", code));
        sessions.stop();
        assertNull(sessions.approve("other"));
        assertNull(sessions.authorize("p", token, 1, TvAction.MUTE.id));
        assertFalse(sessions.requestPairing("other", code));
    }
    @Test public void limitsPairedPeersAndDenialDoesNotGrantAccess() {
        pair("p1"); pair("p2"); pair("p3");
        String code = sessions.beginPairing();
        assertFalse(sessions.requestPairing("p4", code));
        sessions.revoke("p3");
        code = sessions.beginPairing();
        assertTrue(sessions.requestPairing("p4", code));
        sessions.denyPairing();
        assertNull(sessions.approve("p4"));
    }
}
