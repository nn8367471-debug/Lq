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
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class FloatingMenuService : Service() {
    private lateinit var wm: WindowManager
    private var root: LinearLayout? = null
    private var expanded = false
    private lateinit var params: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (root != null) return START_NOT_STICKY
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 24; y = 180 }

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(3, 3, 3, 3)
            background = shape(Color.rgb(7, 17, 36), 18)
        }
        val handle = TextView(this).apply {
            text = "◈  AOV"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(15, 12, 15, 12)
            background = shape(Color.rgb(17, 91, 145), 16)
            setOnClickListener { toggle() }
            setOnTouchListener(dragListener())
        }
        shell.addView(handle)
        root = shell
        wm.addView(shell, params)
        return START_NOT_STICKY
    }

    private fun toggle() {
        val shell = root ?: return
        if (expanded) {
            while (shell.childCount > 1) shell.removeViewAt(1)
            expanded = false
            return
        }
        val items = listOf(
            "⌖  ĐƯỜNG ĐI" to "Ưu tiên tuyến có tầm nhìn; tránh đi sâu khi thiếu thông tin.",
            "◈  MỤC TIÊU" to "Kiểm tra trạng thái mục tiêu và vị trí đồng đội trước khi quyết định.",
            "⚔  GIAO TRANH" to "Đợi đồng đội ở gần và kiểm tra bản đồ trước khi mở giao tranh.",
            "✕  ĐÓNG MENU" to ""
        )
        items.forEach { (label, message) ->
            val item = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(Color.WHITE)
                setPadding(14, 12, 14, 12)
                background = shape(Color.rgb(19, 34, 59), 12)
                setOnClickListener {
                    if (message.isEmpty()) toggle()
                    else text = "$label\n$message"
                }
            }
            val lp = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 5 }
            shell.addView(item, lp)
        }
        expanded = true
    }

    private fun dragListener() = object : View.OnTouchListener {
        private var sx = 0
        private var sy = 0
        private var tx = 0f
        private var ty = 0f
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = params.x; sy = params.y; tx = e.rawX; ty = e.rawY; return true }
                MotionEvent.ACTION_MOVE -> {
                    params.x = sx + (e.rawX - tx).toInt()
                    params.y = sy + (e.rawY - ty).toInt()
                    root?.let { wm.updateViewLayout(it, params) }
                    return true
                }
                MotionEvent.ACTION_UP -> { v.performClick(); return true }
            }
            return false
        }
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius.toFloat()
        setStroke(1, Color.rgb(48, 151, 220))
    }

    override fun onDestroy() {
        root?.let { wm.removeView(it) }
        root = null
        super.onDestroy()
    }
}