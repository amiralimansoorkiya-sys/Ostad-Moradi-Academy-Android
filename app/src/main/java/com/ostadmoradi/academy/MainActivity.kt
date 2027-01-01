package com.ostadmoradi.academy

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val navy = Color.rgb(16, 42, 86)
    private val gold = Color.rgb(215, 185, 90)
    private val ink = Color.rgb(31, 42, 58)
    private val bg = Color.rgb(245, 247, 251)
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private var tab = "خانه"
    private val prefs by lazy { getSharedPreferences("academy_content", MODE_PRIVATE) }
    private val terms = mutableListOf<String>()
    private val words = mutableListOf<String>()
    private val lessons = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadContent()
        showApp()
    }

    private fun loadContent() {
        terms.addAll(prefs.getStringSet("terms", setOf("ترم مقدماتی", "ترم پایه", "ترم متوسط")) ?: emptySet())
        words.addAll(prefs.getStringSet("words", setOf("Hello — سلام", "Thank you — متشکرم", "Welcome — خوش آمدید")) ?: emptySet())
        lessons.addAll(prefs.getStringSet("lessons", setOf("الفبا و تلفظ", "معرفی خود", "افعال to be")) ?: emptySet())
    }

    private fun saveContent() {
        prefs.edit().putStringSet("terms", terms.toSet()).putStringSet("words", words.toSet())
            .putStringSet("lessons", lessons.toSet()).apply()
    }

    private fun showApp() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val scroll = ScrollView(this)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 18, 20, 24) }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply { setBackgroundColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(4, 8, 4, 8) }
        listOf("خانه", "ترم‌ها", "لغات", "مدیریت").forEach { name ->
            val b = Button(this).apply { text = name; textSize = 12f; isAllCaps = false; setTextColor(if (tab == name) navy else Color.DKGRAY); setOnClickListener { tab = name; render() } }
            nav.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(nav)
        setContentView(root)
        render()
    }

    private fun render() {
        body.removeAllViews()
        when (tab) {
            "ترم‌ها" -> { heading("ترم‌های آموزشی", "ترم‌ها و مسیر یادگیری زبان انگلیسی"); addItems(terms, "ترم", "ترم جدید") }
            "لغات" -> { heading("بانک واژگان", "لغات انگلیسی همراه معنی فارسی"); addItems(words, "واژه", "افزودن لغت") }
            "مدیریت" -> admin()
            else -> home()
        }
    }

    private fun home() {
        val hero = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 26, 22, 26); background = rounded(navy, 24) }
        label(hero, "OSTAD MORADI ACADEMY", 12, gold, true)
        label(hero, "یادگیری انگلیسی، قدم‌به‌قدم", 23, Color.WHITE, true)
        label(hero, "مسیر یادگیری خود را از همین‌جا شروع کنید.", 14, Color.WHITE, false)
        body.addView(hero, lp())
        heading("دسترسی سریع", "همه ابزارهای یادگیری در یک جا")
        listOf("ترم‌ها و دوره‌ها" to "مشاهده درس‌ها و مسیر آموزشی", "بانک لغات" to "مرور واژگان انگلیسی", "تعیین سطح" to "آمادگی برای سنجش دانش زبان", "مدیریت محتوا" to "ساخت ترم، درس و محتوای آموزشی").forEachIndexed { i, pair ->
            val card = card()
            label(card, pair.first, 17, ink, true); label(card, pair.second, 13, Color.DKGRAY, false)
            card.setOnClickListener { tab = when(i){0->"ترم‌ها";1->"لغات";else->"مدیریت"}; render() }
            body.addView(card, lp(10))
        }
        label(body, "نسخه اولیه: اطلاعاتی که در این برنامه می‌سازید فعلاً روی همین گوشی ذخیره می‌شود.", 12, Color.GRAY, false)
    }

    private fun admin() {
        heading("پنل مدیریت محتوا", "ابزار ساخت و ویرایش محتوای آموزشی")
        label(body, "در این نسخه، مدیریت محلی محتوا فعال است. برای انتشار همگام‌شده بین همه دانش‌آموزان، اتصال امن به سرور لازم است.", 13, Color.DKGRAY, false)
        listOf("مدیریت ترم‌ها" to "ترم", "مدیریت لغات" to "واژه", "مدیریت درس‌ها" to "درس").forEach { pair ->
            val c = card()
            label(c, pair.first, 17, ink, true)
            val btn = Button(this).apply { text = "افزودن / مدیریت"; isAllCaps = false; setOnClickListener {
                when(pair.second) { "ترم" -> { tab="ترم‌ها"; render() }; "واژه" -> { tab="لغات"; render() }; else -> addDialog(lessons, "درس جدید") }
            } }
            c.addView(btn); body.addView(c, lp(10))
        }
        val test = card()
        label(test, "تعیین سطح", 17, ink, true)
        label(test, "در این نسخه بخش تعیین سطح نمایشی است؛ سازنده آزمون و نمره‌دهی آنلاین هنوز متصل نشده است.", 13, Color.DKGRAY, false)
        body.addView(test, lp(10))
    }

    private fun addItems(items: MutableList<String>, kind: String, buttonText: String) {
        val add = Button(this).apply { text = buttonText; isAllCaps = false; setOnClickListener { addDialog(items, "$kind جدید") } }
        body.addView(add, lp(8))
        items.forEach { value ->
            val c = card()
            label(c, value, 16, ink, true)
            val row = LinearLayout(this).apply { gravity = Gravity.END }
            val edit = Button(this).apply { text = "ویرایش"; isAllCaps = false; setOnClickListener { addDialog(items, "ویرایش $kind", value) } }
            val del = Button(this).apply { text = "حذف"; isAllCaps = false; setOnClickListener { items.remove(value); saveContent(); render() } }
            row.addView(edit); row.addView(del); c.addView(row); body.addView(c, lp(8))
        }
    }

    private fun addDialog(items: MutableList<String>, title: String, old: String = "") {
        val input = EditText(this).apply { setText(old); hint = "عنوان یا محتوای موردنظر را وارد کنید"; textDirection = View.TEXT_DIRECTION_FIRST_STRONG_RTL }
        AlertDialog.Builder(this).setTitle(title).setView(input)
            .setPositiveButton("ذخیره") { _, _ ->
                val v = input.text.toString().trim()
                if (v.isNotEmpty()) { if (old.isNotEmpty()) items.remove(old); items.add(v); saveContent(); render() }
            }.setNegativeButton("انصراف", null).show()
    }

    private fun heading(title: String, sub: String) {
        label(body, title, 24, navy, true); label(body, sub, 13, Color.GRAY, false)
    }
    private fun card() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 14, 16, 14); background = rounded(Color.WHITE, 18) }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = radius * resources.displayMetrics.density }
    private fun lp(top: Int = 14) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (top * resources.displayMetrics.density).toInt() }
    private fun label(parent: LinearLayout, text: String, size: Int, color: Int, bold: Boolean) {
        parent.addView(TextView(this).apply { this.text = text; textSize = size.toFloat(); setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD); gravity = Gravity.RIGHT; setPadding(0, 4, 0, 5) })
    }
}
