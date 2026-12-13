package io.github.avers2604.mytv.connect

/** One recovery per interruption, only for previously authorized persistent access. Main-thread owned. */
class ConnectRecovery {
    private var armed = false
    fun connected(persistent: Boolean) { armed = persistent }
    fun take(foreground: Boolean, persistent: Boolean): Boolean {
        if (!foreground || !persistent || !armed) return false
        armed = false
        return true
    }
    fun clear() { armed = false }
}
