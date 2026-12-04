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
 * Uses drawWithCache so radial/linear gradient brushes are allocated only when
 * container size or theme colors change — never on scroll or frame redraws.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalUseDarkTheme.current
    val scheme = MaterialTheme.colorScheme

    val baseTop = remember(isDark, scheme) {
        if (isDark) lerp(scheme.background, scheme.primaryContainer, 0.22f)
        else lerp(scheme.background, scheme.primaryContainer, 0.28f)
    }
    val baseMid = scheme.background
    val baseBottom = remember(isDark, scheme) {
        if (isDark) lerp(scheme.background, scheme.secondaryContainer, 0.20f)
        else lerp(scheme.background, scheme.tertiaryContainer, 0.24f)
    }

    val orbPrimary = remember(isDark, scheme) { scheme.primary.copy(alpha = if (isDark) 0.34f else 0.24f) }
    val orbSecondary = remember(isDark, scheme) { scheme.secondary.copy(alpha = if (isDark) 0.30f else 0.22f) }
    val orbTertiary = remember(isDark, scheme) { scheme.tertiary.copy(alpha = if (isDark) 0.26f else 0.20f) }
    val ringTint = remember(isDark) { if (isDark) Color.White.copy(alpha = 0.045f) else Color.White.copy(alpha = 0.45f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val maxDim = max(w, h).coerceAtLeast(1f)

                val bgBrush = Brush.verticalGradient(
                    colors = listOf(baseTop, baseMid, baseBottom)
                )
                val orb1Center = Offset(w * 0.14f, h * 0.12f)
                val orb1Radius = (maxDim * 0.56f).coerceAtLeast(1f)
                val orb1Brush = Brush.radialGradient(
                    colors = listOf(orbPrimary, orbPrimary.copy(alpha = 0.08f), Color.Transparent),
                    center = orb1Center,
                    radius = orb1Radius
                )
                val orb2Center = Offset(w * 0.90f, h * 0.42f)
                val orb2Radius = (maxDim * 0.54f).coerceAtLeast(1f)
                val orb2Brush = Brush.radialGradient(
                    colors = listOf(orbSecondary, orbSecondary.copy(alpha = 0.07f), Color.Transparent),
                    center = orb2Center,
                    radius = orb2Radius
                )
                val orb3Center = Offset(w * 0.24f, h * 0.88f)
                val orb3Radius = (maxDim * 0.52f).coerceAtLeast(1f)
                val orb3Brush = Brush.radialGradient(
                    colors = listOf(orbTertiary, orbTertiary.copy(alpha = 0.06f), Color.Transparent),
                    center = orb3Center,
                    radius = orb3Radius
                )
                val ring1Center = Offset(w * 0.85f, h * 0.14f)
                val ring1Radius = (maxDim * 0.34f).coerceAtLeast(1f)
                val ring1Stroke = Stroke(width = 1.5.dp.toPx())
                val ring2Center = Offset(w * 0.12f, h * 0.62f)
                val ring2Radius = (maxDim * 0.24f).coerceAtLeast(1f)
                val ring2Stroke = Stroke(width = 1.dp.toPx())

                onDrawBehind {
                    if (w <= 0f || h <= 0f) return@onDrawBehind
                    drawRect(brush = bgBrush)
                    drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                    drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                    drawCircle(brush = orb3Brush, radius = orb3Radius, center = orb3Center)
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
                            lerp(scheme.surfaceVariant, tint, 0.38f).copy(alpha = 0.78f),
                            lerp(scheme.surface, tint, 0.20f).copy(alpha = 0.62f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            lerp(Color.White, tint, 0.22f).copy(alpha = 0.86f),
                            lerp(scheme.surface, tint, 0.12f).copy(alpha = 0.72f)
                        )
                    )
                }
            }
            tier == GlassTier.CHROME -> {
                if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            lerp(scheme.surfaceVariant, Color.White, 0.05f).copy(alpha = 0.84f),
                            scheme.surface.copy(alpha = 0.76f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.86f),
                            scheme.surface.copy(alpha = 0.74f)
                        )
                    )
                }
            }
            tier == GlassTier.NESTED -> {
                if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            lerp(scheme.surfaceVariant, Color.White, 0.06f).copy(alpha = 0.62f),
                            scheme.surface.copy(alpha = 0.48f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.76f),
                            scheme.surface.copy(alpha = 0.56f)
                        )
                    )
                }
            }
            else -> {
                if (isDark) {
                    val baseTop = if (accentColor != null) {
                        lerp(scheme.surfaceVariant, accentColor, 0.14f)
                    } else {
                        lerp(scheme.surfaceVariant, Color.White, 0.05f)
                    }
                    Brush.linearGradient(
                        colors = listOf(
                            baseTop.copy(alpha = 0.66f),
                            scheme.surface.copy(alpha = 0.46f)
                        )
                    )
                } else {
                    val baseTop = if (accentColor != null) {
                        lerp(Color.White, accentColor, 0.07f)
                    } else {
                        Color.White
                    }
                    Brush.linearGradient(
                        colors = listOf(
                            baseTop.copy(alpha = 0.80f),
                            scheme.surface.copy(alpha = 0.54f)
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
                    if (isDark) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.95f),
                    tint.copy(alpha = if (isDark) 0.55f else 0.45f)
                )
            )
        } else if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.26f),
                    scheme.outlineVariant.copy(alpha = 0.18f),
                    tint.copy(alpha = 0.16f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    scheme.outlineVariant.copy(alpha = 0.30f),
                    tint.copy(alpha = 0.18f)
                )
            )
        }
    }
}

