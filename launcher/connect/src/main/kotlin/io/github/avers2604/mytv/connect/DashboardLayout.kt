package io.github.avers2604.mytv.connect

/** Screen-width policy; no device model or network information needed. */
object DashboardLayout {
    @JvmStatic fun wide(widthDp: Int, heightDp: Int): Boolean = widthDp >= 720 && widthDp > heightDp
    @JvmStatic fun columns(wide: Boolean): Int = if (wide) 2 else 1
}
