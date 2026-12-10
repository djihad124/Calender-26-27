package com.djihad.calendar

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private class MonthTheme(val c1: Int, val c2: Int, val accent: Int)

private class SnapScrollView(context: Context) : ScrollView(context) {
    var itemH = 0
    var count = 0
    var onSized: ((Int) -> Unit)? = null
    private var startIndex = 0
    private var flingDir = 0

    init {
        isVerticalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        onSized?.invoke(h)
    }

    // نمنع الحركة الحرة بعد الرفع، ونكتفي بتسجيل الاتجاه
    override fun fling(velocityY: Int) {
        flingDir = if (velocityY > 0) 1 else -1
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            startIndex = if (itemH > 0) Math.round(scrollY / itemH.toFloat()) else 0
            flingDir = 0
        }
        val result = super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            snap()
        }
        return result
    }

    private fun snap() {
        if (itemH <= 0) return
        val delta = scrollY - startIndex * itemH
        var target = startIndex
        if (flingDir != 0) {
            target += flingDir
        } else if (delta > itemH * 0.2f) {
            target += 1
        } else if (delta < -itemH * 0.2f) {
            target -= 1
        }
        val maxIndex = maxOf(0, count - 3)
        target = target.coerceIn(0, maxIndex)
        smoothScrollTo(0, target * itemH)
    }
}

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("marked_days", Context.MODE_PRIVATE) }
    private val selected = mutableSetOf<String>()

    private val monthNames = listOf(
        "جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان",
        "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val weekDays = listOf("إث", "ثل", "أر", "خم", "جم", "سب", "أح")

    private val themes = listOf(
        MonthTheme(Color.rgb(219, 234, 254), Color.rgb(191, 219, 254), Color.rgb(37, 99, 235)),   // جانفي
        MonthTheme(Color.rgb(237, 222, 255), Color.rgb(221, 196, 255), Color.rgb(126, 34, 206)),  // فيفري
        MonthTheme(Color.rgb(209, 250, 229), Color.rgb(167, 243, 208), Color.rgb(5, 150, 105)),   // مارس
        MonthTheme(Color.rgb(254, 243, 199), Color.rgb(253, 230, 138), Color.rgb(180, 83, 9)),    // أفريل
        MonthTheme(Color.rgb(252, 225, 238), Color.rgb(251, 194, 223), Color.rgb(190, 24, 93)),   // ماي
        MonthTheme(Color.rgb(207, 250, 254), Color.rgb(165, 243, 252), Color.rgb(14, 116, 144)),  // جوان
        MonthTheme(Color.rgb(255, 226, 196), Color.rgb(253, 186, 116), Color.rgb(194, 65, 12)),   // جويلية
        MonthTheme(Color.rgb(236, 252, 203), Color.rgb(217, 249, 157), Color.rgb(77, 124, 15)),   // أوت
        MonthTheme(Color.rgb(240, 228, 214), Color.rgb(222, 198, 170), Color.rgb(120, 72, 30)),   // سبتمبر
        MonthTheme(Color.rgb(255, 218, 208), Color.rgb(254, 178, 160), Color.rgb(185, 28, 28)),   // أكتوبر
        MonthTheme(Color.rgb(224, 231, 255), Color.rgb(199, 210, 254), Color.rgb(67, 56, 202)),   // نوفمبر
        MonthTheme(Color.rgb(226, 232, 240), Color.rgb(203, 213, 225), Color.rgb(51, 65, 85))     // ديسمبر
    )

    private val red = Color.rgb(220, 45, 55)
    private val dark = Color.rgb(30, 41, 59)
    private val light = Color.rgb(241, 245, 249)
    private val cellBg = Color.argb(140, 255, 255, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected.addAll(prefs.getStringSet("days", emptySet()) ?: emptySet())
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        root.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }

        val today = LocalDate.now()
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(30, 41, 59), Color.rgb(51, 65, 85))
            )
        }
        header.addView(TextView(this).apply {
            text = "تقويم 2026 و2027"
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        header.addView(TextView(this).apply {
            text = "اليوم: ${today.dayOfMonth} ${monthNames[today.monthValue - 1]} ${today.year}"
            textSize = 13f
            setTextColor(Color.rgb(203, 213, 225))
            gravity = Gravity.CENTER
            setPadding(0, dp(3), 0, 0)
        })
        root.addView(header)

        val months = ArrayList<YearMonth>()
        val start = YearMonth.now()
        var end = YearMonth.of(2027, 12)
        if (start.isAfter(end)) end = start.plusMonths(11)
        var ym = start
        while (!ym.isAfter(end)) {
            months.add(ym)
            ym = ym.plusMonths(1)
        }

        val scroll = SnapScrollView(this).apply { setBackgroundColor(light) }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        months.forEach { content.addView(makeMonth(it, today), LinearLayout.LayoutParams(-1, dp(200))) }
        scroll.addView(content, ViewGroup.LayoutParams(-1, -2))
        scroll.count = months.size
        scroll.onSized = { h ->
            val itemH = h / 3
            scroll.itemH = itemH
            for (i in 0 until content.childCount) {
                val v = content.getChildAt(i)
                v.layoutParams = (v.layoutParams as LinearLayout.LayoutParams).apply { height = itemH }
            }
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun makeMonth(ym: YearMonth, today: LocalDate): View {
        val theme = themes[ym.monthValue - 1]

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(theme.c1, theme.c2)
            ).apply { cornerRadius = dp(20).toFloat() }
        }

        card.addView(TextView(this).apply {
            text = "${monthNames[ym.monthValue - 1]} ${ym.year}"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(theme.accent)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(2))
        })

        val grid = GridLayout(this).apply {
            columnCount = 7
            rowCount = 7
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }

        weekDays.forEachIndexed { col, day ->
            grid.addView(TextView(this).apply {
                text = day
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(theme.accent)
                gravity = Gravity.CENTER
                layoutParams = cellParams(0, col)
            })
        }

        val offset = ym.atDay(1).dayOfWeek.value - 1 // الاثنين أولاً
        for (day in 1..ym.lengthOfMonth()) {
            val idx = offset + day - 1
            val row = 1 + idx / 7
            val col = idx % 7
            val dateKey = String.format(Locale.US, "%04d-%02d-%02d", ym.year, ym.monthValue, day)
            val isToday = ym.year == today.year && ym.monthValue == today.monthValue && day == today.dayOfMonth

            val cell = TextView(this).apply {
                text = day.toString()
                textSize = 13f
                gravity = Gravity.CENTER
                layoutParams = cellParams(row, col)
            }
            styleCell(cell, dateKey, isToday, theme.accent)
            cell.setOnClickListener {
                if (!selected.add(dateKey)) selected.remove(dateKey)
                prefs.edit().putStringSet("days", HashSet(selected)).apply()
                styleCell(cell, dateKey, isToday, theme.accent)
            }
            grid.addView(cell)
        }

        card.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))

        return FrameLayout(this).apply {
            setPadding(dp(10), dp(5), dp(10), dp(5))
            addView(card, FrameLayout.LayoutParams(-1, -1))
        }
    }

    private fun cellParams(row: Int, col: Int): GridLayout.LayoutParams =
        GridLayout.LayoutParams(
            GridLayout.spec(row, 1, GridLayout.FILL, 1f),
            GridLayout.spec(col, 1, GridLayout.FILL, 1f)
        ).apply {
            width = 0
            height = 0
            setMargins(dp(2), dp(2), dp(2), dp(2))
        }

    private fun styleCell(tv: TextView, key: String, isToday: Boolean, accent: Int) {
        val sel = selected.contains(key)
        tv.background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(if (sel) red else if (isToday) Color.WHITE else cellBg)
            if (isToday) setStroke(dp(2), accent)
        }
        tv.setTextColor(if (sel) Color.WHITE else dark)
        tv.typeface = if (sel || isToday) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
