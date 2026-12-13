package io.github.avers2604.mytv.connect

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Kotlin presentation layer; network state and explicit authentication remain controller-owned. */
class ConnectActivity : ConnectControllerActivity() {
    private val foreground = Color.rgb(239, 244, 250)
    private val muted = Color.rgb(174, 190, 208)
    private val panel = Color.rgb(25, 39, 57)
    private val accent = Color.rgb(104, 190, 248)
    private var deviceName: TextView? = null

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun text(value: CharSequence, size: Float, color: Int = foreground, medium: Boolean = false) =
        TextView(this).apply {
            this.text = value
            textSize = size
            setTextColor(color)
            typeface = Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        }

    private fun surface(color: Int, radius: Int = 16, stroke: Int = Color.TRANSPARENT) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun focusBackground(primary: Boolean = false) = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), surface(0xff345a80.toInt(), 14, foreground))
        addState(intArrayOf(android.R.attr.state_focused), surface(0xff294b6b.toInt(), 14, accent))
        addState(intArrayOf(), surface(if (primary) 0xff24435e.toInt() else panel, 14, 0xff3d5067.toInt()))
    }

    override fun decorateRow(button: Button) {
        style(button, false)
        button.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
    }

    private fun style(button: Button, primary: Boolean) {
        button.background = focusBackground(primary)
        button.stateListAnimator = null
        button.isAllCaps = false
        button.setTextColor(foreground)
        button.textSize = 16f
        button.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        button.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        button.setPadding(dp(18), dp(12), dp(18), dp(12))
        button.minHeight = dp(58)
        button.minimumHeight = dp(58)
        button.isFocusable = true
    }

    override fun showConnectedName(name: String?) {
        deviceName?.text = when {
            name == null -> getString(R.string.dashboard_no_session)
            name.isEmpty() -> getString(R.string.dashboard_verified_session)
            else -> name
        }
    }

    override fun buildDashboard(actions: Array<Button>, status: TextView, saved: LinearLayout,
                                found: LinearLayout, controls: LinearLayout) {
        val config = resources.configuration
        val wide = DashboardLayout.wide(config.screenWidthDp, config.screenHeightDp)
        val root = LinearLayout(this).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff0a1626.toInt(), 0xff101728.toInt(), 0xff201a33.toInt()))
            setPadding(dp(if (wide) 28 else 16), dp(20), dp(if (wide) 28 else 16), dp(16))
        }
        val content = column()
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            isVerticalScrollBarEnabled = false
            addView(content, ViewGroup.LayoutParams(-1, -2))
        }
        val nav = column()
        if (wide) {
            val rail = ScrollView(this).apply {
                isVerticalScrollBarEnabled = false
                isFillViewport = true
                addView(nav, ViewGroup.LayoutParams(-1, -2))
            }
            nav.background = surface(0xff122032.toInt())
            nav.setPadding(dp(12), dp(16), dp(12), dp(16))
            root.addView(rail, LinearLayout.LayoutParams(dp(202), -1).apply { marginEnd = dp(22) })
            root.addView(scroll, LinearLayout.LayoutParams(0, -1, 1f))
        } else root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val heading = text(getString(R.string.app_name), if (wide) 29f else 25f, medium = true)
        content.addView(heading)
        content.addView(text(getString(R.string.dashboard_subtitle), 14f, muted).apply {
            setPadding(0, dp(4), 0, dp(16))
        })
        val card = column().apply {
            background = surface(0xff1a2c43.toInt(), 20, 0xff38516b.toInt())
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }
        card.addView(text(getString(R.string.dashboard_connection), 13f, muted))
        deviceName = text(getString(R.string.dashboard_no_session), 21f, medium = true)
        card.addView(deviceName)
        status.setTextColor(accent)
        status.textSize = 15f
        status.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        card.addView(status)
        content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        val sections = arrayListOf<Pair<Int, View>>()
        fun section(title: Int, indexes: IntArray, primary: Int = -1): LinearLayout {
            val block = column()
            val caption = text(getString(title), 20f, medium = true)
            block.addView(caption, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
            sections.add(title to block)
            val columns = DashboardLayout.columns(wide)
            indexes.toList().chunked(columns).forEach { group ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                group.forEachIndexed { index, id ->
                    val button = actions[id]
                    style(button, id == primary)
                    row.addView(button, LinearLayout.LayoutParams(0, -2, 1f).apply {
                        if (index > 0) marginStart = dp(10)
                    })
                }
                if (columns == 2 && group.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                block.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
            }
            content.addView(block, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
            return block
        }
        val discovery = section(R.string.dashboard_discovery, intArrayOf(0, 1), 0)
        discovery.addView(found)
        val pairing = section(R.string.dashboard_pairing, intArrayOf(2, 7))
        pairing.addView(text(getString(R.string.saved_title), 15f, muted))
        pairing.addView(saved)
        val remote = section(R.string.dashboard_remote, intArrayOf(3, 5))
        remote.addView(controls)
        section(R.string.dashboard_settings, intArrayOf(4, 6, 8))
        if (wide) {
            nav.addView(text("MY TV", 17f, muted, true).apply { setPadding(dp(10), 0, 0, dp(18)) })
            fun jump(label: Int, target: View) {
                val b = Button(this).apply {
                    setText(label)
                    setOnClickListener {
                        scroll.smoothScrollTo(0, target.top)
                        if (target is ViewGroup) target.requestFocus(View.FOCUS_FORWARD)
                    }
                }
                decorateRow(b)
                nav.addView(b)
            }
            jump(R.string.dashboard_home, card)
            sections.forEach { (title, block) -> jump(title, block) }
        }
        setContentView(root)
        if (wide) actions[0].requestFocus()
    }
}
