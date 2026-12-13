package io.github.avers2604.mytv.protocol;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Stable lookup hint only. TLS pin verification is mandatory after discovery. */
public final class ConnectDiscoveryId {
    private ConnectDiscoveryId() {}
    public static String serviceName(String fingerprint) {
        if (fingerprint == null || !fingerprint.matches("[0-9a-fA-F]{64}")) return null;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(
                    ("mytv-discovery-v1:" + fingerprint.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.US_ASCII));
            StringBuilder name = new StringBuilder("My TV ");
            for (int i = 0; i < 6; i++) name.append(String.format(Locale.ROOT, "%02X", digest[i] & 255));
            return name.toString();
        } catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }

    /** Android NSD may append a numeric collision suffix. Never interpret this as authentication. */
    public static boolean matches(String fingerprint, String candidate) {
        String name = serviceName(fingerprint);
        return name != null && candidate != null && (name.equals(candidate)
                || candidate.matches(java.util.regex.Pattern.quote(name) + " \\([0-9]{1,6}\\)"));
    }
}
