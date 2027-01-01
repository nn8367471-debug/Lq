package com.aov.mapassistant

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.Path
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 15, 31)
    private val panel = Color.rgb(19, 31, 55)
    private val cyan = Color.rgb(67, 190, 255)
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 22, 18, 16)
            setBackgroundColor(bg)
        }

        val header = TextView(this).apply {
            text = "AOV  /  MAP ASSISTANT"
            textSize = 21f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(header)

        val sub = TextView(this).apply {
            text = "TRỢ LÝ CHIẾN THUẬT • BẢN THỬ"
            textSize = 11f
            setTextColor(cyan)
            setPadding(0, 5, 0, 14)
        }
        root.addView(sub)

        val map = MiniMapView(this)
        root.addView(map, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.15f
        ).apply { bottomMargin = 14 })

        val section = TextView(this).apply {
            text = "CÔNG CỤ TRẬN ĐẤU"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(2, 0, 0, 8)
        }
        root.addView(section)

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(toolButton("Đường đi an toàn", "Gợi ý: đi theo phần rừng an toàn, tránh khu vực chưa có tầm nhìn."))
        row1.addView(toolButton("Mục tiêu lớn", "Nhắc chiến thuật: kiểm tra vị trí đồng đội và đối thủ trước khi ăn mục tiêu."))
        root.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 0)
        }
        row2.addView(toolButton("Giao tranh", "Gợi ý: chờ đồng đội gần vị trí, quan sát bản đồ trước khi mở giao tranh."))
        row2.addView(toolButton("Tướng & kỹ năng", "Chọn tướng và xem ghi chú combo, vai trò, cách khắc chế trong bản cập nhật sau."))
        root.addView(row2)

        status = TextView(this).apply {
            text = "Chọn một công cụ để xem gợi ý."
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(panel)
            setPadding(14, 14, 14, 14)
            setLineSpacing(3f, 1f)
        }
        root.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 12 })

        val foot = TextView(this).apply {
            text = "BẢN ĐỒ MINH HỌA • Chưa đọc minimap trực tiếp từ game"
            textSize = 10f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 0)
        }
        root.addView(foot)
        setContentView(root)
    }

    private fun toolButton(label: String, message: String): TextView {
        return TextView(this).apply {
            text = label
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(panel)
            setPadding(8, 18, 8, 18)
            setOnClickListener { status.text = message }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginEnd = 7 }
        }
    }

    private class MiniMapView(context: android.content.Context) : View(context) {
        private val fill = Paint(3)
        private val line = Paint(3).apply {
            color = Color.rgb(111, 145, 183)
            style = Paint.Style.STROKE
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            fill.color = Color.rgb(22, 48, 62)
            canvas.drawRoundRect(0f, 0f, w, h, 22f, 22f, fill)
            fill.color = Color.rgb(35, 78, 75)
            canvas.drawCircle(w * .25f, h * .27f, w * .12f, fill)
            canvas.drawCircle(w * .72f, h * .72f, w * .13f, fill)
            canvas.drawCircle(w * .72f, h * .25f, w * .10f, fill)
            val p = Path().apply {
                moveTo(w * .12f, h * .88f); lineTo(w * .50f, h * .50f); lineTo(w * .88f, h * .12f)
                moveTo(w * .12f, h * .12f); lineTo(w * .50f, h * .50f); lineTo(w * .88f, h * .88f)
                moveTo(w * .08f, h * .50f); lineTo(w * .92f, h * .50f)
            }
            canvas.drawPath(p, line)
            drawDot(canvas, w * .12f, h * .88f, Color.rgb(60, 175, 255))
            drawDot(canvas, w * .88f, h * .12f, Color.rgb(255, 75, 95))
            drawDot(canvas, w * .50f, h * .50f, Color.rgb(255, 207, 76))
            drawDot(canvas, w * .12f, h * .12f, Color.rgb(60, 175, 255))
            drawDot(canvas, w * .88f, h * .88f, Color.rgb(255, 75, 95))
            fill.color = Color.WHITE
            fill.textSize = 25f
            fill.textAlign = Paint.Align.CENTER
            canvas.drawText("BẢN ĐỒ CHIẾN THUẬT", w / 2f, 30f, fill)
        }
        private fun drawDot(canvas: Canvas, x: Float, y: Float, color: Int) {
            fill.color = color
            canvas.drawCircle(x, y, 10f, fill)
        }
    }
}