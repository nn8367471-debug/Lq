package com.aov.mapassistant

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

class FloatingMenuService : Service() {
    private lateinit var wm: WindowManager
    private var root: LinearLayout? = null
    private var expanded = false
    private lateinit var params: WindowManager.LayoutParams
    private var touchSlop = 8

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (root != null) return START_NOT_STICKY
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(18); y = dp(170) }

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = shape(Color.rgb(7, 17, 36), 20)
        }

        val handle = TextView(this).apply {
            text = "AOV"
            textSize = 14f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = circle(Color.rgb(15, 112, 177))
            elevation = dp(5).toFloat()
            contentDescription = "Mở hoặc thu gọn menu chiến thuật AOV"
            setOnTouchListener(dragListener())
        }
        shell.addView(handle, LinearLayout.LayoutParams(dp(58), dp(58)))

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(7), 0, 0)
        }
        menu.addView(action("⌖", "ĐƯỜNG ĐI", "Ưu tiên đường có tầm nhìn. Nếu mất dấu đối thủ, tránh đi sâu một mình."))
        menu.addView(action("◈", "MỤC TIÊU", "Trước khi ăn mục tiêu: kiểm tra số người còn sống, vị trí đồng đội và tầm nhìn khu vực."))
        menu.addView(action("⚔", "GIAO TRANH", "Chờ đồng đội ở gần, để ý kỹ năng khống chế và lối rút trước khi lao vào."))
        menu.addView(action("♜", "TƯỚNG", "Chọn tướng đang dùng để xem ghi chú combo, vai trò và cách khắc chế."))
        menu.addView(action("×", "TẮT MENU NỔI", ""))
        shell.addView(menu)
        root = shell
        wm.addView(shell, params)

        // Store the menu as the second child so the round button can toggle it.
        handle.setOnClickListener { toggle() }
        return START_NOT_STICKY
    }

    private fun toggle() {
        val shell = root ?: return
        val menu = shell.getChildAt(1) ?: return
        expanded = !expanded
        menu.visibility = if (expanded) View.VISIBLE else View.GONE
        (shell.getChildAt(0) as? TextView)?.text = if (expanded) "×" else "AOV"
        params.width = WindowManager.LayoutParams.WRAP_CONTENT
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        wm.updateViewLayout(shell, params)
    }

    private fun action(icon: String, label: String, message: String): TextView =
        TextView(this).apply {
            text = "$icon   $label"
            textSize = 11f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = shape(Color.rgb(19, 34, 59), 12)
            val lp = LinearLayout.LayoutParams(dp(190), -2).apply { topMargin = dp(5) }
            layoutParams = lp
            setOnClickListener {
                if (label.startsWith("TẮT")) {
                    stopSelf()
                } else {
                    Toast.makeText(this@FloatingMenuService, message, Toast.LENGTH_LONG).show()
                }
            }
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
                        params.x = startX + dx
                        params.y = startY + dy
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

    private fun circle(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke(dp(2), Color.rgb(75, 205, 255))
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.rgb(48, 151, 220))
    }

    override fun onDestroy() {
        root?.let {
            try { wm.removeView(it) } catch (_: Exception) { }
        }
        root = null
        super.onDestroy()
    }
}
