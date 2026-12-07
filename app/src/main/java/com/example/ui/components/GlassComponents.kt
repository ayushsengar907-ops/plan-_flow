package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalUseDarkTheme
import kotlin.math.max

enum class GlassTier {
    CARD,
    NESTED,
    CHROME,
    ACCENT
}

/**
 * Full-bleed atmospheric glassmorphism backdrop driven by the active ColorScheme.
 * Vibrant radial light orbs and crisp glass rings sit behind translucent frosted
 * surfaces so depth and color refraction are clearly visible on mobile displays.
 * Uses drawWithCache so brushes are allocated only when size or theme changes.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalUseDarkTheme.current
    val scheme = MaterialTheme.colorScheme

    val baseTop = remember(isDark, scheme) {
        if (isDark) lerp(scheme.background, scheme.primaryContainer, 0.34f)
        else lerp(scheme.primaryContainer, scheme.background, 0.42f)
    }
    val baseMid = remember(isDark, scheme) {
        if (isDark) lerp(scheme.background, scheme.secondaryContainer, 0.14f)
        else lerp(scheme.background, scheme.secondaryContainer, 0.32f)
    }
    val baseBottom = remember(isDark, scheme) {
        if (isDark) lerp(scheme.background, scheme.tertiaryContainer, 0.30f)
        else lerp(scheme.tertiaryContainer, scheme.background, 0.46f)
    }

    val orbPrimary = remember(isDark, scheme) { scheme.primary.copy(alpha = if (isDark) 0.50f else 0.46f) }
    val orbSecondary = remember(isDark, scheme) { scheme.secondary.copy(alpha = if (isDark) 0.44f else 0.40f) }
    val orbTertiary = remember(isDark, scheme) { scheme.tertiary.copy(alpha = if (isDark) 0.40f else 0.38f) }
    val orbCenter = remember(isDark, scheme) { scheme.primary.copy(alpha = if (isDark) 0.24f else 0.26f) }
    val ringTint = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val maxDim = max(w, h).coerceAtLeast(1f)

                val bgBrush = Brush.linearGradient(
                    colors = listOf(baseTop, baseMid, baseBottom),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )

                val orb1Center = Offset(w * 0.14f, h * 0.12f)
                val orb1Radius = (maxDim * 0.52f).coerceAtLeast(1f)
                val orb1Brush = Brush.radialGradient(
                    colors = listOf(orbPrimary, orbPrimary.copy(alpha = 0.16f), Color.Transparent),
                    center = orb1Center,
                    radius = orb1Radius
                )

                val orb2Center = Offset(w * 0.90f, h * 0.40f)
                val orb2Radius = (maxDim * 0.50f).coerceAtLeast(1f)
                val orb2Brush = Brush.radialGradient(
                    colors = listOf(orbSecondary, orbSecondary.copy(alpha = 0.14f), Color.Transparent),
                    center = orb2Center,
                    radius = orb2Radius
                )

                val orb3Center = Offset(w * 0.22f, h * 0.86f)
                val orb3Radius = (maxDim * 0.50f).coerceAtLeast(1f)
                val orb3Brush = Brush.radialGradient(
                    colors = listOf(orbTertiary, orbTertiary.copy(alpha = 0.14f), Color.Transparent),
                    center = orb3Center,
                    radius = orb3Radius
                )

                val orb4Center = Offset(w * 0.72f, h * 0.78f)
                val orb4Radius = (maxDim * 0.40f).coerceAtLeast(1f)
                val orb4Brush = Brush.radialGradient(
                    colors = listOf(orbCenter, orbCenter.copy(alpha = 0.08f), Color.Transparent),
                    center = orb4Center,
                    radius = orb4Radius
                )

                val ring1Center = Offset(w * 0.84f, h * 0.15f)
                val ring1Radius = (maxDim * 0.30f).coerceAtLeast(1f)
                val ring1Stroke = Stroke(width = 1.5.dp.toPx())
                val ring2Center = Offset(w * 0.12f, h * 0.60f)
                val ring2Radius = (maxDim * 0.22f).coerceAtLeast(1f)
                val ring2Stroke = Stroke(width = 1.25.dp.toPx())

                onDrawBehind {
                    if (w <= 0f || h <= 0f) return@onDrawBehind
                    drawRect(brush = bgBrush)
                    drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                    drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                    drawCircle(brush = orb3Brush, radius = orb3Radius, center = orb3Center)
                    drawCircle(brush = orb4Brush, radius = orb4Radius, center = orb4Center)
                    drawCircle(color = ringTint, radius = ring1Radius, center = ring1Center, style = ring1Stroke)
                    drawCircle(color = ringTint, radius = ring2Radius, center = ring2Center, style = ring2Stroke)
                }
            },
        content = content
    )
}

@Composable
fun glassFillBrush(
    tier: GlassTier = GlassTier.CARD,
    accentColor: Color? = null,
    isSelected: Boolean = false
): Brush {
    val isDark = LocalUseDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val tint = accentColor ?: scheme.primary

    return remember(isDark, scheme, tier, tint, isSelected) {
        when {
            isSelected || tier == GlassTier.ACCENT -> {
                if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            lerp(scheme.surfaceVariant, tint, 0.42f).copy(alpha = 0.58f),
                            lerp(scheme.surface, tint, 0.22f).copy(alpha = 0.38f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            lerp(Color.White, tint, 0.24f).copy(alpha = 0.64f),
                            lerp(scheme.surface, tint, 0.14f).copy(alpha = 0.42f)
                        )
                    )
                }
            }
            tier == GlassTier.CHROME -> {
                if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            lerp(scheme.surfaceVariant, Color.White, 0.08f).copy(alpha = 0.66f),
                            scheme.surface.copy(alpha = 0.48f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.70f),
                            lerp(scheme.surface, tint, 0.08f).copy(alpha = 0.50f)
                        )
                    )
                }
            }
            tier == GlassTier.NESTED -> {
                if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            lerp(scheme.surfaceVariant, Color.White, 0.08f).copy(alpha = 0.38f),
                            scheme.surface.copy(alpha = 0.22f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.44f),
                            scheme.surface.copy(alpha = 0.24f)
                        )
                    )
                }
            }
            else -> {
                if (isDark) {
                    val baseTop = if (accentColor != null) {
                        lerp(scheme.surfaceVariant, accentColor, 0.18f)
                    } else {
                        lerp(scheme.surfaceVariant, Color.White, 0.07f)
                    }
                    Brush.linearGradient(
                        colors = listOf(
                            baseTop.copy(alpha = 0.48f),
                            scheme.surface.copy(alpha = 0.28f)
                        )
                    )
                } else {
                    val baseTop = if (accentColor != null) {
                        lerp(Color.White, accentColor, 0.10f)
                    } else {
                        Color.White
                    }
                    Brush.linearGradient(
                        colors = listOf(
                            baseTop.copy(alpha = 0.58f),
                            scheme.surface.copy(alpha = 0.34f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun glassBorderBrush(
    tier: GlassTier = GlassTier.CARD,
    accentColor: Color? = null,
    isSelected: Boolean = false
): Brush {
    val isDark = LocalUseDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val tint = accentColor ?: scheme.primary

    return remember(isDark, scheme, tier, tint, isSelected) {
        if (isSelected || tier == GlassTier.ACCENT) {
            Brush.linearGradient(
                colors = listOf(
                    if (isDark) Color.White.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.96f),
                    tint.copy(alpha = if (isDark) 0.58f else 0.48f),
                    if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.68f)
                )
            )
        } else if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.38f),
                    scheme.outlineVariant.copy(alpha = 0.22f),
                    tint.copy(alpha = 0.26f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    tint.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.62f)
                )
            )
        }
    }
}

/**
 * Applies translucent frosted-glass fill, luminous specular bevel rim, and soft inner
 * top gloss inside a single drawWithCache pass for 60/120fps scrolling performance.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    tier: GlassTier = GlassTier.CARD,
    accentColor: Color? = null,
    isSelected: Boolean = false,
    borderWidth: Dp = if (isSelected) 1.6.dp else 1.25.dp,
    @Suppress("UNUSED_PARAMETER") shadowElevation: Dp = 0.dp,
    cornerRadiusDp: Dp = 18.dp
): Modifier {
    val isDark = LocalUseDarkTheme.current
    val fill = glassFillBrush(tier = tier, accentColor = accentColor, isSelected = isSelected)
    val rim = glassBorderBrush(tier = tier, accentColor = accentColor, isSelected = isSelected)
    val sheenColor = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)
    }
    val topGlossColor = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.28f)
    }

    return this
        .clip(shape)
        .drawWithCache {
            val radiusPx = cornerRadiusDp.toPx().coerceAtMost(size.minDimension / 2f)
            val cornerRadius = CornerRadius(radiusPx, radiusPx)
            val borderStroke = Stroke(width = borderWidth.toPx())
            val sheenStroke = Stroke(width = 1.25.dp.toPx())
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(sheenColor, Color.Transparent),
                startY = 0f,
                endY = (size.height * 0.24f).coerceAtLeast(1f)
            )
            val topGlossBrush = Brush.verticalGradient(
                colors = listOf(topGlossColor, Color.Transparent),
                startY = 0f,
                endY = (size.height * 0.38f).coerceAtLeast(1f)
            )

            onDrawBehind {
                drawRoundRect(brush = fill, cornerRadius = cornerRadius)
                drawRoundRect(brush = topGlossBrush, cornerRadius = cornerRadius)
                drawRoundRect(brush = sheenBrush, cornerRadius = cornerRadius, style = sheenStroke)
                drawRoundRect(brush = rim, cornerRadius = cornerRadius, style = borderStroke)
            }
        }
}

/**
 * Lightweight frosted glass styling for small badges and checkboxes inside scrolling lists.
 */
