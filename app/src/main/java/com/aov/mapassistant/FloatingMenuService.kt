package com.aov.mapassistant

import android.app.AlertDialog
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.os.Build
import android.content.pm.ServiceInfo
import android.os.CountDownTimer
import android.view.Gravity
import android.text.method.ScrollingMovementMethod
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.EditText
import android.widget.TextView
import kotlin.math.abs

class FloatingMenuService : Service() {
    private lateinit var wm: WindowManager
    private var root: FrameLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private var expanded = false
    private var touchSlop = 8
    private var adviceCard: TextView? = null
    private var objectiveTimer: CountDownTimer? = null
    private var timerRemainingMs: Long = 0L
    private var timerRunning = false
    private var expandedMenuWidth = 0
    private var menuContentWidth = 0
    private var actionButtonWidth = 0
    private val enabledActions = linkedSetOf<String>()
    private val actionViews = linkedMapOf<String, TextView>()
    private val featureRefreshReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { refreshActionStates() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val filter = android.content.IntentFilter("com.aov.mapassistant.REFRESH_FEATURES")
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(featureRefreshReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(featureRefreshReceiver, filter)
        }
    }

    private fun promoteToForeground() {
        val channelId = "aov_floating_hud"
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "AOV floating assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the user-enabled tactical overlay available over the game."
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
        val openApp = PendingIntent.getActivity(
            this,
            1001,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AOV Map Assistant đang chạy")
            .setContentText("Menu nổi được giữ hoạt động khi bạn chuyển sang game.")
            .setContentIntent(openApp)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1001, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        if (root != null) return START_STICKY
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        params = WindowManager.LayoutParams(
            dp(64), dp(64),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(18); y = dp(170) }

        val hud = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            isClickable = false
            isFocusable = false
        }
        expandedMenuWidth = minOf(dp(350), (resources.displayMetrics.widthPixels - dp(16)).coerceAtLeast(dp(220)))
        menuContentWidth = (expandedMenuWidth - dp(24)).coerceAtLeast(dp(196))
        actionButtonWidth = ((menuContentWidth - dp(12)) / 2).coerceAtLeast(dp(92))
        hud.addView(View(this).apply {
            background = panelBackground()
            visibility = View.GONE
        }, FrameLayout.LayoutParams(expandedMenuWidth, dp(650), Gravity.TOP or Gravity.START))

        val avatar = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_foreground)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            clipToOutline = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(25, 12, 55))
                setStroke(dp(2), Color.rgb(91, 140, 255))
            }
            clipToOutline = true
            elevation = dp(7).toFloat()
            contentDescription = "Avatar AOV Map Assistant"
            visibility = View.GONE
        }
        hud.addView(avatar, FrameLayout.LayoutParams(dp(44), dp(44), Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(10); topMargin = dp(5)
        })

        val header = TextView(this).apply {
            text = "AOV MAP ASSISTANT"
            textSize = 12f
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            letterSpacing = 0.07f
            setTextColor(Color.rgb(232, 213, 255))
            visibility = View.GONE
        }
        hud.addView(header, FrameLayout.LayoutParams(dp(220), dp(38), Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(62); topMargin = dp(8)
        })

        addAction(hud, "⌖", "BẢN ĐỒ", "BẢN ĐỒ & HƯỚNG DI CHUYỂN\nGANK TRÊN: bãi rừng gần đường trên → kiểm tra bụi sông → tiếp cận cùng đồng đội.\nGANK GIỮA: bãi rừng gần nhất → mép sông → kiểm tra bụi → phối hợp hai phía.\nGANK DƯỚI: bãi rừng gần đường dưới → kiểm tra bụi sông → vòng theo phía đồng đội.\nĐÁNH MỤC TIÊU: đẩy lính → tập hợp → kiểm tra lối vào → chiếm vị trí an toàn.\nRÚT LUI: đi về phía đồng đội/trụ gần nhất, tránh bụi chưa kiểm tra.\nĐây là lộ trình gợi ý; hãy đối chiếu minimap thực tế.", Gravity.TOP or Gravity.START, 12, 58)
        addAction(hud, "◈", "MỤC TIÊU", "TRƯỚC KHI ĂN MỤC TIÊU\n1. Đẩy lính ở ít nhất một đường gần đó.\n2. Kiểm tra số đồng đội còn sống và máu hiện tại.\n3. Cắm mắt/kiểm tra lối vào, không đứng tụm trong vùng kỹ năng.\n4. Nếu thiếu người hoặc đối thủ đến trước, lùi và đổi mục tiêu.", Gravity.TOP or Gravity.END, 12, 58)
        addAction(hud, "⚔", "GIAO TRANH", "QUYẾT ĐỊNH GIAO TRANH\nMỞ: đồng đội gần, chủ lực đối thủ lộ vị trí, bạn còn chiêu quan trọng.\nĐỢI: thiếu người, thiếu chiêu hoặc lính chưa đẩy.\nRÚT: mất lợi thế máu/người hoặc không còn đường thoát.\nSau khi thắng, ưu tiên trụ/mục tiêu thay vì đuổi sâu.", Gravity.TOP or Gravity.START, 12, 114)
        addAction(hud, "♜", "TƯỚNG", "HƯỚNG DẪN TƯỚNG\nFlorentino: giữ nhịp nhặt hoa, chọn hướng lướt và chuẩn bị đường rút.\nZuka: trao đổi nhanh rồi rút, coi chừng rừng đối thủ.\nVeres: giữ khoảng cách, canh nội tại; hụt khống chế thì lùi.\nButterfly/Aoi: chọn góc gank, đừng lao sâu khi đồng đội chưa theo.\nMở ứng dụng chính để xem ghi chú chi tiết từng tướng.", Gravity.TOP or Gravity.END, 12, 114)
        addAction(hud, "🛡", "TRANG BỊ", "CHỌN TRANG BỊ THEO TÌNH HUỐNG\n• Đối thủ hồi phục mạnh: cân nhắc trang bị giảm hồi phục.\n• Nhiều sát thương phép: ưu tiên kháng phép phù hợp vai trò.\n• Nhiều sát thương vật lý: cân nhắc giáp và hiệu ứng chống chịu.\n• Đang dẫn trước: giữ lợi thế, không mua đồ chỉ vì thấy đối thủ lên.\nKiểm tra chỉ số và phiên bản hiện tại trong game trước khi mua.", Gravity.TOP or Gravity.START, 12, 170)
        addAction(hud, "◎", "ĐỐI THỦ", "SỔ THEO DÕI ĐỐI THỦ (NHẬP THỦ CÔNG)\nGhi nhớ: tướng nào vừa lộ diện, xuất hiện ở đâu, và lần cuối bạn nhìn thấy.\nNếu đối thủ biến mất khỏi bản đồ, ping cảnh báo đường gần nhất và chơi lùi.\nỨng dụng không tự nhận diện hay theo dõi người chơi trong trận.", Gravity.TOP or Gravity.END, 12, 170)

        val enemyNoteButton = TextView(this).apply {
            text = "◎  GHI NHỚ ĐỊCH"
            textSize = 10.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            letterSpacing = 0.035f
            setTextColor(Color.rgb(230, 247, 255))
            setPadding(dp(8), dp(7), dp(8), dp(7))
            background = actionBackground()
            elevation = dp(5).toFloat()
            contentDescription = "Ghi nhớ vị trí đối thủ"
            isClickable = true
            isFocusable = false
            setOnClickListener { showEnemyNoteDialog() }
        }
        hud.addView(enemyNoteButton, FrameLayout.LayoutParams(menuContentWidth, dp(48), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = dp(232)
        })

        val objectiveTimerButton = TextView(this).apply {
            text = "◷  ĐẾM THỜI GIAN MỤC TIÊU"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = actionBackground()
            elevation = dp(5).toFloat()
            contentDescription = "Mở bộ đếm thời gian mục tiêu"
            isClickable = true
            isFocusable = false
            setOnClickListener { showObjectiveTimerDialog() }
        }
        hud.addView(objectiveTimerButton, FrameLayout.LayoutParams(dp(310), dp(48), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = dp(286)
        })

        adviceCard = TextView(this).apply {
            text = "CHỌN MỘT CHỨC NĂNG\n\nChạm vào thẻ để xem hướng dẫn. Dùng GHI NHỚ ĐỊCH để lưu lần cuối nhìn thấy."
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.TOP or Gravity.START
            setTextColor(Color.WHITE)
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = adviceBackground()
            visibility = View.GONE
            contentDescription = "Chi tiết hướng dẫn chiến thuật"
            movementMethod = ScrollingMovementMethod()
            isVerticalScrollBarEnabled = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        hud.addView(adviceCard, FrameLayout.LayoutParams(menuContentWidth, dp(292), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = dp(340)
        })

        val minimizeButton = TextView(this).apply {
            text = "−"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = actionBackground()
            elevation = dp(8).toFloat()
            contentDescription = "Thu nhỏ menu về nút AOV AI"
            visibility = View.GONE
            isClickable = true
            isFocusable = false
            setOnClickListener { closeMenu() }
        }
        hud.addView(minimizeButton, FrameLayout.LayoutParams(dp(36), dp(36), Gravity.TOP or Gravity.END).apply {
            topMargin = dp(8); rightMargin = dp(50)
        })

        val closeButton = TextView(this).apply {
            text = "×"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = actionBackground()
            elevation = dp(8).toFloat()
            contentDescription = "Đóng menu"
            visibility = View.GONE
            isClickable = true
            isFocusable = false
            setOnClickListener { confirmCloseMenu() }
        }
        hud.addView(closeButton, FrameLayout.LayoutParams(dp(36), dp(36), Gravity.TOP or Gravity.END).apply {
            topMargin = dp(8); rightMargin = dp(8)
        })

        val orb = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_foreground)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            clipToOutline = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(14, 12, 38))
                setStroke(dp(3), Color.rgb(66, 183, 255))
            }
            clipToOutline = true
            elevation = dp(10).toFloat()
            contentDescription = "Avatar trợ lý chiến thuật - chạm để mở menu"
            isClickable = true
            isFocusable = false
            setOnTouchListener(dragListener())
        }
        hud.addView(orb, FrameLayout.LayoutParams(dp(62), dp(62), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        root = hud
        wm.addView(hud, params)
        return START_STICKY
    }

    private fun addAction(parent: FrameLayout, icon: String, label: String, message: String,
                          gravityFlags: Int, marginX: Int, marginY: Int) {
        val item = TextView(this).apply {
            text = "$icon  $label"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = actionBackground()
            elevation = dp(5).toFloat()
            contentDescription = label
            isClickable = true
            isFocusable = false
            actionViews[label] = this
            refreshActionState(label, this)
            setOnClickListener {
                val prefs = getSharedPreferences("aov_hud_features", MODE_PRIVATE)
                if (label == "TƯỚNG") {
                    if (!prefs.getBoolean(label, false)) {
                        adviceCard?.text = "TRỢ LÝ TƯỚNG ĐANG TẮT\\n\\nMở CÀI ĐẶT MODULE và bật mục TƯỚNG để sử dụng."
                        adviceCard?.visibility = View.VISIBLE
                    } else {
                        openFeature(label)
                    }
                    return@setOnClickListener
                }
                val nowEnabled = !prefs.getBoolean(label, false)
                prefs.edit().putBoolean(label, nowEnabled).apply()
                refreshActionStates()
                adviceCard?.text = if (nowEnabled) "ĐÃ BẬT $label\\n\\n$message" else "ĐÃ TẮT $label\\n\\nBạn có thể bật lại trong menu hoặc phần Cài đặt."
                adviceCard?.visibility = View.VISIBLE
                root?.let { wm.updateViewLayout(it, params) }
                if (nowEnabled) openFeature(label)
            }
        }
        val lp = FrameLayout.LayoutParams(actionButtonWidth, dp(50), gravityFlags).apply {
            if (gravityFlags and Gravity.END == Gravity.END) rightMargin = dp(marginX) else leftMargin = dp(marginX)
            topMargin = dp(marginY)
        }
        parent.addView(item, lp)
    }

    private fun refreshActionState(label: String, item: TextView) {
        val enabled = getSharedPreferences("aov_hud_features", MODE_PRIVATE).getBoolean(label, false)
        if (enabled) enabledActions.add(label) else enabledActions.remove(label)
        val icon = when (label) {
            "BẢN ĐỒ" -> "⌖"
            "MỤC TIÊU" -> "◈"
            "GIAO TRANH" -> "⚔"
            "TƯỚNG" -> "♜"
            "TRANG BỊ" -> "🛡"
            else -> "◎"
        }
        item.text = if (enabled) "✓  $label  •  ON" else "$icon  $label  •  OFF"
        item.background = if (enabled) selectedActionBackground() else actionBackground()
        item.contentDescription = "$label, " + if (enabled) "đang bật" else "đang tắt"
        item.alpha = if (enabled) 1f else 0.82f
    }

    private fun refreshActionStates() {
        actionViews.forEach { (label, item) -> refreshActionState(label, item) }
    }

    private fun openFeature(label: String) {
        when (label) {
            "BẢN ĐỒ" -> showMapPlannerDialog()
            "MỤC TIÊU" -> showObjectiveChecklistDialog()
            "GIAO TRANH" -> showFightDecisionDialog()
            "TƯỚNG" -> showHeroAssistDialog()
            "TRANG BỊ" -> showItemAdvisorDialog()
            "ĐỐI THỦ" -> showEnemyNoteDialog()
        }
    }

    private fun showMapPlannerDialog() {
        val routes = arrayOf("GANK ĐƯỜNG TRÊN", "GANK ĐƯỜNG GIỮA", "GANK ĐƯỜNG DƯỚI", "HỖ TRỢ RỪNG", "RÚT LUI / VỀ TRỤ", "TẬP HỢP MỤC TIÊU")
        val dialog = AlertDialog.Builder(this)
            .setTitle("LẬP TUYẾN DI CHUYỂN")
            .setMessage("Chọn mục tiêu di chuyển. Sơ đồ là hướng dẫn chiến thuật, không phải tọa độ minimap trực tiếp.")
            .setItems(routes) { _, index ->
                val route = when (index) {
                    0 -> "Đường trên: đẩy lính vừa đủ → đi cùng lối có đồng đội → kiểm tra minimap trước khi vào sông → chỉ gank khi đối thủ đẩy cao."
                    1 -> "Đường giữa: dọn lính trước → chọn cánh có đồng đội khống chế → tránh đi qua bụi tối chưa kiểm tra → quay về nếu mất dấu rừng địch."
                    2 -> "Đường dưới: kiểm tra trạng thái xạ thủ/hỗ trợ → đi cùng đồng đội → tránh vòng sau trụ nếu không rõ vị trí rừng địch."
                    3 -> "Hỗ trợ rừng: xem bùa và đường gần nhất → ping trước khi di chuyển → không tranh bãi nếu thiếu người hoặc máu thấp."
                    4 -> "Rút lui: ưu tiên hướng có đồng đội/trụ gần nhất → tránh lối đi qua vùng tối → không quay lại chỉ để nhặt một đợt lính."
                    else -> "Tập hợp: đẩy lính gần mục tiêu → kiểm tra số người còn sống và lượng máu → đi cùng đội → nếu đối thủ đến trước và có lợi thế, lùi và đổi mục tiêu."
                }
                adviceCard?.text = "TUYẾN ĐƯỢC CHỌN\n\n\${routes[index]}\n\n$route\n\nĐối chiếu minimap thật trước khi di chuyển."
                adviceCard?.visibility = View.VISIBLE
                root?.let { wm.updateViewLayout(it, params) }
            }
            .setNegativeButton("ĐÓNG", null)
            .create()
        dialog.setOnShowListener { dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) }
        dialog.show()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    }

    private fun showObjectiveChecklistDialog() {
        val items = arrayOf(
            "Đường gần mục tiêu đã đẩy lính",
            "Đồng đội chủ lực còn sống và đủ máu",
            "Đã kiểm tra vị trí đối thủ trên minimap",
            "Có người kiểm tra lối vào, không đi vào bụi tối",
            "Có phương án rút nếu đối thủ đến trước"
        )
        val checks = items.map { label ->
            android.widget.CheckBox(this).apply {
                text = label
                textSize = 13f
                setTextColor(Color.WHITE)
                setPadding(dp(8), dp(7), dp(8), dp(7))
            }
        }
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
            checks.forEach { addView(it) }
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("KIỂM TRA TRƯỚC MỤC TIÊU")
            .setView(container)
            .setPositiveButton("ĐÁNH GIÁ", null)
            .setNegativeButton("ĐÓNG", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val done = checks.count { it.isChecked }
                val missing = items.filterIndexed { index, _ -> !checks[index].isChecked }
                val result = when {
                    done == items.size -> "ĐỦ ĐIỀU KIỆN CƠ BẢN: có thể cân nhắc mục tiêu sau khi kiểm tra lại minimap."
                    done >= 3 -> "CÒN THIẾU \${items.size - done} ĐIỀU KIỆN. Chỉ tiếp tục nếu đội có lợi thế rõ."
                    else -> "CHƯA AN TOÀN: ưu tiên đẩy lính, tập hợp và lấy thêm thông tin."
                }
                adviceCard?.text = "ĐÁNH GIÁ MỤC TIÊU: $done/\${items.size}\n\n$result\n\nCẦN BỔ SUNG:\n" +
                    if (missing.isEmpty()) "Không còn mục nào trong checklist." else missing.joinToString("\n") { "• $it" }
                adviceCard?.visibility = View.VISIBLE
                dialog.dismiss()
                root?.let { wm.updateViewLayout(it, params) }
            }
        }
        dialog.show()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    }

    private fun showFightDecisionDialog() {
        val allyOptions = arrayOf("Đội mình đông hơn", "Hai bên ngang người", "Đội mình thiếu người")
        val healthOptions = arrayOf("Máu và chiêu còn tốt", "Máu/chiêu ở mức trung bình", "Máu thấp hoặc thiếu chiêu quan trọng")
        val enemyOptions = arrayOf("Đã thấy phần lớn đối thủ", "Chỉ thấy một vài đối thủ", "Nhiều đối thủ đang mất dấu")
        var allies = 1
        var health = 0
        var vision = 1
        fun showResult() {
            val decision = when {
                allies == 2 || health == 2 || vision == 2 -> "RÚT / TRÁNH MỞ GIAO TRANH. Lùi về phía đồng đội và vùng có tầm nhìn."
                allies == 0 && health == 0 && vision == 0 -> "CÓ THỂ CHỦ ĐỘNG TẠO ÁP LỰC. Ping trước, chọn mục tiêu lộ vị trí và giữ đường rút."
                else -> "CHỜ THÊM THÔNG TIN. Giữ vị trí, không lao sâu; chỉ phản công khi đối thủ dùng kỹ năng quan trọng hoặc tách đội."
            }
            adviceCard?.text = "ĐÁNH GIÁ GIAO TRANH\n\nQuân số: \${allyOptions[allies]}\nTrạng thái: \${healthOptions[health]}\nTầm nhìn: \${enemyOptions[vision]}\n\n$decision\n\nĐánh giá dựa trên thông tin bạn chọn, không đọc dữ liệu trận tự động."
            adviceCard?.visibility = View.VISIBLE
            root?.let { wm.updateViewLayout(it, params) }
        }
        fun choose(index: Int, title: String, options: Array<String>, onChosen: (Int) -> Unit) {
            val dialog = AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(options, -1) { d, which ->
                    onChosen(which)
                    d.dismiss()
                    when (index) {
                        0 -> choose(1, "TRẠNG THÁI MÁU / KỸ NĂNG", healthOptions) { health = it }
                        1 -> choose(2, "TẦM NHÌN ĐỐI THỦ", enemyOptions) { vision = it; showResult() }
                    }
                }
                .setNegativeButton("HỦY", null)
                .create()
            dialog.setOnShowListener { dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) }
            dialog.show()
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        }
        choose(0, "SO SÁNH QUÂN SỐ", allyOptions) { allies = it }
    }

    private fun showItemAdvisorDialog() {
        val threats = arrayOf("Đội địch hồi phục mạnh", "Đội địch nhiều sát thương phép", "Đội địch nhiều sát thương vật lý", "Đội địch nhiều tướng chống chịu", "Đội địch nhiều khống chế")
        val tips = arrayOf(
            "Trao đổi với đồng đội để bố trí hiệu ứng giảm hồi phục phù hợp; tránh để nhiều người mua trùng không cần thiết.",
            "Cân nhắc kháng phép theo vai trò và nguồn sát thương phép thực tế; đừng bỏ qua vị trí đứng và né kỹ năng.",
            "Cân nhắc giáp hoặc hiệu ứng chống chịu phù hợp; kiểm tra ai đang gây sát thương chính trước khi chọn.",
            "Cân nhắc xuyên giáp/xuyên kháng theo loại sát thương đội bạn; phối hợp dồn sát thương thay vì đánh rời rạc.",
            "Ưu tiên vị trí an toàn và phương án chống khống chế phù hợp; không chỉ đổi trang bị mà bỏ qua cách vào giao tranh."
        )
        val dialog = AlertDialog.Builder(this)
            .setTitle("PHÂN TÍCH ĐỘI HÌNH ĐỊCH")
            .setItems(threats) { _, index ->
                adviceCard?.text = "ĐỐI SÁCH TRANG BỊ\n\n\${threats[index]}\n\n\${tips[index]}\n\nĐây là nguyên tắc chọn đồ; hãy đối chiếu bộ trang bị và phiên bản hiện tại trong game."
                adviceCard?.visibility = View.VISIBLE
                root?.let { wm.updateViewLayout(it, params) }
            }
            .setNegativeButton("ĐÓNG", null)
            .create()
        dialog.setOnShowListener { dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) }
        dialog.show()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    }

    private fun showHeroAssistDialog() {
        val heroes = arrayOf("Florentino", "Zuka", "Veres", "Butterfly", "Aoi", "Bijan", "Elsu")
        val situations = arrayOf("ĐI ĐƯỜNG / FARM", "TRAO ĐỔI / GANK", "GIAO TRANH TỔNG", "ĐANG THUA / THIẾU TIỀN", "MẤT DẤU ĐỊCH", "ĐANG DẪN TRƯỚC")
        val advice = arrayOf(
            arrayOf(
                "Giữ lính ở vị trí an toàn, ưu tiên ăn lính đủ vàng. Chỉ bước lên nhặt hoa khi biết vị trí rừng địch hoặc có đường lui.",
                "Chọn góc vào có khoảng trống để nhặt hoa. Nếu nhịp hoa bị phá hoặc đối thủ giữ khống chế, dừng trao đổi và lùi.",
                "Đợi đối thủ dùng khống chế quan trọng rồi mới tìm góc vào. Đừng lao sâu nếu đồng đội chưa ở gần; luôn chừa hướng lướt để thoát.",
                "Bỏ pha trao đổi dài. Giữ lính gần trụ, ăn phần tài nguyên an toàn và chờ đồng đội hỗ trợ trước khi tranh mục tiêu.",
                "Lùi khỏi bụi và sông khi rừng địch mất dấu. Ping cảnh báo; không dùng lướt để kiểm tra bụi tối.",
                "Đẩy lính rồi mới đảo đường. Dùng lợi thế để ép trụ hoặc kiểm soát mục tiêu, không đuổi một người quá sâu."
            ),
            arrayOf(
                "Ưu tiên trao đổi ngắn, tận dụng khi đối thủ vừa hụt kỹ năng. Đừng đứng lâu trong vùng hồi phục hoặc sát thương của đối thủ.",
                "Ping trước khi lao vào. Dùng chuỗi kỹ năng để áp sát nhanh rồi rút về; nếu không có đồng đội theo, chỉ cấu rỉa.",
                "Chờ tuyến trước mở giao tranh hoặc đối thủ lộ chủ lực. Vào sau khi kỹ năng khống chế nguy hiểm đã được dùng.",
                "Giữ lính gần trụ, tránh đổi chiêu kéo dài. Chỉ hỗ trợ giao tranh gần nếu có đường rút rõ ràng.",
                "Không đi qua sông một mình. Đánh dấu vị trí cuối cùng nhìn thấy và cảnh báo đường gần đó.",
                "Tận dụng quyền đẩy lính để hỗ trợ rừng hoặc ép trụ. Giữ kỹ năng rút lui, không đổi mạng khi đang có lợi thế."
            ),
            arrayOf(
                "Giữ khoảng cách vừa đủ để quan sát vòng nội tại. Đừng cố đánh khi kỹ năng khống chế chưa sẵn sàng hoặc lính đang ở vị trí xấu.",
                "Canh nhịp nội tại và hướng di chuyển của đối thủ. Nếu hụt khống chế, kết thúc trao đổi và lùi thay vì cố nối chiêu.",
                "Đứng ở rìa giao tranh, đánh mục tiêu gần và dễ chạm. Chỉ tiến sâu khi đồng đội đã tạo khoảng trống.",
                "Ưu tiên ăn lính an toàn và giữ kỹ năng tự bảo vệ. Tránh đứng cao một mình để tranh tài nguyên.",
                "Lùi về phía đồng đội, ping mất dấu và không dùng kỹ năng để dò bụi. Chờ thấy lại đối thủ rồi mới đẩy cao.",
                "Dùng sức ép đường để đi cùng đồng đội kiểm soát mục tiêu. Không bỏ vị trí chỉ để đuổi một mục tiêu thấp máu."
            ),
            arrayOf(
                "Hoàn thành vòng rừng an toàn, để ý đường nào có đồng đội khống chế và đối thủ đẩy cao. Không tranh bãi khi thiếu thông tin.",
                "Ping trước, chờ đối thủ dùng kỹ năng chạy trốn hoặc đứng tách đội hình. Nếu đồng đội không thể theo, bỏ pha gank.",
                "Không mở giao tranh đầu tiên. Chờ đối thủ thấp máu hoặc kỹ năng khống chế đã được dùng rồi mới chọn mục tiêu.",
                "Ưu tiên vòng rừng an toàn và gank có tỷ lệ thành công cao. Tránh xâm lăng một mình; đổi mục tiêu nếu thiếu người.",
                "Ping cảnh báo, kiểm tra các đường đang bị đẩy và tránh đi vào khu vực tối một mình. Ưu tiên bảo vệ bùa gần nhất.",
                "Biến lợi thế thành mục tiêu: rồng, Caesar hoặc trụ khi đủ người. Sau một mạng hạ gục, kiểm tra máu và vị trí địch trước khi tiếp tục."
            ),
            arrayOf(
                "Chọn vòng rừng và đường gank dựa trên lính, máu đồng đội và vị trí đối thủ. Đừng dùng dây để vào khu vực chưa có thông tin.",
                "Chọn điểm móc và điểm đáp trước khi tiếp cận. Ping đồng đội; nếu mục tiêu còn kỹ năng thoát hoặc có nhiều khống chế, chờ thời cơ khác.",
                "Giữ góc tiếp cận bên hông hoặc phía sau. Tránh lao thẳng vào đội hình còn đủ khống chế; giữ sẵn đường thoát.",
                "Farm phần rừng an toàn, phối hợp cùng đồng đội và tránh xâm lăng khi thiếu tầm nhìn. Chỉ gank khi có góc vào và ra.",
                "Không móc dây vào bụi tối để kiểm tra. Ping vị trí cuối cùng thấy địch và chọn đường di chuyển an toàn.",
                "Dùng cơ động để tạo áp lực ở cánh hoặc bắt mục tiêu lẻ khi có thông tin. Đừng dùng hết kỹ năng di chuyển nếu sắp tranh mục tiêu."
            ),
            arrayOf(
                "Ưu tiên dọn lính và quan sát hai cánh. Chỉ dùng chiêu cuối khi đã xác định hướng đến và đồng đội có thể phối hợp.",
                "Báo trước đường di chuyển bằng ping; chọn điểm đáp có đồng đội hỗ trợ và tránh đáp vào vùng tối chưa kiểm tra.",
                "Dùng khả năng mở giao tranh để tạo lợi thế quân số, nhưng chờ đồng đội sẵn sàng. Không tự mở khi chủ lực còn xa.",
                "Giữ đường an toàn, farm gần trụ và dùng chiêu cuối để hỗ trợ từ xa khi có thông tin rõ.",
                "Không bay vào khu vực mất tầm nhìn chỉ để tìm đối thủ. Ghi nhận vị trí cuối cùng thấy địch và báo đồng đội.",
                "Tận dụng quyền di chuyển để tạo áp lực ở cánh hoặc hỗ trợ mục tiêu; luôn tính đường đáp và đường rút."
            ),
            arrayOf(
                "Giữ vị trí sau tuyến trước, dùng tầm nhìn và bẫy để kiểm soát lối vào; không đứng lộ ở cùng một chỗ quá lâu.",
                "Chỉ ngắm bắn khi có khoảng trống và đồng đội che chắn. Nếu đối thủ áp sát, ưu tiên đổi vị trí thay vì cố ngắm.",
                "Đánh mục tiêu an toàn trong tầm, đặt bẫy ở lối di chuyển hợp lý và giữ khoảng cách với sát thủ.",
                "Ưu tiên farm an toàn, tránh đứng cao khi không thấy sát thủ đối phương; phối hợp đồng đội để lấy lại tầm nhìn.",
                "Dùng bẫy và thông tin nhìn thấy để cảnh báo đường nguy hiểm; không suy đoán vị trí địch đã khuất.",
                "Tận dụng tầm bắn để cấu rỉa trước mục tiêu, nhưng đổi vị trí sau khi lộ vị trí và giữ kỹ năng tự bảo vệ."
            )
        )
        val dialog = AlertDialog.Builder(this)
            .setTitle("CHỌN TRỢ LÝ TƯỚNG")
            .setItems(heroes) { _, heroIndex ->
                var selectedSituation = situations.first()
                val situationDialog = AlertDialog.Builder(this)
                    .setTitle(heroes[heroIndex] + " • BẠN ĐANG GẶP TÌNH HUỐNG NÀO?")
                    .setItems(situations + if (heroIndex == 5 || heroIndex == 6) arrayOf("ĐƯỜNG ĐI / ĐẢO ĐƯỜNG") else emptyArray()) { _, situationIndex ->
                        if (situationIndex == situations.size && (heroIndex == 5 || heroIndex == 6)) {
                            showHeroRouteDialog(heroes[heroIndex])
                        } else {
                            selectedSituation = situations[situationIndex]
                            adviceCard?.text = heroes[heroIndex].uppercase() + "\n" +
                                situations[situationIndex] + "\n\n" +
                                advice[heroIndex][situationIndex] +
                                "\n\nĐây là gợi ý thủ công. Hãy đối chiếu minimap, máu và vị trí đồng đội trước khi làm theo."
                            adviceCard?.visibility = View.VISIBLE
                            root?.let { wm.updateViewLayout(it, params) }
                        }
                    }
                    .setNegativeButton("QUAY LẠI", null)
                    .setNeutralButton("HỎI CHATGPT", null)
                    .create()
                situationDialog.setOnShowListener {
                    situationDialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                        shareHeroSituation(heroes[heroIndex], selectedSituation)
                        situationDialog.dismiss()
                    }
                }
                situationDialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                situationDialog.show()
            }
            .setNegativeButton("ĐÓNG", null)
            .create()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        dialog.show()
    }

    private fun showHeroRouteDialog(hero: String) {
        val routes = if (hero == "Bijan") {
            arrayOf("ĐI ĐƯỜNG TÀ / ĐẢO GIỮA", "CHIÊU CUỐI HỖ TRỢ TOÀN BẢN ĐỒ", "RÚT LUI SAU GIAO TRANH", "TÌM ĐỊCH ÍT MÁU NHẤT")
        } else {
            arrayOf("ĐƯỜNG RỒNG / GIỮ VỊ TRÍ", "ĐẢO RA GIỮA CÙNG HỖ TRỢ", "ĐỔI VỊ TRÍ SAU KHI LỘ DIỆN", "TÌM ĐỊCH ÍT MÁU NHẤT")
        }
        val descriptions = if (hero == "Bijan") arrayOf(
            "SƠ ĐỒ TUYẾN (MINH HỌA)\nĐƯỜNG TÀ → MÉP SÔNG CÓ TẦM NHÌN → LỐI VÀO GIỮA → PHỐI HỢP GANK → QUAY LẠI ĐƯỜNG TÀ.\n\nĐẩy lính trước khi rời đường. Đi cùng tầm nhìn/đồng đội; nếu mất dấu rừng địch thì bỏ đoạn qua sông.",
            "SƠ ĐỒ TUYẾN (MINH HỌA)\nVỊ TRÍ HIỆN TẠI → KIỂM TRA ĐƯỜNG ĐỒNG MINH → CHỌN ĐIỂM ĐẾN AN TOÀN → BÁO HIỆU → DÙNG CHIÊU CUỐI → ĐỒNG ĐỘI TIẾP ỨNG.\n\nChỉ chọn điểm đáp đã nhìn thấy hoặc đồng đội xác nhận. Không lao vào vùng tối hay điểm có nhiều khống chế.",
            "SƠ ĐỒ TUYẾN (MINH HỌA)\nĐIỂM GIAO TRANH → LỐI RÚT VỀ ĐỒNG ĐỘI → TRỤ / KHU VỰC AN TOÀN.\n\nSau khi mở giao tranh, đánh giá máu và quân số. Nếu đồng đội chưa theo kịp, lùi về tuyến trước thay vì tiếp tục đuổi."
        ) else arrayOf(
            "SƠ ĐỒ TUYẾN (MINH HỌA)\nĐƯỜNG RỒNG → BỤI / MÉP SÔNG ĐÃ ĐƯỢC KIỂM TRA → GIỮ SAU TUYẾN TRƯỚC → BẢO VỆ TRỤ.\n\nƯu tiên ăn lính và giữ khoảng cách. Không tự đi vào sông khi hỗ trợ chưa đi cùng.",
            "SƠ ĐỒ TUYẾN (MINH HỌA)\nDỌN LÍNH ĐƯỜNG RỒNG → ĐI CÙNG HỖ TRỢ QUA LỐI CÓ TẦM NHÌN → MÉP GIỮA → CẤU RỈA / HỖ TRỢ → QUAY VỀ ĐƯỜNG RỒNG.\n\nChỉ đảo đường khi đợt lính đã xử lý và biết vị trí sát thủ đối phương.",
            "SƠ ĐỒ TUYẾN (MINH HỌA)\nVỊ TRÍ BẮN → ĐỔI SANG GÓC BÊN CẠNH CÓ ĐỒNG ĐỘI → GIỮ KHOẢNG CÁCH → LÙI VỀ TRỤ KHI BỊ ÁP SÁT.\n\nKhông đứng yên ở một bụi sau khi đã lộ vị trí. Bẫy chỉ hỗ trợ kiểm soát lối đi, không thay thế tầm nhìn."
        )
        val dialog = AlertDialog.Builder(this)
            .setTitle(hero + " • CHỌN TUYẾN DI CHUYỂN")
            .setItems(routes) { _, index ->
                if (index == 3) {
                    showLowestHpTargetDialog(hero)
                } else {
                    adviceCard?.text = hero + "\n" + routes[index] + "\n\n" + descriptions[index] +
                        "\n\nĐây là sơ đồ chiến thuật khái quát, không phải minimap trực tiếp. Hãy đối chiếu bản đồ trận hiện tại."
                    adviceCard?.visibility = View.VISIBLE
                    root?.let { wm.updateViewLayout(it, params) }
                }
            }
            .setNegativeButton("ĐÓNG", null)
            .create()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        dialog.show()
    }

    private fun showLowestHpTargetDialog(hero: String) {
        val lanes = arrayOf("ĐƯỜNG TÀ", "ĐƯỜNG GIỮA", "ĐƯỜNG RỒNG", "KHU VỰC RỪNG / SÔNG")
        AlertDialog.Builder(this)
            .setTitle("$hero • CHỌN VỊ TRÍ ĐỊCH ÍT MÁU")
            .setMessage("Chọn đường nơi bạn vừa nhìn thấy địch có lượng máu thấp nhất. App chưa tự đọc minimap hoặc thanh máu; hãy chọn theo thông tin bạn xác nhận.")
            .setItems(lanes) { _, laneIndex ->
                val hpBands = arrayOf("RẤT THẤP (dưới 20%)", "THẤP (20–40%)", "TRUNG BÌNH (40–60%)", "TRÊN 60% / KHÔNG CHẮC")
                AlertDialog.Builder(this)
                    .setTitle("XÁC NHẬN MỨC MÁU ĐỊCH")
                    .setItems(hpBands) { _, hpIndex ->
                        val lane = lanes[laneIndex]
                        val hp = hpBands[hpIndex]
                        val route = when (laneIndex) {
                            0 -> "Vị trí hiện tại → đường có tầm nhìn gần Đường Tà → tiếp cận cùng đồng đội → giữ đường rút."
                            1 -> "Vị trí hiện tại → lối sông đã kiểm tra → mép Đường Giữa → phối hợp đồng đội; tránh bụi tối."
                            2 -> "Vị trí hiện tại → lối an toàn về phía Đường Rồng → đi cùng đồng đội → không băng qua vùng tối."
                            else -> "Vị trí hiện tại → kiểm tra minimap và lối sông → chỉ tiến vào khi có tầm nhìn/đồng đội xác nhận."
                        }
                        val heroTip = if (hero == "Bijan") {
                            "Bijan: đẩy lính trước khi rời đường; chỉ dùng chiêu cuối khi đã xác nhận điểm đến và đồng đội có thể theo."
                        } else {
                            "Elsu: giữ vị trí sau đồng đội; không tự đi sâu để đuổi mục tiêu, ưu tiên góc bắn an toàn."
                        }
                        val caution = if (hpIndex == 3) {
                            "Máu mục tiêu chưa chắc thấp: xác nhận lại trước khi quyết định truy đuổi."
                        } else {
                            "Ưu tiên mục tiêu ít máu chỉ khi đường tiếp cận an toàn và có thể rút lui."
                        }
                        val heroSpecific = if (hero == "Bijan") {
                            "LƯU Ý CHIÊU CUỐI BIJAN: TƯỜNG / ĐỊA HÌNH CÓ THỂ CHẶN ĐƯỜNG. Kiểm tra tuyến có thông thoáng không; nếu bị chắn, đổi sang lối vòng có tầm nhìn hoặc không truy đuổi. Không giả định chiêu cuối xuyên qua tường."
                        } else {
                            "LƯU Ý ELSU: Không áp dụng quy tắc chiêu cuối Bijan. Chọn góc bắn có tầm nhìn, đứng sau đồng đội và giữ khoảng cách; đổi vị trí nếu đối phương áp sát."
                        }
                        adviceCard?.text = "$hero • HƯỚNG TỚI ĐỊCH ÍT MÁU NHẤT\\n\\nThông tin bạn chọn: $lane • $hp\\n\\nTUYẾN GỢI Ý (MINH HỌA)\\n$route\\n\\n$heroTip\\n\\n$heroSpecific\\n\\n$caution\\n\\nĐây là lựa chọn thủ công, không phải phát hiện tự động hay đường dẫn GPS trên minimap. Nếu địch đã khuất tầm nhìn, chỉ dùng vị trí cuối cùng làm tham khảo."
                        adviceCard?.visibility = View.VISIBLE
                        root?.let { wm.updateViewLayout(it, params) }
                    }
                    .setNegativeButton("QUAY LẠI", null)
                    .create().also { it.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY); it.show() }
            }
            .setNegativeButton("QUAY LẠI", null)
            .create().also { it.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY); it.show() }
    }

    private fun shareHeroSituation(hero: String, situation: String) {
        val prompt = "Bạn là trợ lý chiến thuật Liên Quân Mobile. Tôi đang chơi $hero và gặp tình huống: $situation. Hãy hỏi thêm những thông tin còn thiếu nếu cần, sau đó đưa ra 1-3 hành động ưu tiên ngay lúc này. Xem xét vị trí đồng đội, máu, kỹ năng đang hồi, lính, mục tiêu lớn và vị trí cuối cùng nhìn thấy của đối thủ. Phân biệt điều chắc chắn với giả định; không bịa dữ liệu trận đấu. Trả lời ngắn gọn bằng tiếng Việt."
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, prompt)
        }
        val chooser = Intent.createChooser(sendIntent, "Gửi tình huống sang ChatGPT hoặc ứng dụng khác")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(chooser)
    }

    private fun toggle() {
        if (expanded) return
        val view = root ?: return
        expanded = true
        for (i in 0 until view.childCount - 1) view.getChildAt(i).visibility = View.VISIBLE
        view.getChildAt(view.childCount - 1).visibility = View.GONE
        params.width = expandedMenuWidth
        params.height = dp(650)
        params.x = params.x.coerceAtMost((resources.displayMetrics.widthPixels - params.width).coerceAtLeast(0))
        params.y = params.y.coerceAtMost((resources.displayMetrics.heightPixels - params.height).coerceAtLeast(0))
        view.requestLayout()
        wm.updateViewLayout(view, params)
    }

    private fun confirmCloseMenu() {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Đóng menu?")
            .setMessage("Bạn có chắc muốn thu gọn menu chiến thuật nổi không?")
            .setNegativeButton("HỦY", null)
            .setPositiveButton("XÁC NHẬN") { _, _ -> closeMenu() }
            .create()
        dialog.setOnShowListener { dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) }
        dialog.show()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    }

    private fun closeMenu() {
        val view = root ?: return
        expanded = false
        for (i in 0 until view.childCount - 1) view.getChildAt(i).visibility = View.GONE
        view.getChildAt(view.childCount - 1).visibility = View.VISIBLE
        params.width = dp(64)
        params.height = dp(64)
        view.requestLayout()
        wm.updateViewLayout(view, params)
    }

    private fun showObjectiveTimerDialog() {
        val input = EditText(this).apply {
            hint = "Nhập số giây (ví dụ 120)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(if (timerRemainingMs > 0L) (timerRemainingMs / 1000L).toString() else "")
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("BỘ ĐẾM MỤC TIÊU")
            .setMessage("Nhập thời gian còn lại theo giây dựa trên đồng hồ trong trận. Bộ đếm chỉ nhắc bạn, không tự đọc thời gian hồi sinh mục tiêu.")
            .setView(input)
            .setNegativeButton("ĐẶT LẠI", null)
            .setNeutralButton(if (timerRunning) "TẠM DỪNG" else "ĐÓNG", null)
            .setPositiveButton("BẮT ĐẦU", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val seconds = input.text.toString().toLongOrNull()
                if (seconds == null || seconds !in 1..7200) {
                    input.error = "Nhập từ 1 đến 7200 giây"
                    return@setOnClickListener
                }
                startObjectiveTimer(seconds * 1000L)
                dialog.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                objectiveTimer?.cancel()
                objectiveTimer = null
                timerRemainingMs = 0L
                timerRunning = false
                adviceCard?.text = "BỘ ĐẾM MỤC TIÊU\\n\\nĐã đặt lại. Nhập thời gian mới khi cần."
                adviceCard?.visibility = View.VISIBLE
                dialog.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                if (timerRunning) {
                    objectiveTimer?.cancel()
                    objectiveTimer = null
                    timerRunning = false
                    adviceCard?.text = "BỘ ĐẾM MỤC TIÊU\\n\\nĐã tạm dừng tại ${formatTime(timerRemainingMs)}."
                    adviceCard?.visibility = View.VISIBLE
                }
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    }

    private fun startObjectiveTimer(durationMs: Long) {
        objectiveTimer?.cancel()
        timerRemainingMs = durationMs
        timerRunning = true
        adviceCard?.visibility = View.VISIBLE
        adviceCard?.text = "BỘ ĐẾM MỤC TIÊU\\n\\nCòn lại: ${formatTime(timerRemainingMs)}"
        objectiveTimer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                timerRemainingMs = millisUntilFinished
                adviceCard?.text = "BỘ ĐẾM MỤC TIÊU\\n\\nCòn lại: ${formatTime(timerRemainingMs)}\\n\\nChuẩn bị kiểm tra tầm nhìn và trạng thái đồng đội."
            }
            override fun onFinish() {
                timerRemainingMs = 0L
                timerRunning = false
                objectiveTimer = null
                adviceCard?.text = "⏰ ĐẾN MỐC BẠN ĐÃ ĐẶT\\n\\nKiểm tra mục tiêu trong game, trạng thái đồng đội và vị trí đối thủ trước khi quyết định."
            }
        }.start()
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        return "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
    }

    private fun showEnemyNoteDialog() {
        val saved = getSharedPreferences("aov_enemy_notes", MODE_PRIVATE)
        val input = EditText(this).apply {
            hint = "Ví dụ: Nakroth - rừng - gần Rồng"
            setText(saved.getString("last_note", ""))
            setSingleLine(false)
            minLines = 2
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("GHI NHỚ ĐỐI THỦ")
            .setMessage("Nhập tướng, đường/khu vực và vị trí cuối cùng nhìn thấy. Đây là ghi chú thủ công, không phải định vị trực tiếp.")
            .setView(input)
            .setNegativeButton("HỦY", null)
            .setNeutralButton("XEM LỊCH SỬ", null)
            .setPositiveButton("LƯU") { _, _ ->
                val note = input.text.toString().trim()
                if (note.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val count = saved.getInt("history_count", 0).coerceIn(0, 10)
                    val editor = saved.edit()
                    for (index in minOf(count, 9) downTo 1) {
                        val previous = saved.getString("history_${index - 1}", null)
                        val previousTime = saved.getLong("history_time_${index - 1}", 0L)
                        if (previous != null) {
                            editor.putString("history_$index", previous)
                            editor.putLong("history_time_$index", previousTime)
                        }
                    }
                    editor.putString("last_note", note)
                        .putLong("saved_at", now)
                        .putString("history_0", note)
                        .putLong("history_time_0", now)
                        .putInt("history_count", minOf(count + 1, 10))
                        .apply()
                    showEnemyHistory(saved)
                } else {
                    adviceCard?.text = "SỔ ĐỐI THỦ\n\nChưa có ghi chú. Nhấn GHI NHỚ ĐỊCH để nhập thông tin."
                }
                adviceCard?.visibility = View.VISIBLE
            }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                showEnemyHistory(saved)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
    }

    private fun showEnemyHistory(saved: android.content.SharedPreferences) {
        val count = saved.getInt("history_count", 0).coerceIn(0, 10)
        val now = System.currentTimeMillis()
        val entries = (0 until count).mapNotNull { index ->
            val note = saved.getString("history_$index", null) ?: return@mapNotNull null
            val time = saved.getLong("history_time_$index", 0L)
            val ageMinutes = ((now - time).coerceAtLeast(0L) / 60000L)
            val age = when {
                ageMinutes < 1L -> "vừa cập nhật"
                ageMinutes < 60L -> "$ageMinutes phút trước"
                ageMinutes < 1440L -> "${ageMinutes / 60L} giờ trước"
                else -> "${ageMinutes / 1440L} ngày trước"
            }
            val reliability = when {
                ageMinutes < 1L -> "MỚI • vẫn cần xác nhận trên minimap"
                ageMinutes < 3L -> "ĐANG CŨ DẦN • kiểm tra lại"
                else -> "ĐÃ CŨ • không xem là vị trí hiện tại"
            }
            "${index + 1}. [$age] $note\n   $reliability"
        }
        adviceCard?.text = if (entries.isEmpty()) {
            "SỔ ĐỐI THỦ\n\nChưa có ghi chú."
        } else {
            "SỔ ĐỐI THỦ • 10 LẦN GẦN NHẤT\n\n" + entries.joinToString("\n\n") +
                "\n\nĐỘ TIN CẬY GIẢM THEO THỜI GIAN: ghi chú dưới 1 phút vẫn cần xác nhận; từ 3 phút trở lên chỉ dùng làm lịch sử tham khảo. Đối thủ có thể đã di chuyển."
        }
        adviceCard?.visibility = View.VISIBLE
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
                    startX = params.x; startY = params.y
                    downX = e.rawX; downY = e.rawY; moved = false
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
        colors = intArrayOf(Color.rgb(40, 225, 255), Color.rgb(20, 112, 225), Color.rgb(5, 20, 58))
        gradientType = GradientDrawable.RADIAL_GRADIENT
        gradientRadius = dp(78).toFloat()
        setStroke(dp(2), Color.rgb(180, 246, 255))
    }
    private fun actionBackground() = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(19).toFloat()
        colors = intArrayOf(Color.rgb(24, 58, 91), Color.rgb(8, 20, 39))
        gradientType = GradientDrawable.LINEAR_GRADIENT
        orientation = GradientDrawable.Orientation.TL_BR
        setStroke(dp(1), Color.argb(210, 77, 202, 255))
    }
    private fun panelBackground() = GradientDrawable().apply {
        setColor(Color.argb(250, 5, 13, 29))
        cornerRadius = dp(30).toFloat()
        setStroke(dp(1), Color.argb(230, 74, 205, 255))
    }
    private fun selectedActionBackground() = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(19).toFloat()
        colors = intArrayOf(Color.rgb(18, 112, 150), Color.rgb(8, 48, 82))
        gradientType = GradientDrawable.LINEAR_GRADIENT
        orientation = GradientDrawable.Orientation.TL_BR
        setStroke(dp(2), Color.rgb(110, 238, 255))
    }
    private fun adviceBackground() = GradientDrawable().apply {
        setColor(Color.argb(252, 10, 25, 46))
        cornerRadius = dp(20).toFloat()
        setStroke(dp(1), Color.argb(210, 76, 180, 235))
    }
    override fun onDestroy() {
        try { unregisterReceiver(featureRefreshReceiver) } catch (_: Exception) { }
        actionViews.clear()
        enabledActions.clear()
        root?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        objectiveTimer?.cancel()
        objectiveTimer = null
        timerRunning = false
        root = null
        adviceCard = null
        super.onDestroy()
    }
}