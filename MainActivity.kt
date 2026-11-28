package ru.diona.watchstudio

import android.app.Activity
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import java.io.OutputStream
import java.util.Calendar
import kotlin.math.min

class MainActivity : Activity() {
    private lateinit var face: WatchFaceView
    private lateinit var status: TextView
    private val palette = intArrayOf(Color.WHITE, Color.BLACK, Color.rgb(218, 174, 104), Color.RED, Color.CYAN, Color.rgb(80, 190, 130))
    private var paletteIndex = 0


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 19, 23)
        window.navigationBarColor = Color.rgb(16, 19, 23)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            setBackgroundColor(Color.rgb(16, 19, 23))
        }
        val title = TextView(this).apply {
            text = "DIONA WATCH STUDIO"
            textSize = 19f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            letterSpacing = .08f; gravity = Gravity.CENTER
        }
        root.addView(title, LinearLayout.LayoutParams(-1, dp(42)))
        val subtitle = TextView(this).apply {
            text = "Редактор аналоговых циферблатов · версия 0.1"
            textSize = 12f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER
        }
        root.addView(subtitle, LinearLayout.LayoutParams(-1, dp(28)))

        face = WatchFaceView(this)
        val previewParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(dp(8), dp(8), dp(8), dp(12)) }
        root.addView(face, previewParams)

        root.addView(label("ФОН И ОФОРМЛЕНИЕ"))
        val firstRow = row(root)
        firstRow.addView(actionButton("Выбрать фон") {
            val intent = android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
            startActivityForResult(intent, 1001)
        }, weight())
        firstRow.addView(actionButton("Без фона") { face.backgroundBitmap = null; face.invalidate(); status.text = "Используется однотонный фон" }, weight())

        root.addView(label("ЦВЕТ СТРЕЛОК"))
        val colorScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val colorRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        palette.forEachIndexed { index, color ->
            val swatch = View(this).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color); setStroke(dp(2), if (index == paletteIndex) Color.WHITE else Color.DKGRAY) }
                setOnClickListener { paletteIndex = index; face.handColor = color; face.invalidate(); status.text = "Цвет стрелок изменён"; refreshSwatches(colorRow) }
            }
            colorRow.addView(swatch, LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(dp(8), dp(6), dp(8), dp(6)) })
        }
        colorScroll.addView(colorRow); root.addView(colorScroll, LinearLayout.LayoutParams(-1, dp(52)))

        val options = row(root)
        options.addView(actionButton("Цифры: вкл/выкл") { face.showNumbers = !face.showNumbers; face.invalidate() }, weight())
        options.addView(actionButton("Секундная: вкл/выкл") { face.showSeconds = !face.showSeconds; face.invalidate() }, weight())

        val saveRow = row(root)
        saveRow.addView(actionButton("СОХРАНИТЬ PNG") { savePreview() }, weight())
        status = TextView(this).apply { text = "Предпросмотр: 240 × 296 px"; textSize = 11f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0) }
        root.addView(status, LinearLayout.LayoutParams(-1, dp(28)))
        setContentView(root)
    }

    @Deprecated("Legacy result API used to keep the prototype dependency-free")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.openInputStream(uri)?.use { input ->
                    face.backgroundBitmap = BitmapFactory.decodeStream(input)
                    face.invalidate()
                    status.text = "Фон загружен"
                }
            } catch (_: Exception) { status.text = "Не удалось открыть изображение" }
        }
    }

    private fun refreshSwatches(container: LinearLayout) {
        for (i in 0 until container.childCount) {
            val v = container.getChildAt(i)
            val color = palette[i]
            v.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color); setStroke(dp(2), if (i == paletteIndex) Color.WHITE else Color.DKGRAY) }
        }
    }

    private fun savePreview() {
        val bitmap = face.renderExport(240, 296)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Diona_WatchFace_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Diona Watch Studio")
        }
        try {
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                val stream: OutputStream? = contentResolver.openOutputStream(uri)
                stream?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                status.text = "PNG сохранён в Pictures/Diona Watch Studio"
                Toast.makeText(this, "Изображение сохранено", Toast.LENGTH_SHORT).show()
            } else status.text = "Не удалось сохранить PNG"
        } catch (e: Exception) { status.text = "Ошибка сохранения: ${e.message}" }
    }

    private fun label(value: String) = TextView(this).apply { text = value; textSize = 10f; setTextColor(Color.rgb(190, 194, 201)); typeface = Typeface.DEFAULT_BOLD; setPadding(dp(2), dp(8), 0, dp(2)) }
    private fun row(parent: LinearLayout) = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; parent.addView(this, LinearLayout.LayoutParams(-1, dp(48))) }
    private fun weight() = LinearLayout.LayoutParams(0, dp(42), 1f).apply { setMargins(dp(4), dp(2), dp(4), dp(2)) }
    private fun actionButton(textValue: String, action: () -> Unit) = Button(this).apply { text = textValue; textSize = 11f; isAllCaps = false; setOnClickListener { action() } }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

