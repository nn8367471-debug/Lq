package com.aov.mapassistant

import android.app.Activity
import android.media.projection.MediaProjectionManager
import android.widget.Toast
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.content.ClipData
import android.provider.Settings
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.EditText
import android.widget.Switch
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private val pickImageRequest = 701
    private val screenCaptureRequest = 702
    private val bg = Color.rgb(5, 10, 24)
    private val panel = Color.rgb(15, 25, 47)
    private val panel2 = Color.rgb(22, 36, 64)
    private val cyan = Color.rgb(57, 205, 255)
    private val muted = Color.rgb(145, 164, 193)
    private lateinit var output: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(18))
            background = gradient(bg, bg, 0)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(page) }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = column()
        brand.addView(text("AOV  /  TACTICAL", 19f, Color.WHITE, true))
        brand.addView(text("MAP ASSISTANT  •  v0.2", 10f, cyan, true).apply { setPadding(0, dp(4), 0, 0) })
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(pill("●  READY", Color.rgb(26, 75, 73), Color.rgb(93, 245, 196)))
        page.addView(top)

        val hero = column().apply {
            background = gradient(Color.rgb(18, 37, 70), Color.rgb(10, 19, 40), 22)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        hero.addView(text("TACTICAL CONTROL PANEL", 11f, cyan, true))
        hero.addView(text("Kiểm soát bản đồ. Chọn quyết định.", 17f, Color.WHITE, true).apply { setPadding(0, dp(6), 0, dp(3)) })
        hero.addView(text("Công cụ gợi ý chiến thuật — không tự điều khiển game.", 11f, muted))
        page.addView(hero, margin(top = 16, bottom = 12))

        val aiCard = column().apply {
            background = gradient(Color.rgb(16, 42, 72), Color.rgb(8, 20, 40), 18)
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        aiCard.addView(text("✦  AI COACH  /  CHATGPT", 12f, cyan, true))
        aiCard.addView(text("Hỏi chiến thuật hoặc gửi ảnh trận đấu để ChatGPT phân tích.", 11f, Color.WHITE).apply {
            setPadding(0, dp(6), 0, dp(10))
        })
        val aiRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val askAi = TextView(this).apply {
            text = "HỎI CHATGPT"
            textSize = 10f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(Color.rgb(20, 111, 166), Color.rgb(12, 57, 103), 12)
            setPadding(dp(8), dp(13), dp(8), dp(13))
            setOnClickListener { sharePromptToChatGPT() }
        }
        val analyzeImage = TextView(this).apply {
            text = "PHÂN TÍCH ẢNH"
            textSize = 10f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(Color.rgb(35, 82, 133), Color.rgb(15, 37, 76), 12)
            setPadding(dp(8), dp(13), dp(8), dp(13))
            setOnClickListener {
                val pick = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE) }
                startActivityForResult(Intent.createChooser(pick, "Chọn ảnh trận đấu"), pickImageRequest)
            }
        }
        aiRow.addView(askAi, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(7) })
        aiRow.addView(analyzeImage, LinearLayout.LayoutParams(0, -2, 1f))
        aiCard.addView(aiRow)
        val captureButton = TextView(this).apply {
            text = "▣  CHỤP MÀN HÌNH TRẬN ĐẤU"
            textSize = 11f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(Color.rgb(18, 117, 126), Color.rgb(10, 66, 84), 12)
            setPadding(dp(10), dp(13), dp(10), dp(13))
            setOnClickListener {
                val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(manager.createScreenCaptureIntent(), screenCaptureRequest)
            }
        }
        aiCard.addView(captureButton, margin(top = 8))
        aiCard.addView(text("Mở ChatGPT để trò chuyện; câu trả lời hiện trong ChatGPT, chưa nằm trực tiếp trong app.", 9f, muted).apply {
            setPadding(0, dp(9), 0, 0)
        })
        page.addView(aiCard, margin(bottom = 12))

        val overlayButton = TextView(this).apply {
            text = "◈  BẬT MENU NỔI TRÊN MÀN HÌNH"
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(Color.rgb(19, 112, 165), Color.rgb(13, 62, 112), 14)
            setPadding(dp(12), dp(15), dp(12), dp(15))
            setOnClickListener {
                if (android.provider.Settings.canDrawOverlays(this@MainActivity)) {
                    val hudIntent = Intent(this@MainActivity, FloatingMenuService::class.java)
                    if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(hudIntent) else startService(hudIntent)
                    output.text = "▸ Menu nổi đã được bật. Chạm nút AOV nổi để mở/thu gọn, giữ và kéo để di chuyển."
                } else {
                    startActivity(Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    ))
                }
            }
        }
        page.addView(overlayButton, margin(bottom = 12))

        val settingsButton = TextView(this).apply {
            text = "⚙  CÀI ĐẶT MODULE & KHÔI PHỤC"
            textSize = 11f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(Color.rgb(55, 72, 112), Color.rgb(24, 39, 72), 12)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            setOnClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
        }
        page.addView(settingsButton, margin(bottom = 12))

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = gradient(Color.rgb(13, 22, 42), Color.rgb(9, 16, 32), 20)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        menu.addView(text("QUICK MENU", 10f, muted, true).apply { setPadding(dp(2), 0, 0, dp(9)) })
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val mapTab = tab("MAP", true)
        val tacticTab = tab("TACTIC", false)
        val heroTab = tab("HERO", false)
        val moreTab = tab("MORE", false)
        val quickTabs = listOf(mapTab, tacticTab, heroTab, moreTab)
        fun selectQuickTab(index: Int) {
            quickTabs.forEachIndexed { tabIndex, view ->
                val selected = tabIndex == index
                view.setTextColor(if (selected) Color.WHITE else muted)
                view.background = gradient(
                    if (selected) Color.rgb(24, 102, 151) else Color.rgb(17, 29, 51),
                    if (selected) Color.rgb(18, 65, 112) else Color.rgb(12, 21, 39), 10
                )
                view.isSelected = selected
                view.contentDescription = "${view.text}" + if (selected) ", đang chọn" else ", chưa chọn"
            }
            output.text = when (index) {
                0 -> "BẢN ĐỒ CHIẾN THUẬT\n\nĐây là sơ đồ minh họa, chưa đọc minimap trực tiếp. Hãy tự đánh dấu vị trí đối thủ vừa lộ diện và ping đường đang nguy hiểm."
                1 -> "CHIẾN THUẬT\n\nĐẩy lính trước khi đảo đường. Chỉ tranh mục tiêu khi đủ người, có tầm nhìn và còn kỹ năng quan trọng. Nếu mất dấu nhiều đối thủ, lùi khỏi vùng nguy hiểm."
                2 -> "TRỢ LÝ TƯỚNG\n\nChọn tướng ở mục HERO SELECTOR bên dưới để xem hướng dẫn riêng về vị trí, kỹ năng và cách phối hợp."
                else -> "CÔNG CỤ KHÁC\n\nAI Coach hiện chuyển câu hỏi/ảnh sang ChatGPT. Theo dõi đối thủ và vị trí minimap hiện vẫn cần nhập hoặc quan sát thủ công."
            }
        }
        mapTab.setOnClickListener { selectQuickTab(0) }
        tacticTab.setOnClickListener { selectQuickTab(1) }
        heroTab.setOnClickListener { selectQuickTab(2) }
        moreTab.setOnClickListener { selectQuickTab(3) }
        tabs.addView(mapTab, weight())
        tabs.addView(tacticTab, weight())
        tabs.addView(heroTab, weight())
        tabs.addView(moreTab, weight())
        menu.addView(tabs)
        page.addView(menu)

        val mapTitle = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(17), 0, dp(8))
        }
        mapTitle.addView(text("BẢN ĐỒ CHIẾN THUẬT", 13f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        mapTitle.addView(text("MINI MAP / DEMO", 9f, cyan, true))
        page.addView(mapTitle)

        val interactiveMap = MiniMapView(this) { count ->
            output.text = "BẢN ĐỒ GHI CHÚ\\n\\nĐã đặt $count điểm đánh dấu nguy hiểm. Đây là điểm bạn tự đánh dấu, không phải vị trí địch được nhận diện tự động."
        }
        page.addView(interactiveMap, LinearLayout.LayoutParams(-1, dp(220)))
        val routeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val routeLabels = arrayOf("GANK TRÊN", "GANK GIỮA", "GANK DƯỚI", "RÚT LUI")
        routeLabels.forEachIndexed { index, label ->
            val routeButton = TextView(this).apply {
                text = label
                textSize = 8f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = gradient(Color.rgb(20, 91, 139), Color.rgb(10, 38, 73), 9)
                setPadding(dp(3), dp(10), dp(3), dp(10))
                setOnClickListener {
                    interactiveMap.setRoute(index)
                    output.text = "ĐƯỜNG ĐI ĐỀ XUẤT: $label\\n\\nĐây là tuyến minh họa trên sơ đồ, không phải đường đi được nhận diện từ trận đấu. Kiểm tra minimap và đồng đội trước khi di chuyển."
                }
            }
            routeRow.addView(routeButton, LinearLayout.LayoutParams(0, -2, 1f).apply { if (index < 3) marginEnd = dp(4) })
        }
        page.addView(routeRow, margin(top = 7, bottom = 7))
        page.addView(text("CHẠM BẢN ĐỒ: ĐÁNH DẤU NGUY HIỂM  •  NHẤN GIỮ: XÓA TẤT CẢ ĐIỂM", 9f, cyan, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(2))
        })

        page.addView(text("TACTICAL MODULES", 11f, muted, true).apply { setPadding(dp(2), dp(16), 0, dp(9)) })
        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r1.addView(module("⌖", "ĐƯỜNG ĐI", "Gợi ý tuyến di chuyển an toàn, ưu tiên khu vực có tầm nhìn."), weight())
        r1.addView(module("◈", "MỤC TIÊU", "Nhắc kiểm tra vị trí đồng đội và đối thủ trước mục tiêu lớn."), weight())
        page.addView(r1)
        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r2.addView(module("⚔", "GIAO TRANH", "Gợi ý chờ đồng đội, kiểm tra bản đồ và chọn thời điểm tham chiến."), weight())
        r2.addView(module("♜", "TƯỚNG", "Khu ghi chú combo, vai trò và cách khắc chế tướng."), weight())
        page.addView(r2.apply { setPadding(0, dp(9), 0, 0) })

        output = text("▸  Chọn một module để xem hướng dẫn.", 12f, Color.WHITE)
        output.background = gradient(Color.rgb(18, 31, 54), Color.rgb(12, 21, 39), 14)
        output.setPadding(dp(14), dp(14), dp(14), dp(14))
        page.addView(output, margin(top = 14))

        page.addView(text("LỘ TRÌNH & ĐẢO ĐƯỜNG", 13f, Color.WHITE, true).apply {
            setPadding(dp(2), dp(20), 0, dp(8))
        })
        page.addView(text("Chọn vai trò để xem kế hoạch tham khảo. Điều chỉnh theo thế lính, tầm nhìn và vị trí thực tế.", 10f, muted).apply {
            setPadding(dp(2), 0, 0, dp(9))
        })
        val routeRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        routeRow1.addView(routeButton("ĐI RỪNG") {
            output.text = "KẾ HOẠCH ĐI RỪNG\\n\\n1. Bắt đầu ở bãi phù hợp với hướng gank dự kiến và trợ giúp đồng đội.\\n2. Quan sát đường nào có đối thủ dâng cao, đồng đội còn máu và có khống chế.\\n3. Chỉ gank khi có góc tiếp cận và đường rút; nếu không có cơ hội, tiếp tục farm.\\n4. Trước mục tiêu lớn, kiểm tra số người, máu, chiêu và tầm nhìn.\\n5. Nếu rừng địch lộ ở nửa bản đồ đối diện, cân nhắc lấy tài nguyên an toàn hoặc hỗ trợ đường gần."
        }, weight())
        routeRow1.addView(routeButton("ĐƯỜNG TRÊN") {
            output.text = "KẾ HOẠCH ĐƯỜNG TRÊN\\n\\n1. Giữ lính ở vị trí an toàn khi chưa thấy rừng địch.\\n2. Chỉ đẩy cao khi biết vị trí đối thủ hoặc có hỗ trợ gần.\\n3. Đẩy xong mới đảo sông/chi viện; không bỏ đợt lính lớn vô ích.\\n4. Ping mất tích ngay khi đối thủ rời tầm nhìn.\\n5. Sau khi thắng trao đổi, ưu tiên lính và trụ thay vì đuổi sâu."
        }, weight())
        page.addView(routeRow1)
        val routeRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        routeRow2.addView(routeButton("ĐƯỜNG GIỮA") {
            output.text = "KẾ HOẠCH ĐƯỜNG GIỮA\\n\\n1. Dọn lính nhanh nhưng giữ kỹ năng thoát thân nếu sát thủ địch mất tích.\\n2. Đảo cánh có đồng đội sẵn sàng phối hợp và đối thủ đang dâng cao.\\n3. Không đi qua sông tối khi thiếu tầm nhìn.\\n4. Sau khi đảo đường, quay lại nhận lính đúng nhịp.\\n5. Ping hướng di chuyển nếu đối thủ giữa biến mất."
        }, weight())
        routeRow2.addView(routeButton("ĐƯỜNG DƯỚI / SP") {
            output.text = "KẾ HOẠCH ĐƯỜNG DƯỚI & HỖ TRỢ\\n\\n1. Theo dõi vị trí rừng địch trước khi đẩy cao.\\n2. Giữ kỹ năng bảo vệ chủ lực hoặc khống chế mục tiêu có thể phối hợp.\\n3. Kiểm soát bụi và lối vào sông cùng đồng đội.\\n4. Chỉ rời đường khi xạ thủ có thể farm an toàn.\\n5. Trước mục tiêu, thống nhất người mở tầm nhìn và người giữ sát thương."
        }, weight())
        page.addView(routeRow2.apply { setPadding(0, dp(8), 0, 0) })

        page.addView(text("NHẮC NHỞ THEO GIAI ĐOẠN", 11f, cyan, true).apply {
            setPadding(dp(2), dp(18), 0, dp(8))
        })
        val phaseRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        phaseRow.addView(routeButton("ĐẦU TRẬN") {
            output.text = "ĐẦU TRẬN\\n\\nƯu tiên ăn lính và tài nguyên an toàn. Quan sát hướng khởi đầu của rừng địch qua thông tin nhìn thấy. Tránh giao tranh kéo dài khi chưa rõ người hỗ trợ."
        }, weight())
        phaseRow.addView(routeButton("GIỮA TRẬN") {
            output.text = "GIỮA TRẬN\\n\\nĐẩy lính trước khi di chuyển. Đi cùng đồng đội để kiểm soát khu vực mục tiêu. Khi hơn người, lấy trụ hoặc mục tiêu gần nhất; không tách lẻ đuổi địch."
        }, weight())
        phaseRow.addView(routeButton("CUỐI TRẬN") {
            output.text = "CUỐI TRẬN\\n\\nĐi theo nhóm, giữ kỹ năng quan trọng và kiểm tra hồi sinh trước khi mở giao tranh. Không tự đi vào vùng tối. Sau khi thắng giao tranh, chọn công trình/mục tiêu có thể kết thúc an toàn."
        }, weight())
        page.addView(phaseRow)

        page.addView(text("CHỌN TÌNH HUỐNG ĐỂ NHẬN GỢI Ý", 11f, cyan, true).apply {
            setPadding(dp(2), dp(18), 0, dp(8))
        })
        val stateRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stateRow1.addView(routeButton("ĐANG DẪN") {
            output.text = "ĐANG DẪN\\n\\nBảo toàn lợi thế: đẩy lính trước khi ăn mục tiêu, đi cùng đồng đội và tránh đổi mạng không cần thiết. Ưu tiên công trình gần nhất sau khi thắng giao tranh."
        }, weight())
        stateRow1.addView(routeButton("ĐANG HÒA") {
            output.text = "THẾ TRẬN CÂN BẰNG\\n\\nTìm lợi thế nhỏ từ lính, tầm nhìn và số người. Chỉ mở giao tranh khi có kỹ năng phối hợp hoặc đối thủ mắc lỗi vị trí."
        }, weight())
        page.addView(stateRow1)
        val stateRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stateRow2.addView(routeButton("ĐANG THUA") {
            output.text = "ĐANG BỊ DẪN\\n\\nThu hẹp khu vực farm an toàn, dọn lính gần trụ và tránh đi lẻ. Chờ đối thủ mắc lỗi hoặc bắt lẻ có đủ đồng đội; không tranh mục tiêu khi thiếu người và tầm nhìn."
        }, weight())
        stateRow2.addView(routeButton("MẤT DẤU ĐỊCH") {
            output.text = "MẤT DẤU ĐỐI THỦ\\n\\nPing cảnh báo đường gần nhất, lùi khỏi bụi và không đi qua sông tối. Chỉ dùng vị trí cuối cùng nhìn thấy như dữ liệu cũ, không xem đó là vị trí hiện tại."
        }, weight())
        page.addView(stateRow2.apply { setPadding(0, dp(8), 0, 0) })

        page.addView(text("KIỂM TRA TRƯỚC GIAO TRANH", 11f, cyan, true).apply {
            setPadding(dp(2), dp(18), 0, dp(7))
        })
        page.addView(text("Tự đánh dấu theo tình hình trận. Trạng thái được lưu trên điện thoại.", 10f, muted).apply {
            setPadding(dp(2), 0, 0, dp(6))
        })
        val fightPrefs = getSharedPreferences("aov_fight_check", MODE_PRIVATE)
        val fightChecks = listOf(
            "Đồng đội chủ lực đang ở gần",
            "Đã kiểm tra vị trí rừng địch",
            "Có tầm nhìn lối vào giao tranh",
            "Chiêu quan trọng / phép bổ trợ sẵn sàng",
            "Có thể rút lui nếu giao tranh xấu"
        )
        val fightStatus = text("", 11f, Color.WHITE, true).apply {
            background = gradient(Color.rgb(18, 31, 54), Color.rgb(12, 21, 39), 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val fightToggles = mutableListOf<Switch>()
        fun refreshFightStatus() {
            val ready = fightToggles.count { it.isChecked }
            fightStatus.text = "ĐÃ KIỂM TRA: $ready/5\\n" + when {
                ready == 5 -> "Các điều kiện đã được đánh dấu. Vẫn cần đánh giá tình huống thực tế."
                ready >= 3 -> "Còn thiếu một số điều kiện. Kiểm tra lại trước khi mở giao tranh."
                else -> "Chưa đủ thông tin để chủ động giao tranh. Ưu tiên quan sát và giữ vị trí."
            }
        }
        fightChecks.forEachIndexed { index, label ->
            val check = Switch(this).apply {
                text = label
                textSize = 11f
                setTextColor(Color.WHITE)
                isChecked = fightPrefs.getBoolean("check_$index", false)
                setOnCheckedChangeListener { _, checked ->
                    fightPrefs.edit().putBoolean("check_$index", checked).apply()
                    refreshFightStatus()
                }
            }
            fightToggles.add(check)
            page.addView(check)
        }
        page.addView(fightStatus, margin(top = 6))
        refreshFightStatus()

        page.addView(text("TRỢ LÝ TRANG BỊ & KHẮC CHẾ", 11f, cyan, true).apply {
            setPadding(dp(2), dp(20), 0, dp(8))
        })
        page.addView(text("Gợi ý tình huống tổng quát; hãy đối chiếu phiên bản game và đội hình thực tế.", 10f, muted).apply {
            setPadding(dp(2), 0, 0, dp(8))
        })
        val buildRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buildRow1.addView(routeButton("ĐẤU SĨ / TOP") {
            output.text = "GỢI Ý TRANG BỊ ĐẤU SĨ\\n\\n• Khi bị dồn sát thương vật lý: cân nhắc giáp và khả năng chống chịu.\\n• Khi đối thủ hồi phục mạnh: cân nhắc trang bị giảm hồi phục phù hợp.\\n• Khi cần bám đuổi: ưu tiên hiệu ứng tăng tốc/áp sát nếu bộ trang bị cho phép.\\n• Khi đang dẫn: cân bằng sát thương và sống sót, đừng chỉ lên toàn sát thương.\\n\\nĐây là nguyên tắc chọn món theo tình huống, không phải build cố định."
        }, weight())
        buildRow1.addView(routeButton("SÁT THỦ / RỪNG") {
            output.text = "GỢI Ý TRANG BỊ SÁT THỦ\\n\\n• Đối thủ nhiều máu và chống chịu: chọn cách xuyên giáp/xuyên kháng phù hợp.\\n• Đối thủ nhiều khống chế: cân nhắc phương án phòng thủ hoặc giải khống chế nếu có.\\n• Đội đang thiếu sát thương: ưu tiên ngưỡng sát thương cần thiết nhưng vẫn phải có đường rút.\\n• Không lên theo thói quen; xem đội hình địch và trạng thái trận."
        }, weight())
        page.addView(buildRow1)
        val buildRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buildRow2.addView(routeButton("PHÁP SƯ") {
            output.text = "GỢI Ý TRANG BỊ PHÁP SƯ\\n\\n• Địch có hồi phục mạnh: cân nhắc giảm hồi phục phép.\\n• Địch lên kháng phép: cân nhắc xuyên kháng phép.\\n• Bị sát thủ áp sát: thêm lựa chọn sống sót/phòng thủ phù hợp.\\n• Cần cấu rỉa kéo dài: chú ý năng lượng, hồi chiêu và tầm kỹ năng."
        }, weight())
        buildRow2.addView(routeButton("XẠ THỦ / SP") {
            output.text = "GỢI Ý XẠ THỦ & HỖ TRỢ\\n\\n• Xạ thủ: ưu tiên giữ vị trí, sát thương ổn định và phòng thủ khi bị áp sát.\\n• Hỗ trợ: chọn chống chịu hoặc hiệu ứng hỗ trợ theo nguồn sát thương chủ lực của địch.\\n• Nếu đội thiếu mở giao tranh, trao đổi với đồng đội trước khi chọn hướng trang bị.\\n• Không rời chủ lực khi sát thủ địch chưa lộ diện."
        }, weight())
        page.addView(buildRow2.apply { setPadding(0, dp(8), 0, 0) })
        val matchupRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        matchupRow.addView(routeButton("GẶP SÁT THỦ") {
            output.text = "ĐỐI ĐẦU SÁT THỦ\\n\\n1. Theo dõi vị trí cuối cùng nhìn thấy; không tự đi vào bụi tối.\\n2. Giữ kỹ năng thoát thân hoặc khống chế để ngắt nhịp áp sát.\\n3. Đứng gần đồng đội có khả năng bảo vệ.\\n4. Cân nhắc trang bị phòng thủ nếu thường xuyên bị dồn sát thương.\\n5. Ping mất tích và lùi sớm khi không thấy sát thủ."
        }, weight())
        matchupRow.addView(routeButton("GẶP ĐỘI HỒI PHỤC") {
            output.text = "ĐỐI ĐẦU ĐỘI HỒI PHỤC\\n\\n1. Trao đổi với đồng đội để có nguồn giảm hồi phục phù hợp.\\n2. Tập trung hiệu ứng lên mục tiêu hồi phục mạnh, đúng thời điểm.\\n3. Đừng kéo dài giao tranh bất lợi khi đối thủ có lợi thế hồi phục.\\n4. Ưu tiên khống chế hoặc dồn sát thương phối hợp thay vì đánh rời rạc."
        }, weight())
        page.addView(matchupRow.apply { setPadding(0, dp(8), 0, 0) })
        val matchupRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        matchupRow2.addView(routeButton("GẶP NHIỀU KHỐNG CHẾ") {
            output.text = "ĐỐI ĐẦU NHIỀU KHỐNG CHẾ\\n\\n1. Không đi đầu khi chưa biết kỹ năng khống chế đã dùng chưa.\\n2. Giữ khoảng cách và chờ đối thủ dùng kỹ năng quan trọng.\\n3. Cân nhắc phương án chống chịu/giải khống chế phù hợp với tướng.\\n4. Chia góc tiến vào để tránh cả đội bị khống chế cùng lúc."
        }, weight())
        matchupRow2.addView(routeButton("GẶP NHIỀU ĐỠ ĐÒN") {
            output.text = "ĐỐI ĐẦU NHIỀU ĐỠ ĐÒN\\n\\n1. Không dồn toàn bộ kỹ năng vào tuyến trước nếu chủ lực địch còn an toàn.\\n2. Phối hợp xuyên giáp/xuyên kháng theo loại sát thương của đội.\\n3. Giữ vị trí để đánh liên tục, tránh bị mở giao tranh bất ngờ.\\n4. Chọn mục tiêu theo góc tiếp cận và khả năng kết liễu thực tế."
        }, weight())
        page.addView(matchupRow2.apply { setPadding(0, dp(8), 0, 0) })

        page.addView(text("NHẬT KÝ TRẬN ĐẤU", 11f, cyan, true).apply {
            setPadding(dp(2), dp(20), 0, dp(8))
        })
        page.addView(text("Ghi lại kết quả và điều cần cải thiện sau mỗi trận.", 10f, muted).apply {
            setPadding(dp(2), 0, 0, dp(8))
        })
        val journalPrefs = getSharedPreferences("aov_match_journal", MODE_PRIVATE)
        val journalOutput = text(
            journalPrefs.getString("entries", "Chưa có trận nào được ghi lại.") ?: "Chưa có trận nào được ghi lại.",
            10f, Color.WHITE
        ).apply {
            background = gradient(Color.rgb(18, 31, 54), Color.rgb(12, 21, 39), 12)
            setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        fun refreshJournal() {
            journalOutput.text = journalPrefs.getString("entries", "Chưa có trận nào được ghi lại.")
                ?: "Chưa có trận nào được ghi lại."
        }
        val journalButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("THẮNG", "THUA", "HÒA").forEach { result ->
            journalButtons.addView(routeButton(result) {
                val noteInput = EditText(this).apply {
                    hint = "Ghi chú: quyết định tốt/chưa tốt, mục tiêu bỏ lỡ, điều cần luyện..."
                    textSize = 12f
                    setTextColor(Color.WHITE)
                    setHintTextColor(muted)
                    minLines = 3
                    gravity = Gravity.TOP
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                }
                AlertDialog.Builder(this)
                    .setTitle("GHI NHẬT KÝ: $result")
                    .setView(noteInput)
                    .setNegativeButton("HỦY", null)
                    .setPositiveButton("LƯU") { _, _ ->
                        val stamp = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                        val note = noteInput.text.toString().trim().ifBlank { "Chưa thêm ghi chú." }
                        val old = journalPrefs.getString("entries", "") ?: ""
                        val entry = "[$stamp] $result\n$note"
                        val updated = (listOf(entry) + old.split("\n\n").filter { it.isNotBlank() })
                            .take(10).joinToString("\n\n")
                        journalPrefs.edit().putString("entries", updated).apply()
                        refreshJournal()
                        output.text = "Đã lưu nhật ký trận $result."
                    }
                    .show()
            }, weight())
        }
        page.addView(journalButtons)
        page.addView(journalOutput, margin(top = 8))

        page.addView(text("HERO SELECTOR", 11f, muted, true).apply {
            setPadding(dp(2), dp(18), 0, dp(8))
        })
        page.addView(text("CHỌN TƯỚNG ĐỂ XEM HƯỚNG DẪN", 14f, Color.WHITE, true).apply {
            setPadding(dp(2), 0, 0, dp(10))
        })
        page.addView(text("BẬT / TẮT TRỢ LÝ THEO TƯỚNG", 10f, cyan, true).apply {
            setPadding(dp(2), 0, 0, dp(7))
        })
        val assistRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        assistRow1.addView(heroToggle("Florentino"), LinearLayout.LayoutParams(0, -2, 1f))
        assistRow1.addView(heroToggle("Bijan"), LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(assistRow1)
        val assistRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        assistRow2.addView(heroToggle("Elsu"), LinearLayout.LayoutParams(0, -2, 1f))
        assistRow2.addView(heroToggle("Yue"), LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(assistRow2)
        val assistRow3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        assistRow3.addView(heroToggle("Grakk"), LinearLayout.LayoutParams(0, -2, 1f))
        assistRow3.addView(heroToggle("Zuka"), LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(assistRow3)
        val assistRow4 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        assistRow4.addView(heroToggle("Veres"), LinearLayout.LayoutParams(0, -2, 1f))
        assistRow4.addView(heroToggle("Butterfly"), LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(assistRow4)
        val assistRow5 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        assistRow5.addView(heroToggle("Aoi"), LinearLayout.LayoutParams(0, -2, 1f))
        assistRow5.addView(View(this), LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(assistRow5)
        val heroRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        heroRow1.addView(heroButton("FLORENTINO", "ĐƯỜNG TRÊN", "Giữ nhịp nhặt hoa, canh hướng lướt theo vị trí hoa. Đừng tung chiêu cuối khi chưa có góc tiếp cận; sau khi lao vào phải xác định đường rút."), weight())
        heroRow1.addView(heroButton("ZUKA", "ĐƯỜNG TRÊN", "Dùng kỹ năng áp sát để trao đổi nhanh rồi rút. Sau khi có lợi thế, kiểm tra rừng đối thủ trước khi đẩy cao; đừng đuổi mục tiêu vào vùng tối."), weight())
        page.addView(heroRow1)
        val heroRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        heroRow2.addView(heroButton("VERES", "ĐƯỜNG TRÊN", "Canh nội tại và giữ khoảng cách để nối chuỗi kỹ năng. Ưu tiên góc tung xích dễ trúng; nếu hụt khống chế thì lùi chờ hồi chiêu."), weight())
        heroRow2.addView(heroButton("BUTTERFLY", "ĐI RỪNG", "Theo dõi đường lính và trạng thái mục tiêu trước khi gank. Chọn giao tranh có thể kết liễu hoặc hỗ trợ hạ gục để tận dụng làm mới chiêu; tránh mở combat khi đồng đội chưa tới."), weight())
        heroRow2.addView(heroButton("AOI", "ĐI RỪNG", "Tận dụng dây móc để di chuyển qua địa hình và chọn góc tiếp cận bất ngờ. Canh điểm bám chắc trước khi lao vào; giữ chiêu rút lui nếu chưa rõ vị trí đối thủ. Khi gank, phối hợp khống chế với đồng đội thay vì tự lao sâu."), weight())
        page.addView(heroRow2.apply { setPadding(0, dp(8), 0, 0) })
        val heroRow3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        heroRow3.addView(heroButton("BIJAN", "ĐƯỜNG TRÊN", "Dùng chiêu cuối để tạo áp lực di chuyển và phối hợp với đồng đội. Chốt hướng đi trước khi khởi hành; báo tín hiệu để đồng đội chuẩn bị theo nhịp."), weight())
        heroRow3.addView(heroButton("ELSU", "ĐƯỜNG DƯỚI", "Giữ vị trí có tầm nhìn và đường rút. Dùng kỹ năng ngắm khi đối thủ khó tiếp cận hoặc đang lộ hướng di chuyển; đừng đứng yên quá lâu để ngắm khi đội đang cần sát thương liên tục. Đặt mắt/kiểm tra bụi theo tình huống."), weight())
        page.addView(heroRow3.apply { setPadding(0, dp(8), 0, 0) })
        val heroRow4 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        heroRow4.addView(heroButton("YUE", "ĐƯỜNG GIỮA", "Giữ khoảng cách và tận dụng tầm đánh để cấu rỉa trước giao tranh. Theo dõi sát thủ đối phương trước khi đứng cao; dùng chiêu cuối để tạo khoảng cách hoặc kết liễu khi có góc an toàn. Đẩy lính rồi mới đảo đường."), weight())
        heroRow4.addView(heroButton("GRakk", "ĐỠ ĐÒN / HỖ TRỢ", "Ẩn vị trí để tạo áp lực kéo, nhưng không câu kéo vô ích khi đồng đội ở xa. Ưu tiên mục tiêu ít cơ động hoặc đang mất tầm nhìn; báo hiệu trước khi tung khống chế và giữ vị trí bảo vệ chủ lực khi giao tranh tổng."), weight())
        page.addView(heroRow4.apply { setPadding(0, dp(8), 0, 0) })

        page.addView(text("BẢN ĐỒ MINH HỌA • CHƯA NHẬN DIỆN MINIMAP TRỰC TIẾP", 9f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        })
        setContentView(scroll)
        handleCaptureIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        handleCaptureIntent(intent)
    }

    private fun handleCaptureIntent(intent: Intent?) {
        val raw = intent?.getStringExtra("capture_uri") ?: return
        intent.removeExtra("capture_uri")
        run {
            val uri = Uri.parse(raw)
            val choices = arrayOf(
                "CẮT MINIMAP • GÓC TRÊN TRÁI",
                "CẮT MINIMAP • GÓC TRÊN PHẢI",
                "CẮT MINIMAP • GÓC DƯỚI TRÁI",
                "CẮT MINIMAP • GÓC DƯỚI PHẢI",
                "GỬI TOÀN BỘ ẢNH"
            )
            AlertDialog.Builder(this)
                .setTitle("CHỌN VÙNG MINIMAP")
                .setMessage("Chọn góc chứa minimap trên ảnh vừa chụp. Nếu không chắc, gửi toàn bộ ảnh.")
                .setItems(choices) { _, index ->
                    if (index == 4) shareImageForVision(uri, false, 0)
                    else shareImageForVision(uri, true, index)
                }
                .setNegativeButton("HỦY", null)
                .show()
        }
    }

    private fun sharePromptToChatGPT() {
        val prompt = "Bạn là trợ lý chiến thuật Liên Quân trong lúc tôi chơi trận. Trả lời tiếng Việt, ngắn gọn, ưu tiên mệnh lệnh dễ làm theo. " +
            "Khi tôi mô tả tình huống, hãy đánh giá vị trí và số người nhìn thấy, máu/kỹ năng nếu được cung cấp, thế lính, mục tiêu lớn và đường rút. " +
            "Sau đó chọn MỘT hành động ưu tiên: farm, gank, đẩy trụ, hỗ trợ mục tiêu, giữ vị trí hoặc rút lui; nêu lý do và điều kiện đổi quyết định. " +
            "Không tự suy ra vị trí địch đã khuất hay dữ liệu tôi chưa cung cấp. Nếu thiếu thông tin quan trọng, hỏi đúng một câu ngắn."
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, prompt)
        }
        startActivity(Intent.createChooser(send, "Mở trợ lý ChatGPT"))
    }

    @Deprecated("Deprecated in Android, retained for compatibility with the current project")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == screenCaptureRequest && resultCode == RESULT_OK && data != null) {
            val capture = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data)
            }
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(capture) else startService(capture)
            Toast.makeText(this, "Đã cấp quyền. Chuyển nhanh sang trận đấu; app sẽ chụp một khung hình sau vài giây.", Toast.LENGTH_LONG).show()
        }
        if (requestCode == pickImageRequest && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val choices = arrayOf("CẮT MINIMAP • GÓC TRÊN TRÁI", "CẮT MINIMAP • GÓC TRÊN PHẢI",
                "CẮT MINIMAP • GÓC DƯỚI TRÁI", "CẮT MINIMAP • GÓC DƯỚI PHẢI", "GỬI TOÀN BỘ ẢNH")
            AlertDialog.Builder(this)
                .setTitle("CHỌN VÙNG MINIMAP")
                .setItems(choices) { _, index ->
                    if (index == 4) shareImageForVision(uri, false, 0)
                    else shareImageForVision(uri, true, index)
                }
                .setNegativeButton("HỦY", null)
                .show()
        }
    }

    private fun shareImageForVision(source: Uri, crop: Boolean, corner: Int) {
        try {
            val original = contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Không đọc được ảnh")
            val bitmap = if (crop) {
                val cropW = (original.width * 0.38f).toInt().coerceAtLeast(1).coerceAtMost(original.width)
                val cropH = (original.height * 0.48f).toInt().coerceAtLeast(1).coerceAtMost(original.height)
                val left = if (corner == 1 || corner == 3) original.width - cropW else 0
                val top = if (corner == 2 || corner == 3) original.height - cropH else 0
                Bitmap.createBitmap(original, left, top, cropW, cropH)
            } else original
            val folder = File(cacheDir, "captures").apply { mkdirs() }
            val file = File(folder, "minimap-analysis-${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it) }
            if (bitmap !== original) bitmap.recycle()
            original.recycle()
            val outputUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val prompt = if (crop) {
                "Đây là vùng được cắt từ một góc ảnh trận Liên Quân, chưa chắc đã đúng toàn bộ minimap. Hãy xác định xem có minimap không. " +
                "Nếu có, mô tả các biểu tượng nhìn thấy và phân biệt đồng minh/đối thủ chỉ khi màu hoặc ký hiệu đủ rõ. " +
                "Không suy đoán vị trí tướng bị khuất; ghi rõ mức chắc chắn và yêu cầu ảnh toàn màn hình nếu vùng cắt không đủ."
            } else {
                "Phân tích ảnh toàn màn hình trận Liên Quân. Tìm minimap ở góc phù hợp, mô tả các biểu tượng nhìn thấy, phân biệt dữ liệu chắc chắn và phỏng đoán. " +
                "Không tự suy ra vị trí địch đã khuất. Đề xuất một hành động an toàn dựa trên thông tin thực sự đọc được."
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, outputUri)
                putExtra(Intent.EXTRA_TEXT, prompt)
                clipData = ClipData.newUri(contentResolver, "Vùng minimap", outputUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "Gửi ảnh để phân tích minimap"))
        } catch (_: Exception) {
            Toast.makeText(this, "Không thể xử lý ảnh này. Hãy thử chọn ảnh khác.", Toast.LENGTH_LONG).show()
        }
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun weight() = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(7) }
    private fun margin(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top); bottomMargin = dp(bottom) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun gradient(a: Int, b: Int, radius: Int): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a, b)).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(37, 63, 96))
        }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

    private fun pill(label: String, fill: Int, color: Int) = TextView(this).apply {
        text = label
        textSize = 9f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(color)
        gravity = Gravity.CENTER
        background = gradient(fill, fill, 30)
        setPadding(dp(10), dp(7), dp(10), dp(7))
    }

    private fun tab(label: String, selected: Boolean) = TextView(this).apply {
        text = label
        textSize = 10f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(if (selected) Color.WHITE else muted)
        background = gradient(
            if (selected) Color.rgb(24, 102, 151) else Color.rgb(17, 29, 51),
            if (selected) Color.rgb(18, 65, 112) else Color.rgb(12, 21, 39), 10
        )
        setPadding(0, dp(12), 0, dp(12))
    }

    private fun routeButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 10f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = gradient(Color.rgb(23, 75, 120), Color.rgb(10, 29, 57), 12)
        setPadding(dp(6), dp(14), dp(6), dp(14))
        setOnClickListener { action() }
    }

    private fun heroButton(name: String, role: String, guide: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = gradient(Color.rgb(22, 39, 67), Color.rgb(13, 23, 43), 14)
        setPadding(dp(11), dp(12), dp(9), dp(12))
        addView(text(name, 11f, Color.WHITE, true))
        addView(text(role, 9f, cyan, true).apply { setPadding(0, dp(4), 0, dp(6)) })
        addView(text("XEM HƯỚNG DẪN  ↗", 9f, cyan, true))
        setOnClickListener {
            val key = "hero_assist_" + name.lowercase().replace(" ", "_")
            val enabled = getSharedPreferences("aov_settings", MODE_PRIVATE).getBoolean(key, true)
            output.text = if (enabled) {
                "▸  $name  /  $role\n\n$guide\n\nGợi ý luyện tập thủ công; không tự điều khiển nhân vật."
            } else {
                "▸  Trợ lý $name đang tắt. Bật lại trong mục BẬT / TẮT TRỢ LÝ THEO TƯỚNG."
            }
        }
    }

    private fun heroToggle(name: String) = Switch(this).apply {
        val key = "hero_assist_" + name.lowercase().replace(" ", "_")
        textSize = 11f
        setTextColor(Color.WHITE)
        isChecked = getSharedPreferences("aov_settings", MODE_PRIVATE).getBoolean(key, true)
        fun showState(enabled: Boolean) {
            text = "$name  •  " + if (enabled) "● ON / ĐANG BẬT" else "○ OFF / ĐANG TẮT"
            setTextColor(if (enabled) Color.rgb(105, 235, 190) else Color.rgb(175, 185, 205))
            alpha = if (enabled) 1f else 0.82f
        }
        showState(isChecked)
        setOnCheckedChangeListener { _, enabled ->
            getSharedPreferences("aov_settings", MODE_PRIVATE).edit().putBoolean(key, enabled).apply()
            showState(enabled)
            output.text = "Trợ lý $name: " + if (enabled) "ĐANG BẬT — hướng dẫn tướng được mở." else "ĐANG TẮT — hướng dẫn tướng bị vô hiệu hóa."
        }
    }

    private fun module(symbol: String, title: String, message: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = gradient(Color.rgb(22, 39, 67), Color.rgb(13, 23, 43), 15)
        setPadding(dp(12), dp(13), dp(10), dp(13))
        addView(text(symbol, 21f, cyan, true))
        addView(text(title, 11f, Color.WHITE, true).apply { setPadding(0, dp(7), 0, dp(4)) })
        addView(text("MỞ MODULE  ↗", 9f, cyan, true))
        setOnClickListener { output.text = "▸  $title\n\n$message" }
    }

    private class MiniMapView(
        context: android.content.Context,
        private val onMarkersChanged: (Int) -> Unit
    ) : View(context) {
        private val markers = mutableListOf<Pair<Float, Float>>()
        private var downAt = 0L
        private var selectedRoute = -1
        private val paint = Paint(3)
        fun setRoute(route: Int) {
            selectedRoute = route
            invalidate()
        }
        init {
            val raw = context.getSharedPreferences("aov_map_notes", android.content.Context.MODE_PRIVATE)
                .getString("danger_markers", "") ?: ""
            raw.split(";").forEach { entry ->
                val parts = entry.split(",")
                if (parts.size == 2) {
                    val x = parts[0].toFloatOrNull()
                    val y = parts[1].toFloatOrNull()
                    if (x != null && y != null) markers.add(x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f))
                }
            }
        }
        private fun saveMarkers() {
            val raw = markers.joinToString(";") { "${it.first},${it.second}" }
            context.getSharedPreferences("aov_map_notes", android.content.Context.MODE_PRIVATE)
                .edit().putString("danger_markers", raw).apply()
        }
        private val roads = Paint(3).apply {
            color = Color.rgb(100, 133, 170)
            style = Paint.Style.STROKE
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            paint.color = Color.rgb(14, 42, 54)
            canvas.drawRoundRect(0f, 0f, w, h, 24f, 24f, paint)
            paint.color = Color.rgb(27, 67, 67)
            canvas.drawCircle(w * .25f, h * .27f, w * .13f, paint)
            canvas.drawCircle(w * .73f, h * .73f, w * .14f, paint)
            canvas.drawCircle(w * .73f, h * .25f, w * .10f, paint)
            val path = Path().apply {
                moveTo(w * .12f, h * .88f); lineTo(w * .50f, h * .50f); lineTo(w * .88f, h * .12f)
                moveTo(w * .12f, h * .12f); lineTo(w * .50f, h * .50f); lineTo(w * .88f, h * .88f)
                moveTo(w * .08f, h * .50f); lineTo(w * .92f, h * .50f)
            }
            canvas.drawPath(path, roads)
            if (selectedRoute >= 0) {
                val routePaint = Paint(3).apply {
                    color = Color.rgb(64, 231, 255)
                    style = Paint.Style.STROKE
                    strokeWidth = 9f
                    strokeCap = Paint.Cap.ROUND
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(16f, 9f), 0f)
                }
                val routePath = Path()
                when (selectedRoute) {
                    0 -> { routePath.moveTo(w * .12f, h * .88f); routePath.lineTo(w * .36f, h * .64f); routePath.lineTo(w * .63f, h * .38f); routePath.lineTo(w * .88f, h * .12f) }
                    1 -> { routePath.moveTo(w * .12f, h * .88f); routePath.lineTo(w * .5f, h * .5f); routePath.lineTo(w * .88f, h * .12f) }
                    2 -> { routePath.moveTo(w * .12f, h * .88f); routePath.lineTo(w * .38f, h * .65f); routePath.lineTo(w * .62f, h * .75f); routePath.lineTo(w * .88f, h * .88f) }
                    3 -> { routePath.moveTo(w * .58f, h * .48f); routePath.lineTo(w * .35f, h * .68f); routePath.lineTo(w * .12f, h * .88f) }
                }
                canvas.drawPath(routePath, routePaint)
                routePaint.pathEffect = null
                routePaint.style = Paint.Style.FILL
                val end = when (selectedRoute) {
                    0 -> w * .88f to h * .12f
                    1 -> w * .88f to h * .12f
                    2 -> w * .88f to h * .88f
                    else -> w * .12f to h * .88f
                }
                canvas.drawCircle(end.first, end.second, 12f, routePaint)
            }
            dot(canvas, w * .12f, h * .88f, Color.rgb(55, 174, 255))
            dot(canvas, w * .12f, h * .12f, Color.rgb(55, 174, 255))
            dot(canvas, w * .88f, h * .12f, Color.rgb(255, 76, 97))
            dot(canvas, w * .88f, h * .88f, Color.rgb(255, 76, 97))
            dot(canvas, w * .50f, h * .50f, Color.rgb(255, 205, 74))
            markers.forEach { point ->
                val x = point.first * w
                val y = point.second * h
                paint.color = Color.argb(90, 255, 55, 75)
                canvas.drawCircle(x, y, 18f, paint)
                paint.color = Color.rgb(255, 65, 85)
                canvas.drawCircle(x, y, 8f, paint)
                paint.color = Color.WHITE
                paint.textSize = 10f
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText("!", x, y - 13f, paint)
            }
            paint.color = Color.WHITE
            paint.textSize = 12f
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText("BLUE BASE", 16f, h - 15f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("RED BASE", w - 16f, 22f, paint)
        }
        override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    downAt = System.currentTimeMillis()
                    return true
                }
                android.view.MotionEvent.ACTION_UP -> {
                    val held = System.currentTimeMillis() - downAt
                    if (held >= 600L) {
                        markers.clear()
                    } else {
                        val nx = (event.x / width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (event.y / height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        if (markers.size >= 12) markers.removeAt(0)
                        markers.add(nx to ny)
                    }
                    saveMarkers()
                    invalidate()
                    onMarkersChanged(markers.size)
                    performClick()
                    return true
                }
                android.view.MotionEvent.ACTION_CANCEL -> return true
            }
            return true
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        private fun dot(canvas: Canvas, x: Float, y: Float, color: Int) {
            paint.color = color
            canvas.drawCircle(x, y, 8f, paint)
            paint.color = Color.argb(65, Color.red(color), Color.green(color), Color.blue(color))
            canvas.drawCircle(x, y, 15f, paint)
        }
    }
}