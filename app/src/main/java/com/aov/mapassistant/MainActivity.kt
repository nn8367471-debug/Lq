package com.aov.mapassistant

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 48, 28, 28)
            setBackgroundColor(Color.rgb(8, 13, 27))
        }

        val title = TextView(this).apply {
            text = "AOV MAP ASSISTANT"
            textSize = 25f
            setTextColor(Color.rgb(80, 170, 255))
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "Android starter: 0.1.0\nStatus: In development"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 32)
        }

        val note = TextView(this).apply {
            text = "This is an informational companion prototype. Live minimap recognition, hero detection, screen capture, and floating overlay are not implemented yet. The app does not send game inputs or control gameplay."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        root.addView(title)
        root.addView(status)
        root.addView(note)
        setContentView(root)
    }
}
