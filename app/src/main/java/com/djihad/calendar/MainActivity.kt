package com.djihad.calendar

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.PaintDrawable
import android.graphics.drawable.ShapeDrawable
import android.os.Bundle
import android.util.TypedValue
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
    private var startIndex = 0
    private var flingDir = 0

    init {
        isVerticalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
    }

    // ارتفاع كل شهر = ثلث ارتفاع الشاشة بالضبط
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = MeasureSpec.getSize(heightMeasureSpec)
        if (h > 0) {
            val ih = h / 3
            if (ih != itemH) {
                itemH = ih
                val content = getChildAt(0) as? ViewGroup
                if (content != null) {
                    for (i in 0 until content.childCount) {
                        content.getChildAt(i).layoutParams.height = ih
                    }
                }
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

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

    // 0 = فارغ، 1 = أحمر، 2 = نصف أحمر ونصف أزرق، 3 = أزرق
    private val states = mutableMapOf<String, Int>()

    private val monthNames = listOf(
        "جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان",
        "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    // الأحد أول الأسبوع
    private val weekDays = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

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
    private val blue = Color.rgb(29, 78, 216)
    private val dark = Color.rgb(30, 41, 59)
    private val light = Color.rgb(241, 245, 249)
    private val cellBg = Color.argb(140, 255, 255, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadStates()
        buildScreen()
    }

    private fun loadStates() {
        // ترحيل التحديدات القديمة (كانت حمراء فقط)
        val old = prefs.getStringSet("days", null)
        if (old != null) {
            val e = prefs.edit()
            old.forEach { e.putInt(it, 1) }
            e.remove("days")
            e.apply()
        }
        for ((k, v) in prefs.all) {
            if (v is Int && v in 1..3) states[k] = v
        }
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

        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun makeMonth(ym: YearMonth, today: LocalDate): View {
        val theme = themes[ym.monthValue - 1]

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(6), dp(6), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(theme.c1, theme.c2)
            ).apply { cornerRadius = dp(20).toFloat() }
        }

        card.addView(TextView(this).apply {
            text = "${monthNames[ym.monthValue - 1]} ${ym.year}"
            textSize = 17f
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
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(theme.accent)
                gravity = Gravity.CENTER
                maxLines = 1
                setAutoSizeTextTypeUniformWithConfiguration(7, 12, 1, TypedValue.COMPLEX_UNIT_SP)
                layoutParams = cellParams(0, col)
            })
        }

        // الأحد = 0 ... السبت = 6
        val offset = ym.atDay(1).dayOfWeek.value % 7
        val length = ym.lengthOfMonth()
        for (day in 1..length) {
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
                val next = ((states[dateKey] ?: 0) + 1) % 4
                if (next == 0) {
                    states.remove(dateKey)
                    prefs.edit().remove(dateKey).apply()
                } else {
                    states[dateKey] = next
                    prefs.edit().putInt(dateKey, next).apply()
                }
                styleCell(cell, dateKey, isToday, theme.accent)
            }
            grid.addView(cell)
        }

        // صفوف فارغة لتبقى كل الأشهر بنفس حجم الخانات
        val lastRow = 1 + (offset + length - 1) / 7
        for (r in (lastRow + 1)..6) {
            grid.addView(View(this).apply {
                layoutParams = cellParams(r, 0)
                visibility = View.INVISIBLE
            })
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
        val state = states[key] ?: 0
        val radius = dp(8).toFloat()

        tv.background = when (state) {
            1 -> GradientDrawable().apply { cornerRadius = radius; setColor(red) }
            3 -> GradientDrawable().apply { cornerRadius = radius; setColor(blue) }
            2 -> PaintDrawable().apply {
                setCornerRadius(radius)
                shaderFactory = object : ShapeDrawable.ShaderFactory() {
                    override fun resize(width: Int, height: Int): Shader =
                        LinearGradient(
                            0f, 0f, width.toFloat(), height.toFloat(),
                            intArrayOf(red, red, blue, blue),
                            floatArrayOf(0f, 0.5f, 0.5f, 1f),
                            Shader.TileMode.CLAMP
                        )
                }
            }
            else -> GradientDrawable().apply {
                cornerRadius = radius
                setColor(if (isToday) Color.WHITE else cellBg)
            }
        }

        // إطار اليوم الحالي فوق أي حالة
        tv.foreground = if (isToday) {
            GradientDrawable().apply {
                cornerRadius = radius
                setColor(Color.TRANSPARENT)
                setStroke(dp(2), if (state == 0) accent else dark)
            }
        } else null

        tv.setTextColor(if (state == 0) dark else Color.WHITE)
        tv.typeface = if (state != 0 || isToday) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
