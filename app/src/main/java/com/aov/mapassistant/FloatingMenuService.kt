package com.aov.mapassistant

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

class FloatingMenuService : Service() {
    private lateinit var wm: WindowManager
    private var root: FrameLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private var expanded = false
    private var touchSlop = 8

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (root != null) return START_NOT_STICKY
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        params = WindowManager.LayoutParams(
            dp(64), dp(64),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(18); y = dp(170) }

        val hud = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }

        val panel = View(this).apply {
            background = panelBackground()
            visibility = View.GONE
        }
        hud.addView(panel, FrameLayout.LayoutParams(dp(224), dp(218), Gravity.TOP or Gravity.START))

        addOrbitalAction(hud, "⌖", "ĐƯỜNG", "Ưu tiên đường có tầm nhìn. Khi mất dấu đối thủ, đừng đi sâu một mình.",
            Gravity.TOP or Gravity.START, dp(5), dp(5))
        addOrbitalAction(hud, "◈", "MỤC TIÊU", "Trước mục tiêu lớn: kiểm tra người còn sống, vị trí đồng đội và tầm nhìn.",
            Gravity.TOP or Gravity.END, dp(5), dp(5))
        addOrbitalAction(hud, "⚔", "GIAO TRANH", "Chờ đồng đội gần đó, để ý khống chế và luôn có đường rút.",
            Gravity.TOP or Gravity.START, dp(5), dp(91))
        addOrbitalAction(hud, "♜", "TƯỚNG", "Xem ghi chú combo, vai trò và cách khắc chế của tướng đang dùng.",
            Gravity.TOP or Gravity.END, dp(5), dp(91))

        val orb = TextView(this).apply {
            text = "AOV"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = orbBackground()
            elevation = dp(9).toFloat()
            contentDescription = "Mở hoặc thu gọn HUD chiến thuật"
            setOnTouchListener(dragListener())
        }
        hud.addView(orb, FrameLayout.LayoutParams(dp(62), dp(62), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        root = hud
        wm.addView(hud, params)
        return START_NOT_STICKY
    }

    private fun addOrbitalAction(
        parent: FrameLayout, icon: String, label: String, message: String,
        gravity: Int, marginX: Int, marginY: Int
    ) {
        val item = TextView(this).apply {
            text = "$icon\n$label"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(3), dp(3), dp(3), dp(3))
            background = actionBackground()
            elevation = dp(5).toFloat()
            contentDescription = label
            setOnClickListener {
                Toast.makeText(this@FloatingMenuService, message, Toast.LENGTH_LONG).show()
            }
        }
        val lp = FrameLayout.LayoutParams(dp(82), dp(82), gravity).apply {
            if (gravity and Gravity.END == Gravity.END) rightMargin = marginX else leftMargin = marginX
            topMargin = marginY
        }
        parent.addView(item, lp)
    }

    private fun toggle() {
        val view = root ?: return
        expanded = !expanded
        val panel = view.getChildAt(0)
        for (i in 1..4) view.getChildAt(i).visibility = if (expanded) View.VISIBLE else View.GONE
        panel.visibility = if (expanded) View.VISIBLE else View.GONE
        (view.getChildAt(5) as? TextView)?.text = if (expanded) "×" else "AOV"
        params.width = dp(if (expanded) 224 else 64)
        params.height = dp(if (expanded) 218 else 64)
        wm.updateViewLayout(view, params)
    }

    private fun dragListener() = object : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var downX = 0f
        private var downY = 0f
        private var moved = false

        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    downX = e.rawX
                    downY = e.rawY
                    moved = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt()
                    val dy = (e.rawY - downY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) moved = true
                    if (moved) {
                        params.x = (startX + dx).coerceAtLeast(0)
                        params.y = (startY + dy).coerceAtLeast(0)
                        root?.let { wm.updateViewLayout(it, params) }
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggle()
                    v.performClick()
                    return true
                }
                MotionEvent.ACTION_CANCEL -> return true
            }
            return false
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun orbBackground() = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        colors = intArrayOf(Color.rgb(0, 195, 255), Color.rgb(18, 65, 190), Color.rgb(9, 20, 58))
        gradientType = GradientDrawable.RADIAL_GRADIENT
        gradientRadius = dp(75).toFloat()
        setStroke(dp(2), Color.rgb(105, 229, 255))
    }

    private fun actionBackground() = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        colors = intArrayOf(Color.rgb(28, 63, 105), Color.rgb(8, 17, 37))
        gradientType = GradientDrawable.LINEAR_GRADIENT
        orientation = GradientDrawable.Orientation.TL_BR
        setStroke(dp(1), Color.rgb(49, 184, 255))
    }

    private fun panelBackground() = GradientDrawable().apply {
        setColor(Color.argb(218, 5, 12, 29))
        cornerRadius = dp(28).toFloat()
        setStroke(dp(1), Color.argb(190, 45, 173, 245))
    }

    override fun onDestroy() {
        root?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        root = null
        super.onDestroy()
    }
}