@Composable
fun Modifier.glassBadgeSurface(
    cornerRadiusDp: Dp = 10.dp,
    accentColor: Color? = null,
    isAccent: Boolean = false,
    borderWidth: Dp = 1.25.dp
): Modifier {
    val isDark = LocalUseDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val tint = accentColor ?: scheme.primary

    val fillColor = remember(isDark, scheme, tint, isAccent) {
        if (isAccent) {
            tint.copy(alpha = if (isDark) 0.26f else 0.18f)
        } else {
            if (isDark) scheme.surfaceVariant.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.48f)
        }
    }
    val borderColor = remember(isDark, scheme, tint, isAccent) {
        if (isAccent) {
            tint.copy(alpha = if (isDark) 0.52f else 0.42f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.85f)
        }
    }

    return this.drawWithCache {
        val radiusPx = cornerRadiusDp.toPx().coerceAtMost(size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)
        val stroke = Stroke(width = borderWidth.toPx())
        onDrawBehind {
            drawRoundRect(color = fillColor, cornerRadius = cr)
            drawRoundRect(color = borderColor, cornerRadius = cr, style = stroke)
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    cornerRadius: Dp = 18.dp,
    tier: GlassTier = GlassTier.CARD,
    accentColor: Color? = null,
    isSelected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.glassSurface(
            shape = shape,
            tier = tier,
            accentColor = accentColor,
            isSelected = isSelected,
            cornerRadiusDp = cornerRadius
        ),
        content = content
    )
}

