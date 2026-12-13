package com.gathin.tvhome;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/** Device-local profile storage contract. Main retains the legacy preference key. */
final class RemoteProfileStore {
    static final int COUNT = 3, LIMIT = 16;
    static final String ACTIVE = "remote_editor_active_profile";
    private static final String BASE = "remote_editor_bindings_v1";
    private RemoteProfileStore() {}

    static int safe(int slot) { return slot >= 0 && slot < COUNT ? slot : 0; }
    static String key(int slot) {
        int valid = safe(slot);
        return valid == 0 ? BASE : BASE + "_profile_" + valid;
    }
    static String backupKey(int slot) { return key(slot) + "_snapshot"; }

    /** All-or-nothing validation; no automatic recovery of ambiguous or corrupt records. */
    static Set<String> validated(Set<String> values) {
        if (values == null || values.size() > LIMIT) return null;
        Set<String> keys = new HashSet<>(), result = new LinkedHashSet<>();
        for (String value : values) {
            RemoteBinding b = RemoteBinding.decode(value);
            if (b == null || !keys.add(b.key + ":" + b.scan)) return null;
            result.add(b.encode());
        }
        return result;
    }
}
