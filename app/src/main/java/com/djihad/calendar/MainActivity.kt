package com.djihad.calendar

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.Context
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("marked_days", Context.MODE_PRIVATE) }
    private val selected = mutableSetOf<String>()
    private val monthNames = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val weekDays = listOf("الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
    private val red = Color.rgb(220, 45, 55)
    private val dark = Color.rgb(35, 43, 55)
    private val light = Color.rgb(245, 247, 250)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected.addAll(prefs.getStringSet("days", emptySet()) ?: emptySet())
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(light)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 22, 16, 18)
            setBackgroundColor(dark)
        }
        header.addView(TextView(this).apply {
            text = "تقويم 2026 و2027"
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        header.addView(TextView(this).apply {
            text = "اضغط على اليوم لتلوينه بالأحمر. اضغط مرة أخرى لإلغاء التحديد."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 0)
        })
        root.addView(header)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(12, 10, 12, 4)
        }
        controls.addView(makeActionButton("مسح جميع التحديدات") {
            selected.clear()
            prefs.edit().putStringSet("days", HashSet(selected)).apply()
            buildScreen()
        })
        root.addView(controls)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 3, 8, 10)
        }

        for (year in 2026..2027) {
            content.addView(TextView(this).apply {
                text = year.toString()
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(dark)
                gravity = Gravity.CENTER
                setPadding(0, 7, 0, 5)
            })
            for (month in 1..12) content.addView(makeMonth(year, month))
        }

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun makeMonth(year: Int, month: Int): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(7, 6, 7, 7)
            setBackgroundColor(Color.WHITE)
        }
        val title = TextView(this).apply {
            text = "${monthNames[month - 1]} $year"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(dark)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 5)
        }
        card.addView(title)

        val grid = GridLayout(this).apply {
            columnCount = 7
            rowCount = 7
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        weekDays.forEach { day ->
            grid.addView(TextView(this).apply {
                text = day.take(2)
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.DKGRAY)
                gravity = Gravity.CENTER
                setBackgroundColor(Color.rgb(235, 238, 242))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(25)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(1), dp(1), dp(1), dp(1))
                }
            })
        }

        val ym = YearMonth.of(year, month)
        val offset = ym.atDay(1).dayOfWeek.value - 1 // Monday first
        repeat(offset) {
            grid.addView(TextView(this).apply {
                text = ""
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(29)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
            })
        }

        for (day in 1..ym.lengthOfMonth()) {
            val dateKey = "%04d-%02d-%02d".format(year, month, day)
            val cell = TextView(this).apply {
                text = day.toString()
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(if (selected.contains(dateKey)) Color.WHITE else dark)
                setBackgroundColor(if (selected.contains(dateKey)) red else Color.rgb(248, 249, 251))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(29)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(1), dp(1), dp(1), dp(1))
                }
                setOnClickListener {
                    if (!selected.add(dateKey)) selected.remove(dateKey)
                    prefs.edit().putStringSet("days", HashSet(selected)).apply()
                    setBackgroundColor(if (selected.contains(dateKey)) red else Color.rgb(248, 249, 251))
                    setTextColor(if (selected.contains(dateKey)) Color.WHITE else dark)
                }
            }
            grid.addView(cell)
        }
        card.addView(grid)
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(5))
            addView(card)
        }
        return wrapper
    }

    private fun makeActionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 13f
            setOnClickListener { action() }
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
