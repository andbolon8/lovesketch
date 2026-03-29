package com.lovesketch.drawing

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/**
 * Кастомная View для рисования.
 * Собирает штрихи и может экспортировать в Bitmap.
 */
class DrawingCanvas @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // ── Настройки кисти ──
    var brushColor: Int = Color.parseColor("#FF6B8A")
    var brushWidth: Float = 8f
    var isEraser: Boolean = false

    // ── Штрихи ──
    private val strokes = mutableListOf<Stroke>()
    private var currentPoints = mutableListOf<DrawPoint>()

    // ── Колбэк: штрих завершён ──
    var onStrokeCompleted: ((Stroke) -> Unit)? = null

    // ── Paint ──
    private val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val bgColor = Color.parseColor("#000000")

    /**
     * Добавить штрих от партнёра (из Firebase).
     * Вызывается из DrawingActivity при получении входящего штриха.
     */
    fun addExternalStroke(stroke: Stroke) {
        strokes.add(stroke)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(bgColor)

        // Рисуем все завершённые штрихи
        for (stroke in strokes) {
            drawStroke(canvas, stroke)
        }

        // Рисуем текущий штрих (пока палец на экране)
        if (currentPoints.size >= 2) {
            val tempStroke = Stroke(
                points = currentPoints.toList(),
                color = if (isEraser) "#000000" else String.format("#%06X", 0xFFFFFF and brushColor),
                width = if (isEraser) brushWidth * 3 else brushWidth
            )
            drawStroke(canvas, tempStroke)
        }
    }

    private fun drawStroke(canvas: Canvas, stroke: Stroke) {
        if (stroke.points.size < 2) return

        val path = Path()
        val pts = stroke.points

        // Масштаб: штрихи хранятся в координатах 0..400
        val scaleX = width / 400f
        val scaleY = height / 400f

        path.moveTo(pts[0].x * scaleX, pts[0].y * scaleY)

        for (i in 1 until pts.size) {
            val prev = pts[i - 1]
            val curr = pts[i]
            path.quadTo(
                prev.x * scaleX, prev.y * scaleY,
                (prev.x + curr.x) / 2 * scaleX,
                (prev.y + curr.y) / 2 * scaleY
            )
        }

        paint.color = stroke.colorInt()
        paint.strokeWidth = stroke.width * scaleX
        canvas.drawPath(path, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Преобразуем в координаты 0..400
        val x = event.x / width * 400f
        val y = event.y / height * 400f
        val pressure = event.pressure

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                currentPoints = mutableListOf(DrawPoint(x, y, pressure))
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                currentPoints.add(DrawPoint(x, y, pressure))
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (currentPoints.size >= 2) {
                    val stroke = Stroke(
                        points = currentPoints.toList(),
                        color = if (isEraser) "#000000"
                                else String.format("#%06X", 0xFFFFFF and brushColor),
                        width = if (isEraser) brushWidth * 3 else brushWidth,
                        timestamp = System.currentTimeMillis()
                    )
                    strokes.add(stroke)
                    onStrokeCompleted?.invoke(stroke)
                }
                currentPoints.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * Экспорт в Bitmap 1080x1080 для отправки.
     */
    fun exportBitmap(): Bitmap {
        val size = 1080
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(bgColor)

        val scaleX = size / 400f
        val scaleY = size / 400f

        for (stroke in strokes) {
            if (stroke.points.size < 2) continue
            val path = Path()
            val pts = stroke.points

            path.moveTo(pts[0].x * scaleX, pts[0].y * scaleY)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                path.quadTo(
                    prev.x * scaleX, prev.y * scaleY,
                    (prev.x + curr.x) / 2 * scaleX,
                    (prev.y + curr.y) / 2 * scaleY
                )
            }

            paint.color = stroke.colorInt()
            paint.strokeWidth = stroke.width * scaleX
            canvas.drawPath(path, paint)
        }

        return bitmap
    }

    fun undo() {
        if (strokes.isNotEmpty()) {
            strokes.removeAt(strokes.size - 1)
            invalidate()
        }
    }

    fun clear() {
        strokes.clear()
        currentPoints.clear()
        invalidate()
    }

    fun isEmpty(): Boolean = strokes.isEmpty()

    fun getStrokes(): List<Stroke> = strokes.toList()
}
