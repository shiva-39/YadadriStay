package com.yadadristay.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import com.yadadristay.ui.theme.Brand

/**
 * Simple temple mark drawn in code so it scales cleanly at any size.
 * Used on the splash screen and the auth headers.
 */
@Composable
fun TempleMark(
    modifier: Modifier = Modifier,
    color: Color = Brand.Primary,
    doorColor: Color = Brand.Surface,
    accentColor: Color = Brand.Accent
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Flag on top
        drawLine(
            color = color,
            start = Offset(w * 0.56f, h * 0.03f),
            end = Offset(w * 0.56f, h * 0.24f),
            strokeWidth = w * 0.028f,
            cap = StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(w * 0.58f, h * 0.05f)
            lineTo(w * 0.80f, h * 0.11f)
            lineTo(w * 0.58f, h * 0.17f)
            close()
        }
        drawPath(flag, color = accentColor)

        // Kalasha (top pot)
        drawCircle(color = color, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.17f))

        // Curved tower (shikhara)
        val tower = Path().apply {
            moveTo(w * 0.30f, h * 0.63f)
            cubicTo(w * 0.33f, h * 0.40f, w * 0.42f, h * 0.24f, w * 0.50f, h * 0.22f)
            cubicTo(w * 0.58f, h * 0.24f, w * 0.67f, h * 0.40f, w * 0.70f, h * 0.63f)
            close()
        }
        drawPath(tower, color = color)

        // Tower tiers
        drawLine(
            color = doorColor.copy(alpha = 0.85f),
            start = Offset(w * 0.37f, h * 0.44f),
            end = Offset(w * 0.63f, h * 0.44f),
            strokeWidth = w * 0.022f
        )
        drawLine(
            color = doorColor.copy(alpha = 0.85f),
            start = Offset(w * 0.33f, h * 0.53f),
            end = Offset(w * 0.67f, h * 0.53f),
            strokeWidth = w * 0.022f
        )

        // Main body
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.26f, h * 0.60f),
            size = Size(w * 0.48f, h * 0.25f),
            cornerRadius = CornerRadius(w * 0.04f)
        )

        // Steps
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.16f, h * 0.85f),
            size = Size(w * 0.68f, h * 0.07f),
            cornerRadius = CornerRadius(w * 0.025f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.07f, h * 0.92f),
            size = Size(w * 0.86f, h * 0.07f),
            cornerRadius = CornerRadius(w * 0.025f)
        )

        // Door arch
        drawRoundRect(
            color = doorColor,
            topLeft = Offset(w * 0.44f, h * 0.68f),
            size = Size(w * 0.12f, h * 0.17f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        drawRect(
            color = doorColor,
            topLeft = Offset(w * 0.44f, h * 0.77f),
            size = Size(w * 0.12f, h * 0.08f)
        )
    }
}
