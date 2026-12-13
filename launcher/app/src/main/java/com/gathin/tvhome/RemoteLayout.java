package com.gathin.tvhome;

import java.util.List;

/** A physical label is a UI hint, not a key code or unique device identity. */
final class RemoteLayout {
    private RemoteLayout() {}
    static int count(List<RemoteBinding> bindings, String physical) {
        int count = 0;
        for (RemoteBinding b : bindings) if (physical.equals(b.physical)) count++;
        return count;
    }
    static RemoteBinding unique(List<RemoteBinding> bindings, String physical) {
        RemoteBinding match = null;
        for (RemoteBinding b : bindings) if (physical.equals(b.physical)) {
            if (match != null) return null;
            match = b;
        }
        return match;
    }
}
