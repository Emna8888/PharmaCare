package com.pharmacare.app.theme

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

/** Palette commune aux écrans XML/programmatic de PharmaCare. */
object PharmaCareTheme {
    val green: Int = Color.rgb(23, 107, 69)
    val darkGreen: Int = Color.rgb(15, 91, 65)
    val background: Int = Color.rgb(244, 247, 245)
    val surface: Int = Color.WHITE
    val text: Int = Color.rgb(36, 51, 43)
    val muted: Int = Color.rgb(109, 123, 114)
    val border: Int = Color.rgb(224, 233, 227)
    val lowStock: Int = Color.rgb(198, 40, 40)
    val warning: Int = Color.rgb(239, 140, 34)

    fun rounded(
        context: Context,
        color: Int,
        radiusDp: Int = 16,
        strokeColor: Int? = null
    ): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = context.dp(radiusDp).toFloat()
        if (strokeColor != null) setStroke(context.dp(1), strokeColor)
    }

    fun Context.dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
