package com.nova.aikeyboard.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** White line icons and AI glyphs used by the keyboard toolbar and keys. */
internal enum class KeyboardGlyph {
    AI_A, SPARKLE, SWIRL, TRANSLATE,
    SMILEY, CLIPBOARD, MORE, MIC,
    SEARCH, SHIFT, BACKSPACE, GLOBE, CHEVRON_DOWN, ENTER
}

@Composable
internal fun NovaGlyph(glyph: KeyboardGlyph, color: Color, modifier: Modifier = Modifier) {
    when (glyph) {
        KeyboardGlyph.TRANSLATE -> Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "文A",
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        KeyboardGlyph.AI_A -> Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "A",
                color = color,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Canvas(Modifier.align(Alignment.TopEnd).size(11.dp)) {
                drawFourPointStar(
                    center = Offset(size.width * 0.45f, size.height * 0.55f),
                    radius = size.minDimension * 0.50f,
                    color = color
                )
            }
        }
        else -> Canvas(modifier) { drawGlyph(glyph, color) }
    }
}

private fun DrawScope.drawGlyph(glyph: KeyboardGlyph, color: Color) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val stroke = s * 0.09f
    val roundStroke = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (glyph) {
        KeyboardGlyph.SMILEY -> {
            val r = s * 0.40f
            drawCircle(color, r, Offset(cx, cy), style = Stroke(width = stroke))
            drawCircle(color, r * 0.13f, Offset(cx - r * 0.36f, cy - r * 0.22f))
            drawCircle(color, r * 0.13f, Offset(cx + r * 0.36f, cy - r * 0.22f))
            drawArc(
                color = color,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.58f, cy - r * 0.45f),
                size = Size(r * 1.16f, r * 1.16f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        KeyboardGlyph.CLIPBOARD -> {
            val boxW = s * 0.56f
            val boxH = s * 0.64f
            val left = cx - boxW / 2f
            val top = cy - s * 0.20f
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(s * 0.10f),
                style = Stroke(width = stroke)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - s * 0.16f, cy - s * 0.35f),
                size = Size(s * 0.32f, s * 0.16f),
                cornerRadius = CornerRadius(s * 0.05f),
                style = Stroke(width = stroke * 0.9f)
            )
            for (index in 0..2) {
                val y = top + boxH * (0.35f + index * 0.22f)
                drawLine(
                    color = color,
                    start = Offset(cx - s * 0.15f, y),
                    end = Offset(cx + s * 0.15f, y),
                    strokeWidth = stroke * 0.85f,
                    cap = StrokeCap.Round
                )
            }
        }

        KeyboardGlyph.MORE -> {
            val r = s * 0.08f
            drawCircle(color, r, Offset(cx - s * 0.27f, cy))
            drawCircle(color, r, Offset(cx, cy))
            drawCircle(color, r, Offset(cx + s * 0.27f, cy))
        }

        KeyboardGlyph.MIC -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - s * 0.15f, cy - s * 0.42f),
                size = Size(s * 0.30f, s * 0.52f),
                cornerRadius = CornerRadius(s * 0.15f),
                style = Stroke(width = stroke)
            )
            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - s * 0.28f, cy - s * 0.20f),
                size = Size(s * 0.56f, s * 0.56f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawLine(
                color = color,
                start = Offset(cx, cy + s * 0.36f),
                end = Offset(cx, cy + s * 0.46f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(cx - s * 0.16f, cy + s * 0.46f),
                end = Offset(cx + s * 0.16f, cy + s * 0.46f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        KeyboardGlyph.SPARKLE -> {
            drawFourPointStar(Offset(cx - s * 0.06f, cy + s * 0.04f), s * 0.34f, color)
            drawFourPointStar(Offset(cx + s * 0.27f, cy - s * 0.26f), s * 0.17f, color)
            drawFourPointStar(Offset(cx - s * 0.32f, cy - s * 0.22f), s * 0.10f, color)
        }

        KeyboardGlyph.SWIRL -> {
            val outer = s * 0.56f
            drawArc(
                color = color,
                startAngle = -70f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = Offset(cx - outer / 2f, cy - outer / 2f),
                size = Size(outer, outer),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val inner = s * 0.30f
            drawArc(
                color = color,
                startAngle = 110f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(cx - inner / 2f + s * 0.02f, cy - inner / 2f + s * 0.02f),
                size = Size(inner, inner),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        KeyboardGlyph.SHIFT -> {
            val chevron = Path().apply {
                moveTo(cx, cy - s * 0.30f)
                lineTo(cx + s * 0.32f, cy + s * 0.04f)
                moveTo(cx, cy - s * 0.30f)
                lineTo(cx - s * 0.32f, cy + s * 0.04f)
            }
            drawPath(chevron, color, style = roundStroke)
            drawLine(
                color = color,
                start = Offset(cx - s * 0.20f, cy + s * 0.29f),
                end = Offset(cx + s * 0.20f, cy + s * 0.29f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        KeyboardGlyph.BACKSPACE -> {
            val outline = Path().apply {
                moveTo(cx + s * 0.42f, cy - s * 0.30f)
                lineTo(cx - s * 0.08f, cy - s * 0.30f)
                lineTo(cx - s * 0.42f, cy)
                lineTo(cx - s * 0.08f, cy + s * 0.30f)
                lineTo(cx + s * 0.42f, cy + s * 0.30f)
                close()
            }
            drawPath(outline, color, style = roundStroke)
            drawLine(
                color = color,
                start = Offset(cx + s * 0.04f, cy - s * 0.13f),
                end = Offset(cx + s * 0.28f, cy + s * 0.13f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(cx + s * 0.28f, cy - s * 0.13f),
                end = Offset(cx + s * 0.04f, cy + s * 0.13f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        KeyboardGlyph.SEARCH -> {
            drawCircle(
                color = color,
                radius = s * 0.27f,
                center = Offset(cx - s * 0.07f, cy - s * 0.07f),
                style = Stroke(width = stroke * 1.15f)
            )
            drawLine(
                color = color,
                start = Offset(cx + s * 0.14f, cy + s * 0.14f),
                end = Offset(cx + s * 0.38f, cy + s * 0.38f),
                strokeWidth = stroke * 1.2f,
                cap = StrokeCap.Round
            )
        }

        KeyboardGlyph.GLOBE -> {
            val r = s * 0.40f
            drawCircle(color, r, Offset(cx, cy), style = Stroke(width = stroke))
            drawOval(
                color = color,
                topLeft = Offset(cx - r * 0.48f, cy - r),
                size = Size(r * 0.96f, r * 2f),
                style = Stroke(width = stroke * 0.9f)
            )
            drawLine(
                color = color,
                start = Offset(cx - r, cy),
                end = Offset(cx + r, cy),
                strokeWidth = stroke * 0.9f,
                cap = StrokeCap.Round
            )
        }

        KeyboardGlyph.CHEVRON_DOWN -> {
            val chevron = Path().apply {
                moveTo(cx - s * 0.28f, cy - s * 0.10f)
                lineTo(cx, cy + s * 0.16f)
                lineTo(cx + s * 0.28f, cy - s * 0.10f)
            }
            drawPath(chevron, color, style = roundStroke)
        }

        KeyboardGlyph.ENTER -> {
            val path = Path().apply {
                moveTo(cx + s * 0.30f, cy - s * 0.30f)
                lineTo(cx + s * 0.30f, cy + s * 0.14f)
                lineTo(cx - s * 0.28f, cy + s * 0.14f)
                moveTo(cx - s * 0.08f, cy - s * 0.08f)
                lineTo(cx - s * 0.30f, cy + s * 0.14f)
                lineTo(cx - s * 0.08f, cy + s * 0.36f)
            }
            drawPath(path, color, style = roundStroke)
        }

        else -> Unit
    }
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.26f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color)
}
