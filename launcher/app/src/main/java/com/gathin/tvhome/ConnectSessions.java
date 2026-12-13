package com.gathin.tvhome;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * In-memory authorization policy. No socket, browser, transport, or Android execution.
 * All peer IDs must originate from a future trusted transport adapter, not request payloads.
 * Pairing and token delivery MUST use a separately authenticated encrypted channel.
 * beginPairing/approve/deny/revoke/stop are TV-local UI operations only.
 */
final class ConnectSessions {
    private static final long CODE_TTL = 120_000, APPROVAL_TTL = 60_000;
    private static final long IDLE_TTL = 30 * 60_000L, ABSOLUTE_TTL = 12 * 60 * 60_000L;
    private static final int MAX_ATTEMPTS = 5, MAX_SESSIONS = 3, MAX_COMMANDS = 8;
    private final LongSupplier clock;
    private final SecureRandom random;
    private final Map<String, Session> sessions = new HashMap<>();
    private String code, pending;
    private long codeUntil, pendingUntil;
    private int attempts;

    private static final class Session {
        final byte[] tokenHash;
        final long created;
        long lastSeen, lastSequence, window;
        int commands;
        Session(byte[] tokenHash, long now) {
            this.tokenHash = tokenHash; created = lastSeen = window = now;
        }
    }

    ConnectSessions(LongSupplier monotonicClock, SecureRandom random) {
        this.clock = monotonicClock; this.random = random;
    }

    synchronized String beginPairing() {
        clearPairing();
        code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        codeUntil = clock.getAsLong() + CODE_TTL;
        return code;
    }

    synchronized boolean requestPairing(String peer, String suppliedCode) {
        long now = clock.getAsLong();
        expire(now);
        if (!validPeer(peer) || code == null || pending != null || sessions.containsKey(peer)
                || sessions.size() >= MAX_SESSIONS) return false;
        attempts++;
        boolean matches = suppliedCode != null && suppliedCode.length() == 6
                && MessageDigest.isEqual(bytes(code), bytes(suppliedCode));
        if (!matches) {
            if (attempts >= MAX_ATTEMPTS) clearPairing();
            return false;
        }
        pending = peer;
        pendingUntil = Math.min(codeUntil, now + APPROVAL_TTL);
        code = null; // one-time challenge consumed even before local approval
        return true;
    }

    /** Local approval only; adapter must deliver grant exclusively to the matching trusted peer. */
    synchronized String approve(String peer) {
        long now = clock.getAsLong();
        expire(now);
        if (!validPeer(peer) || !peer.equals(pending) || sessions.size() >= MAX_SESSIONS) return null;
        clearPairing();
        return newSession(peer, now);
    }

    /** Caller must verify a stored, non-revoked grant on the same TLS channel first. */
    synchronized String resumeVerified(String peer) {
        long now = clock.getAsLong();
        expire(now);
        if (!validPeer(peer) || sessions.containsKey(peer) || sessions.size() >= MAX_SESSIONS) return null;
        return newSession(peer, now);
    }

    private String newSession(String peer, long now) {
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        java.util.Arrays.fill(secret, (byte) 0);
        sessions.put(peer, new Session(hash(token), now));
        return token;
    }

    synchronized void denyPairing() { clearPairing(); }
    synchronized void revoke(String peer) {
        sessions.remove(peer);
        if (peer != null && peer.equals(pending)) clearPairing();
    }
    synchronized void stop() { clearPairing(); sessions.clear(); }

    /** Returns the allowed typed command, never executes it. Dispatch only after lifecycle checks. */
    synchronized TvAction authorize(String peer, String token, long sequence, String command) {
        TvAction action = allowed(command);
        return action != null && consume(peer, token, sequence) ? action : null;
    }

    /** Catalog adapter must separately enforce explicit TV-local app-access consent. */
    synchronized boolean authorizeCatalog(String peer,String token,long sequence){
        return consume(peer,token,sequence);
    }

    private boolean consume(String peer,String token,long sequence){
        long now = clock.getAsLong();
        expire(now);
        if (!validPeer(peer) || token == null || token.length() != 43 || sequence <= 0) return false;
        Session s = sessions.get(peer);
        if (s == null || !MessageDigest.isEqual(s.tokenHash, hash(token)) || sequence <= s.lastSequence)
            return false;
        if (now - s.window >= 1000) { s.window = now; s.commands = 0; }
        if (s.commands >= MAX_COMMANDS) return false;
        s.commands++;
        s.lastSequence = sequence;
        s.lastSeen = now;
        return true;
    }

    private static TvAction allowed(String command) {
        TvAction action = TvAction.parse(command);
        if (action == null) return null;
        switch (action) {
            case VOLUME_DOWN: case VOLUME_UP: case MUTE: case PICTURE:
            case SOUND: case TRICOLOR: case QUICK_CONTROL: return action;
            default: return null;
        }
    }

    private void expire(long now) {
        if ((pending != null && now >= pendingUntil) || (code != null && now >= codeUntil))
            clearPairing();
        sessions.entrySet().removeIf(entry -> {
            Session s = entry.getValue();
            return now - s.lastSeen >= IDLE_TTL || now - s.created >= ABSOLUTE_TTL;
        });
    }

    private void clearPairing() {
        code = pending = null; attempts = 0; codeUntil = pendingUntil = 0;
    }
    private static boolean validPeer(String peer) {
        return peer != null && !peer.isEmpty() && peer.length() <= 128;
    }
    private static byte[] bytes(String value) { return value.getBytes(StandardCharsets.UTF_8); }
    private static byte[] hash(String value) {
        try { return MessageDigest.getInstance("SHA-256").digest(bytes(value)); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
