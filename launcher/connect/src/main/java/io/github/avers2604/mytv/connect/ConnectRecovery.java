package io.github.avers2604.mytv.connect;

/** One recovery per interruption, only for previously authorized persistent access. Main-thread owned. */
final class ConnectRecovery {
    private boolean armed;
    void connected(boolean persistent) { armed = persistent; }
    boolean take(boolean foreground, boolean persistent) {
        if (!foreground || !persistent || !armed) return false;
        armed = false;
        return true;
    }
    void clear() { armed = false; }
}
