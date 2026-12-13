package io.github.avers2604.mytv.connect;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Pattern;

/** QR-provisioned exact certificate fingerprint; discovery data must never supply a trusted pin. */
final class ConnectIdentity {
    private static final Pattern PLAIN = Pattern.compile("[0-9a-fA-F]{64}");
    private static final Pattern COLON = Pattern.compile("(?:[0-9a-fA-F]{2}:){31}[0-9a-fA-F]{2}");
    private ConnectIdentity() {}
    static byte[] parse(String pin) {
        if (pin == null || (pin.length() != 64 && pin.length() != 95)) return null;
        if (!PLAIN.matcher(pin).matches() && !COLON.matcher(pin).matches()) return null;
        String hex = pin.replace(":", "");
        byte[] bytes = new byte[32];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) Integer.parseInt(hex.substring(i*2, i*2+2), 16);
        return bytes;
    }
    static String hex(byte[] bytes) {
        char[] chars = "0123456789abcdef".toCharArray();
        StringBuilder out = new StringBuilder(bytes.length*2);
        for (byte b : bytes) { out.append(chars[(b & 255) >>> 4]); out.append(chars[b & 15]); }
        return out.toString();
    }
    static boolean matches(String pin, byte[] certificateDer) {
        byte[] expected = parse(pin);
        if (expected == null || certificateDer == null || certificateDer.length == 0) return false;
        try { return MessageDigest.isEqual(expected, MessageDigest.getInstance("SHA-256").digest(certificateDer)); }
        catch (NoSuchAlgorithmException impossible) { return false; }
    }
}
