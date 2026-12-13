package io.github.avers2604.mytv.connect

import remote.Remotemessage.RemoteKeyCode

/** A completed single-finger gesture maps to at most one navigation key. */
object NativeSwipe {
    @JvmStatic fun key(dx: Float, dy: Float, threshold: Float, tap: Boolean): RemoteKeyCode? {
        if (!dx.isFinite() || !dy.isFinite() || !threshold.isFinite() || threshold <= 0f) return null
        val x = kotlin.math.abs(dx)
        val y = kotlin.math.abs(dy)
        if (maxOf(x, y) < threshold) return if (tap) RemoteKeyCode.KEYCODE_DPAD_CENTER else null
        if (x >= y * 1.25f) return if (dx > 0) RemoteKeyCode.KEYCODE_DPAD_RIGHT else RemoteKeyCode.KEYCODE_DPAD_LEFT
        if (y >= x * 1.25f) return if (dy > 0) RemoteKeyCode.KEYCODE_DPAD_DOWN else RemoteKeyCode.KEYCODE_DPAD_UP
        return null
    }
}
