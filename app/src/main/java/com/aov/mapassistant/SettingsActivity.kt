package com.aov.mapassistant

import android.app.Activity
import android.content.Intent
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class SettingsActivity : Activity() {
    private val bg = Color.rgb(5, 10, 24)
    private val card = Color.rgb(15, 25, 47)
    private val cyan = Color.rgb(57, 205, 255)
    private val muted = Color.rgb(145, 164, 193)
    private val featurePrefs by lazy { getSharedPreferences("aov_hud_features", MODE_PRIVATE) }

    private val features = listOf(
        "BẢN ĐỒ" to "Bật thẻ hướng di chuyển và ghi chú tuyến gank/rút lui.",
        "MỤC TIÊU" to "Bật checklist kiểm tra lính, đồng đội và tầm nhìn trước mục tiêu.",
        "GIAO TRANH" to "Bật hướng dẫn quyết định mở giao tranh, chờ hoặc rút.",
        "TƯỚNG" to "Bật trợ lý tình huống cho các tướng đã hỗ trợ.",
        "TRANG BỊ" to "Bật ghi chú chọn trang bị theo đội hình đối thủ.",
        "ĐỐI THỦ" to "Bật sổ ghi nhớ vị trí cuối cùng nhìn thấy (nhập thủ công)."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(bg, Color.rgb(10, 20, 40))
            )
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(page) }

        page.addView(TextView(this).apply {
            text = "AOV  /  CÀI ĐẶT"
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        page.addView(TextView(this).apply {
            text = "QUẢN LÝ CÁC MODULE MENU NỔI"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setTextColor(cyan)
            setPadding(0, dp(5), 0, dp(16))
        })

        val info = TextView(this).apply {
            text = "Mỗi công tắc điều khiển riêng một module. Trạng thái được lưu trên máy và đồng bộ với menu nổi. Đây là các công cụ hướng dẫn thủ công; chưa phải nhận diện minimap tự động."
            textSize = 11f
            setTextColor(muted)
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = panelBackground()
        }
        page.addView(info, params(bottom = 14))

        features.forEach { (key, description) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(10), dp(10), dp(10))
                background = panelBackground()
            }
            val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            labels.addView(TextView(this).apply {
                text = key
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            })
            labels.addView(TextView(this).apply {
                text = description
                textSize = 10f
                setTextColor(muted)
                setPadding(0, dp(4), 0, 0)
            })
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            val toggle = Switch(this).apply {
                isChecked = featurePrefs.getBoolean(key, false)
                contentDescription = "Bật hoặc tắt $key"
                setOnCheckedChangeListener { _, checked ->
                    featurePrefs.edit().putBoolean(key, checked).apply()
                    sendBroadcast(Intent("com.aov.mapassistant.REFRESH_FEATURES").setPackage(packageName))
                }
            }
            row.addView(toggle)
            page.addView(row, params(bottom = 8))
        }

        val reset = Button(this).apply {
            text = "KHÔI PHỤC MẶC ĐỊNH"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(92, 43, 112))
            setOnClickListener {
                AlertDialog.Builder(this@SettingsActivity)
                    .setTitle("Khôi phục cài đặt?")
                    .setMessage("Tắt 6 module trong menu nổi. Các ghi chú đối thủ và nhật ký trận sẽ không bị xóa.")
                    .setNegativeButton("HỦY", null)
                    .setPositiveButton("XÁC NHẬN") { _, _ ->
                        featurePrefs.edit().clear().apply()
                        sendBroadcast(Intent("com.aov.mapassistant.REFRESH_FEATURES").setPackage(packageName))
                        recreate()
                    }
                    .show()
            }
        }
        page.addView(reset, params(top = 12, bottom = 10))

        val done = Button(this).apply {
            text = "QUAY LẠI"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(18, 86, 132))
            setOnClickListener { finish() }
        }
        page.addView(done, params())
        setContentView(scroll)
    }

    private fun panelBackground() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(card, Color.rgb(10, 19, 38))
    ).apply {
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), Color.rgb(37, 63, 96))
    }

    private fun params(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}