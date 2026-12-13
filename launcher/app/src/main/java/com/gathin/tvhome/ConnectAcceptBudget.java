package com.gathin.tvhome;

/** Worker-owned fixed-window admission budget. No busy loop when idle. */
final class ConnectAcceptBudget {
    private static final long WINDOW_MS = 60_000L;
    private static final int LIMIT = 12;
    private long start = -1;
    private int count;
    long delay(long now) {
        if (start < 0 || now - start >= WINDOW_MS) { start = now; count = 0; }
        return count >= LIMIT ? Math.max(0, WINDOW_MS - (now - start)) : 0;
    }
    boolean accept(long now) {
        if (delay(now) > 0) return false;
        count++;
        return true;
    }
}
