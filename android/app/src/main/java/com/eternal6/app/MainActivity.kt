package com.eternal6.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView

class MainActivity : Activity() {

    private val gold = Color.rgb(212, 175, 55)
    private val black = Color.rgb(9, 9, 9)
    private val panel = Color.rgb(28, 28, 28)
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(16, 16, 16, 16)
        }
    }

    private fun addButton(
        parent: LinearLayout,
        title: String,
        description: String,
        action: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(12, 10, 12, 10)
            setBackgroundColor(panel)
        }

        card.addView(makeText(title, 21f, gold))
        card.addView(makeText(description, 13f, Color.LTGRAY))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 8, 0, 8)

        parent.addView(card, params)
        card.setOnClickListener { action() }
    }

    private fun createRoot(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 20, 22, 20)
            setBackgroundColor(black)
        }
    }

    private fun showHome() {
        root = createRoot()

        root.addView(makeText("ETERNAL 6", 34f, gold))
        root.addView(
            makeText("FOREVER CONNECTED", 13f, Color.LTGRAY)
        )
        root.addView(
            makeText("YOUR PRIVATE FAMILY SPACE", 14f, gold)
        )

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        content.addView(
            makeText("WELCOME HOME", 20f, Color.WHITE)
        )

        addButton(content, "FAMILY", "Family Members") {
            showPage(
                "FAMILY",
                "Your family space is ready.\n\nFamily member features will be added in a future update."
            )
        }

        addButton(content, "MESSAGES", "Private Family Chat") {
            showPage(
                "MESSAGES",
                "Messaging interface coming soon.\n\nA secure backend will be needed for real messages."
            )
        }

        addButton(content, "GALLERY", "Photos and Memories") {
            showPage(
                "GALLERY",
                "Your shared gallery interface.\n\nPhoto storage and sharing will be added later."
            )
        }

        addButton(content, "SETTINGS", "App Preferences") {
            showPage(
                "SETTINGS",
                "ETERNAL 6\nVersion 1.1\n\nSettings and account options coming soon."
            )
        }

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun showPage(title: String, description: String) {
        root = createRoot()

        root.addView(makeText("ETERNAL 6", 30f, gold))
        root.addView(makeText(title, 23f, Color.WHITE))
        root.addView(
            makeText(description, 16f, Color.LTGRAY)
        )

        addButton(root, "BACK TO HOME", "Return to Dashboard") {
            showHome()
        }

        setContentView(root)
    }

    override fun onBackPressed() {
        showHome()
    }
}
