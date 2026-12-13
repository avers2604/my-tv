package io.github.avers2604.mytv.connect;

import java.util.*;
import io.github.avers2604.mytv.protocol.ConnectDiscoveryId;

/** Phone-local identity book. No address, port, PIN, bearer token or control permission is saved. */
final class SavedTv {
    static final int LIMIT = 8;
    final String name, pin;
    private SavedTv(String name, String pin) { this.name = name; this.pin = pin; }

    static SavedTv of(String name, String fingerprint) {
        byte[] bytes = ConnectIdentity.parse(fingerprint);
        if (bytes == null || name == null) return null;
        String cleaned = name.trim();
        if (cleaned.isEmpty() || cleaned.length() > 40 || cleaned.indexOf('|') >= 0
                || cleaned.matches("(?s).*[\\p{C}\\p{Zl}\\p{Zp}].*")) return null;
        return new SavedTv(cleaned, ConnectIdentity.hex(bytes));
    }

    String encode() { return pin + "|" + name; }

    static SavedTv decode(String raw) {
        if (raw == null || raw.length() > 105 || raw.indexOf('|') != 64) return null;
        return of(raw.substring(65), raw.substring(0, 64));
    }

    boolean matches(String candidate) { return ConnectDiscoveryId.matches(pin, candidate); }

    static List<SavedTv> read(Set<String> values) {
        List<SavedTv> result = new ArrayList<>();
        if (values == null) return result;
        List<String> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        Set<String> seen = new HashSet<>();
        for (String value : sorted) {
            SavedTv tv = decode(value);
            if (tv != null && seen.add(tv.pin) && result.size() < LIMIT) result.add(tv);
        }
        result.sort(Comparator.comparing((SavedTv tv) -> tv.name, String.CASE_INSENSITIVE_ORDER).thenComparing(tv -> tv.pin));
        return result;
    }

    static Set<String> save(List<SavedTv> current, SavedTv value) {
        if (value == null) return null;
        Set<String> next = new LinkedHashSet<>();
        for (SavedTv tv : current) if (!tv.pin.equals(value.pin)) next.add(tv.encode());
        if (next.size() >= LIMIT) return null;
        next.add(value.encode());
        return next;
    }

    static Set<String> forget(List<SavedTv> current, String pin) {
        Set<String> next = new LinkedHashSet<>();
        for (SavedTv tv : current) if (!tv.pin.equals(pin)) next.add(tv.encode());
        return next;
    }
}
