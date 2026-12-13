package io.github.avers2604.mytv.protocol;

import java.util.Locale;

/** Non-secret, versioned, out-of-band endpoint description. No URLs, commands or tokens. */
public final class ConnectQr {
    private static final String PREFIX = "mytv-connect:1";
    public final String address, fingerprint;
    public final int port;
    private ConnectQr(String address, int port, String fingerprint) {
        this.address = address; this.port = port; this.fingerprint = fingerprint;
    }

    public static ConnectQr parse(String raw) {
        if (raw == null || raw.length() > 128) return null;
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 4 || !PREFIX.equals(parts[0])
                || !parts[2].matches("[1-9][0-9]{3,4}")
                || !parts[3].matches("[a-fA-F0-9]{64}")) return null;
        String ip = canonicalPrivateAddress(parts[1]);
        if (ip == null) return null;
        int port = Integer.parseInt(parts[2]);
        if (port < 1024 || port > 65535) return null;
        return new ConnectQr(ip, port, parts[3].toLowerCase(Locale.ROOT));
    }

    public static String encode(String address, int port, String fingerprint) {
        ConnectQr qr = parse(PREFIX + "|" + address + "|" + port + "|" + fingerprint);
        if (qr == null) throw new IllegalArgumentException("Invalid QR fields");
        return PREFIX + "|" + qr.address + "|" + qr.port + "|" + qr.fingerprint;
    }

    private static String canonicalPrivateAddress(String address) {
        if (!address.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return null;
        String[] parts = address.split("\\.");
        int[] ip = new int[4];
        for (int i = 0; i < ip.length; i++) {
            ip[i] = Integer.parseInt(parts[i]);
            if (ip[i] > 255 || !Integer.toString(ip[i]).equals(parts[i])) return null;
        }
        if (!(ip[0] == 10 || (ip[0] == 172 && ip[1] >= 16 && ip[1] <= 31)
                || (ip[0] == 192 && ip[1] == 168))) return null;
        return address;
    }
}