private class WatchFaceView(context: android.content.Context) : View(context) {
    var backgroundBitmap: Bitmap? = null
    var handColor: Int = Color.WHITE
    var showNumbers = true
    var showSeconds = true
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawFace(canvas, width.toFloat(), height.toFloat(), true)
        postInvalidateDelayed(if (showSeconds) 1000L else 30000L)
    }

    fun renderExport(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        drawFace(Canvas(bmp), w.toFloat(), h.toFloat(), false)
        return bmp
    }

    private fun drawFace(c: Canvas, w: Float, h: Float, rounded: Boolean) {
        c.drawColor(Color.rgb(27, 31, 37))
        val bg = backgroundBitmap
        if (bg != null) {
            val src = RectF(0f, 0f, bg.width.toFloat(), bg.height.toFloat())
            val scale = maxOf(w / bg.width, h / bg.height)
            val sw = w / scale; val sh = h / scale
            src.set((bg.width - sw) / 2f, (bg.height - sh) / 2f, (bg.width + sw) / 2f, (bg.height + sh) / 2f)
            p.style = Paint.Style.FILL; c.drawBitmap(bg, null, RectF(0f, 0f, w, h), p)
        }
        val cx = w / 2f; val cy = h / 2f; val r = min(w, h) * .43f
        p.color = handColor; p.style = Paint.Style.STROKE; p.strokeWidth = maxOf(1.2f, r * .009f)
        c.drawCircle(cx, cy, r, p)
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90.0)
            val major = i % 5 == 0
            val inner = r * if (major) .88f else .94f
            p.strokeWidth = if (major) maxOf(2f, r * .018f) else maxOf(1f, r * .006f)
            c.drawLine(cx + kotlin.math.cos(a).toFloat() * inner, cy + kotlin.math.sin(a).toFloat() * inner,
                cx + kotlin.math.cos(a).toFloat() * r * .985f, cy + kotlin.math.sin(a).toFloat() * r * .985f, p)
        }
        if (showNumbers) {
            p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = r * .13f; p.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            for (i in 1..12) {
                val a = Math.toRadians(i * 30.0 - 90.0); val rr = r * .76f
                c.drawText(i.toString(), cx + kotlin.math.cos(a).toFloat() * rr, cy + kotlin.math.sin(a).toFloat() * rr + p.textSize * .34f, p)
            }
        }
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY) % 12
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)
        val hourAngle = (hour * 30.0) + (minute * 0.5)
        val minuteAngle = (minute * 6.0) + (second * 0.1)
        val secondAngle = second * 6.0
        drawHand(c, cx, cy, r * .48f, hourAngle, maxOf(3f, r * .035f), handColor)
        drawHand(c, cx, cy, r * .68f, minuteAngle, maxOf(2f, r * .022f), handColor)
        if (showSeconds) drawHand(c, cx, cy, r * .76f, secondAngle, maxOf(1f, r * .008f), Color.RED)
        p.style = Paint.Style.FILL; p.color = handColor; c.drawCircle(cx, cy, r * .045f, p)
    }

    private fun drawHand(c: Canvas, cx: Float, cy: Float, length: Float, angle: Double, thickness: Float, color: Int) {
        val a = Math.toRadians(angle - 90.0)
        p.color = color; p.style = Paint.Style.STROKE; p.strokeWidth = thickness; p.strokeCap = Paint.Cap.ROUND
        c.drawLine(cx, cy, cx + kotlin.math.cos(a).toFloat() * length, cy + kotlin.math.sin(a).toFloat() * length, p)
    }
}