@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    isSelected: Boolean = false,
    shape: Shape = RoundedCornerShape(999.dp),
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.glassSurface(
            shape = shape,
            tier = if (isSelected) GlassTier.ACCENT else GlassTier.NESTED,
            accentColor = accentColor,
            isSelected = isSelected,
            borderWidth = if (isSelected) 1.4.dp else 1.1.dp,
            shadowElevation = if (isSelected) 4.dp else 1.dp,
            cornerRadiusDp = 999.dp
        ),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val isDark = LocalUseDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val dialogBaseColor = remember(isDark, scheme) {
        if (isDark) scheme.surface.copy(alpha = 0.84f) else Color.White.copy(alpha = 0.86f)
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = dialogBaseColor,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 480.dp)
        ) {
            GlassCard(
                shape = RoundedCornerShape(24.dp),
                cornerRadius = 24.dp,
                tier = GlassTier.CHROME
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    title()
                    Spacer(modifier = Modifier.height(12.dp))
                    text()
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}

@Composable
fun glassBorderStroke(
    accentColor: Color? = null,
    isSelected: Boolean = false
): BorderStroke {
    return BorderStroke(
        width = if (isSelected) 1.5.dp else 1.1.dp,
        brush = glassBorderBrush(
            tier = if (isSelected) GlassTier.ACCENT else GlassTier.NESTED,
            accentColor = accentColor,
            isSelected = isSelected
        )
    )
}