/**
 * Applies translucent glass fill, specular gradient rim, and soft inner top sheen
 * inside a single drawWithCache pass (no per-item hardware shadow RenderNodes or
 * per-frame Brush allocations).
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    tier: GlassTier = GlassTier.CARD,
    accentColor: Color? = null,
    isSelected: Boolean = false,
    borderWidth: Dp = if (isSelected) 1.5.dp else 1.dp,
    shadowElevation: Dp = 0.dp, // Kept in signature for API compatibility; hardware shadows omitted for smooth 60/120fps scrolling
    cornerRadiusDp: Dp = 18.dp
): Modifier {
    val isDark = LocalUseDarkTheme.current
    val fill = glassFillBrush(tier = tier, accentColor = accentColor, isSelected = isSelected)
    val rim = glassBorderBrush(tier = tier, accentColor = accentColor, isSelected = isSelected)
    val sheenColor = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.65f)
    }

    return this
        .clip(shape)
        .drawWithCache {
            val radiusPx = cornerRadiusDp.toPx().coerceAtMost(size.minDimension / 2f)
            val cornerRadius = CornerRadius(radiusPx, radiusPx)
            val borderStroke = Stroke(width = borderWidth.toPx())
            val sheenStroke = Stroke(width = 1.dp.toPx())
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(sheenColor, Color.Transparent),
                startY = 0f,
                endY = (size.height * 0.18f).coerceAtLeast(1f)
            )

            onDrawBehind {
                drawRoundRect(brush = fill, cornerRadius = cornerRadius)
                drawRoundRect(brush = sheenBrush, cornerRadius = cornerRadius, style = sheenStroke)
                drawRoundRect(brush = rim, cornerRadius = cornerRadius, style = borderStroke)
            }
        }
}

/**
 * Ultra-lightweight frosted glass styling for small badges and checkboxes inside scrolling lists.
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
            tint.copy(alpha = if (isDark) 0.24f else 0.16f)
        } else {
            if (isDark) scheme.surfaceVariant.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.68f)
        }
    }
    val borderColor = remember(isDark, scheme, tint, isAccent) {
        if (isAccent) {
            tint.copy(alpha = if (isDark) 0.45f else 0.35f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.22f) else scheme.outlineVariant.copy(alpha = 0.55f)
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
            borderWidth = if (isSelected) 1.25.dp else 1.dp,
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
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Transparent,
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
        width = if (isSelected) 1.5.dp else 1.dp,
        brush = glassBorderBrush(
            tier = if (isSelected) GlassTier.ACCENT else GlassTier.NESTED,
            accentColor = accentColor,
            isSelected = isSelected
        )
    )
}
