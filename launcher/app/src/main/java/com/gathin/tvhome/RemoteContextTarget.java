package com.gathin.tvhome;

/** Internal action wrapper. Only validated base and Home actions; never persisted as a target. */
final class RemoteContextTarget {
    private static final String PREFIX = "remote-context:";
    private RemoteContextTarget() {}
    static boolean reserved(String value) { return value != null && value.startsWith(PREFIX); }

    static String wrap(String base, String home) {
        if (base == null || home == null) return base;
        if (!RemoteBinding.allowed(base) || !RemoteBinding.allowed(home)) return null;
        return PREFIX + base + "|" + home;
    }

    static String resolve(String value, boolean focusedHome) {
        if (!reserved(value)) return value;
        String[] parts = value.substring(PREFIX.length()).split("\\|", -1);
        if (parts.length != 2 || !RemoteBinding.allowed(parts[0]) || !RemoteBinding.allowed(parts[1])) return null;
        return parts[focusedHome ? 1 : 0];
    }
}
