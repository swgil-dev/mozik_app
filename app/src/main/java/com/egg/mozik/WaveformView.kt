package com.egg.mozik

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.min


class WaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val amplitudes = mutableListOf<Int>()

    private val paint = Paint().apply {
        color = Color.GREEN
        strokeWidth = 6f
    }

    fun addAmplitude(amp: Int) {
        amplitudes.add(amp)

        // 너무 많아지면 제거
        if (amplitudes.size > width / 6) {
            amplitudes.removeAt(0)
        }

        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerY = height / 2f

        amplitudes.forEachIndexed { index, amp ->
            val lineHeight = min(amp / 25f, height.toFloat())

            val x = index * 6f

            canvas.drawLine(
                x,
                centerY - lineHeight / 2,
                x,
                centerY + lineHeight / 2,
                paint
            )
        }
    }
}