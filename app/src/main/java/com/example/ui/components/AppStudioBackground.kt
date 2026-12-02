package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Vibrant Aurora Prism studio canvas for Light and Dark modes.
 * Combines luminous multi-hue radial glows (Sapphire, Violet, Cyan, Rose, Amber)
 * with subtle architectural geometry so colorful cards pop cleanly.
 */
@Composable
fun AppStudioBackground(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val baseTop = if (isDark) Color(0xFF060919) else Color(0xFFEAF2FF)
    val baseMid = if (isDark) Color(0xFF100E28) else Color(0xFFF6F1FF)
    val baseBottom = if (isDark) Color(0xFF071722) else Color(0xFFEAFBF7)

    val topRightGlow = if (isDark) Color(0xFF3B82F6).copy(alpha = 0.34f) else Color(0xFF3B82F6).copy(alpha = 0.22f)
    val midLeftGlow = if (isDark) Color(0xFFA855F7).copy(alpha = 0.24f) else Color(0xFFA855F7).copy(alpha = 0.16f)
    val bottomLeftGlow = if (isDark) Color(0xFF06B6D4).copy(alpha = 0.24f) else Color(0xFF06B6D4).copy(alpha = 0.18f)
    val bottomRightGlow = if (isDark) Color(0xFFEC4899).copy(alpha = 0.16f) else Color(0xFFFB7185).copy(alpha = 0.14f)

    val dotColor = if (isDark) Color(0xFFA5B4FC).copy(alpha = 0.08f) else Color(0xFF4F46E5).copy(alpha = 0.055f)
    val accentArcOuter = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.10f) else Color(0xFF6366F1).copy(alpha = 0.08f)
    val accentArcInner = if (isDark) Color(0xFFC084FC).copy(alpha = 0.08f) else Color(0xFFEC4899).copy(alpha = 0.06f)
    val ribbonColor = if (isDark) Color(0xFF312E81).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // 1. Multi-stop diagonal aurora base wash
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(baseTop, baseMid, baseBottom),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )

                // 2. Soft diagonal light ribbon across the upper canvas
                val ribbonPath = Path().apply {
                    moveTo(0f, size.height * 0.15f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height * 0.25f)
                    lineTo(0f, size.height * 0.42f)
                    close()
                }
                drawPath(path = ribbonPath, color = ribbonColor)

                // 3. Top-right electric sapphire aurora
                val topGlowRadius = size.maxDimension * 0.68f
                val topCenter = Offset(size.width * 0.90f, size.height * 0.06f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(topRightGlow, Color.Transparent),
                        center = topCenter,
                        radius = topGlowRadius
                    ),
                    radius = topGlowRadius,
                    center = topCenter
                )

                // 4. Mid-left vibrant violet aurora
                val midGlowRadius = size.maxDimension * 0.56f
                val midCenter = Offset(size.width * 0.04f, size.height * 0.40f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(midLeftGlow, Color.Transparent),
                        center = midCenter,
                        radius = midGlowRadius
                    ),
                    radius = midGlowRadius,
                    center = midCenter
                )

                // 5. Bottom-left aqua cyan aurora
                val bottomLeftRadius = size.maxDimension * 0.58f
                val bottomLeftCenter = Offset(size.width * 0.12f, size.height * 0.92f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(bottomLeftGlow, Color.Transparent),
                        center = bottomLeftCenter,
                        radius = bottomLeftRadius
                    ),
                    radius = bottomLeftRadius,
                    center = bottomLeftCenter
                )

                // 6. Bottom-right warm rose-magenta glow
                val bottomRightRadius = size.maxDimension * 0.48f
                val bottomRightCenter = Offset(size.width * 0.94f, size.height * 0.80f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(bottomRightGlow, Color.Transparent),
                        center = bottomRightCenter,
                        radius = bottomRightRadius
                    ),
                    radius = bottomRightRadius,
                    center = bottomRightCenter
                )

                // 7. Architectural concentric precision rings
                val topRingCenter = Offset(size.width * 0.96f, size.height * 0.05f)
                drawCircle(
                    color = accentArcOuter,
                    radius = size.minDimension * 0.48f,
                    center = topRingCenter,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawCircle(
                    color = accentArcInner,
                    radius = size.minDimension * 0.68f,
                    center = topRingCenter,
                    style = Stroke(width = 1.1.dp.toPx())
                )

                drawCircle(
                    color = accentArcInner,
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.02f, size.height * 0.96f),
                    style = Stroke(width = 1.1.dp.toPx())
                )

                // 8. Crisp architectural dot matrix
                val step = 28.dp.toPx()
                val dotRadius = 1.2.dp.toPx()
                var y = step * 0.5f
                while (y < size.height) {
                    var x = step * 0.5f
                    while (x < size.width) {
                        drawCircle(
                            color = dotColor,
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    y += step
                }
            }
    )
}
