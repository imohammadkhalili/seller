package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DashboardChartPoint
import com.example.ui.theme.LocalHeroGradientColors

/**
 * Shared corner-radius constants strictly calibrated to the Frosted Bento Glass mockup.
 */
object MockupRadii {
    val HeaderBottom: Dp = 26.dp
    val SheetTop: Dp = 28.dp
    val FeatureCard: Dp = 26.dp
    val Card: Dp = 20.dp
    val FabSquircle: Dp = 18.dp
    val InputPill: Dp = 16.dp
    val IconTile: Dp = 12.dp
}

/**
 * Diffused atmospheric backdrop with soft pastel peach & periwinkle ambient halos behind
 * translucent glass cards — replicating the airy icy-blue + warm-blush glow in the mockup.
 */
@Composable
fun AtmosphericCanvasBackdrop(
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val baseBg = MaterialTheme.colorScheme.background
    if (hero.isAmoled) {
        Box(modifier = modifier.background(baseBg))
        return
    }
    val topGlow = if (hero.isDark) {
        Color(0xFF475B99).copy(alpha = 0.22f)
    } else {
        Color(0xFFC5D5FA).copy(alpha = 0.65f)
    }
    val peachGlow = if (hero.isDark) {
        Color(0xFF8C5338).copy(alpha = 0.16f)
    } else {
        Color(0xFFFAD3BA).copy(alpha = 0.58f)
    }
    val lowerBlueGlow = if (hero.isDark) {
        Color(0xFF2D3C6B).copy(alpha = 0.18f)
    } else {
        Color(0xFFD2DFFA).copy(alpha = 0.55f)
    }

    Canvas(
        modifier = modifier.background(baseBg)
    ) {
        // Upper-start periwinkle light bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topGlow, Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.12f),
                radius = size.width * 0.78f
            ),
            radius = size.width * 0.78f,
            center = Offset(size.width * 0.18f, size.height * 0.12f)
        )
        // Upper-middle warm peach blush bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(peachGlow, Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.28f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.82f, size.height * 0.28f)
        )
        // Lower-center soft cool mist bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lowerBlueGlow, Color.Transparent),
                center = Offset(size.width * 0.35f, size.height * 0.76f),
                radius = size.width * 0.82f
            ),
            radius = size.width * 0.82f,
            center = Offset(size.width * 0.35f, size.height * 0.76f)
        )
    }
}

/**
 * Flat minimalist header backdrop (zero colored gradients).
 */
@Composable
fun MeshGradientHeaderBackdrop(
    modifier: Modifier = Modifier,
    height: Dp = 0.dp,
    fadeIntoBackground: Boolean = true
) {
    Spacer(modifier = modifier.height(0.dp))
}

/**
 * Pure white curved-bottom header sheet (`34.dp` bottom corners) floating softly
 * over the cool lavender-white `#F6F7FB` canvas — directly replicating the signature
 * rounded white header panel in the uploaded UI design.
 */
@Composable
fun CurvedWhiteHeaderSheet(
    modifier: Modifier = Modifier,
    bottomCornerRadius: Dp = MockupRadii.HeaderBottom,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(
        topStart = 0.dp,
        topEnd = 0.dp,
        bottomStart = bottomCornerRadius,
        bottomEnd = bottomCornerRadius
    )
    val shadowModifier = if (!hero.isAmoled) {
        Modifier.shadow(
            elevation = if (hero.isDark) 4.dp else 12.dp,
            shape = shape,
            ambientColor = hero.cardAmbientShadow,
            spotColor = hero.cardAmbientShadow
        )
    } else {
        Modifier
    }
    val border = when {
        hero.isAmoled -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        hero.isDark -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        else -> null
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .then(shadowModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Asymmetric minimalist two-bar menu glyph matching the top-left hamburger icon in the mockup.
 */
@Composable
fun MinimalMenuGlyph(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val strokeW = 2.1.dp.toPx()
        val y1 = size.height * 0.34f
        val y2 = size.height * 0.66f
        val padX = 2.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(padX, y1),
            end = Offset(size.width - padX, y1),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(padX + size.width * 0.24f, y2),
            end = Offset(size.width - padX, y2),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Frosted glass elevated card matching the signature translucent bento surfaces in the mockup:
 * soft white glass in Light mode with a crisp 1dp bright rim highlight & subtle ambient shadow;
 * deep slate glass in Dark & Pure Black modes.
 */
@Composable
fun FintechSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = MockupRadii.Card,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedColor = when {
        containerColor != MaterialTheme.colorScheme.surface -> containerColor
        hero.isAmoled -> MaterialTheme.colorScheme.surface
        hero.isDark -> MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val shadowElev = when {
        hero.isAmoled -> 0.dp
        hero.isDark -> 4.dp
        else -> 10.dp
    }
    val border = when {
        hero.isAmoled -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        hero.isDark -> BorderStroke(1.dp, hero.glassBorder)
        else -> BorderStroke(1.dp, hero.glassBorder)
    }
    val shadowModifier = if (shadowElev > 0.dp) {
        Modifier.shadow(
            elevation = shadowElev,
            shape = shape,
            ambientColor = hero.cardAmbientShadow,
            spotColor = hero.cardAmbientShadow
        )
    } else {
        Modifier
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = resolvedColor,
            border = border,
            modifier = modifier.then(shadowModifier)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    } else {
        Surface(
            shape = shape,
            color = resolvedColor,
            border = border,
            modifier = modifier.then(shadowModifier)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Pure white `20.dp` card with ultra-soft diagonal hatch lines replicating the
 * "Lunch break" placeholder card in the uploaded UI mockup — ideal for airy empty states.
 */
@Composable
fun DiagonalHatchedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MockupRadii.Card,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val stripeColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (hero.isDark) 0.35f else 0.70f
    )
    val surfaceColor = MaterialTheme.colorScheme.surface

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(
                if (!hero.isAmoled) {
                    Modifier.shadow(
                        elevation = if (hero.isDark) 2.dp else 6.dp,
                        shape = shape,
                        ambientColor = hero.cardAmbientShadow,
                        spotColor = hero.cardAmbientShadow
                    )
                } else Modifier
            )
            .clip(shape)
            .background(surfaceColor)
            .drawBehind {
                val step = 12.dp.toPx()
                val stroke = 2.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = stripeColor,
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = stroke
                    )
                    x += step
                }
            }
            .then(
                if (hero.isDark) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), shape)
                } else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Signature capsule chip with leading radio dot (`◉` when active, `○` when inactive),
 * exactly matching the "Design" / "Frontend" category pills in the uploaded UI mockup.
 */
@Composable
fun RadioDotCapsuleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(50)
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.surface,
        label = "radio_chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface,
        label = "radio_chip_text"
    )

    val shadowMod = when {
        hero.isAmoled -> Modifier
        selected -> Modifier.shadow(
            elevation = if (hero.isDark) 6.dp else 12.dp,
            shape = shape,
            ambientColor = accentColor.copy(alpha = 0.28f),
            spotColor = accentColor.copy(alpha = 0.42f)
        )
        else -> Modifier.shadow(
            elevation = if (hero.isDark) 0.dp else 4.dp,
            shape = shape,
            ambientColor = hero.cardAmbientShadow,
            spotColor = hero.cardAmbientShadow
        )
    }

    val border = if (selected) {
        null
    } else {
        BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (hero.isDark) 0.8f else 0.9f)
        )
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = bgColor,
        border = border,
        modifier = modifier
            .then(shadowMod)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Crisp radio dot indicator matching mockup's "◉ Design / ○ Frontend"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(12.dp)
                    .border(
                        width = 1.6.dp,
                        color = if (selected) {
                            selectedContentColor.copy(alpha = 0.95f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
                        },
                        shape = CircleShape
                    )
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(selectedContentColor)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Signature glowing rounded-square `+` floating action button (`18.dp` corner radius)
 * matching the iconic bottom-right `+` squircle button in the uploaded mockup.
 */
@Composable
fun GlowingSquircleFab(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector = Icons.Rounded.Add,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(MockupRadii.FabSquircle)
    val shadowMod = if (!hero.isAmoled) {
        Modifier.shadow(
            elevation = if (hero.isDark) 8.dp else 16.dp,
            shape = shape,
            ambientColor = containerColor.copy(alpha = 0.30f),
            spotColor = containerColor.copy(alpha = 0.45f)
        )
    } else Modifier

    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        modifier = modifier
            .then(shadowMod)
            .minimumInteractiveComponentSize()
    ) {
        if (label.isNullOrBlank()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Signature full-capsule primary CTA button ("Done" pill in the mockup) with soft colored glow shadow.
 */
@Composable
fun GlowingPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(50)
    val activeBg = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceContainerHigh
    val activeFg = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant

    val shadowMod = if (enabled && !hero.isAmoled) {
        Modifier.shadow(
            elevation = if (hero.isDark) 5.dp else 10.dp,
            shape = shape,
            ambientColor = containerColor.copy(alpha = 0.26f),
            spotColor = containerColor.copy(alpha = 0.34f)
        )
    } else Modifier

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = activeBg,
        modifier = modifier
            .then(shadowMod)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = activeFg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = activeFg,
                maxLines = 1
            )
        }
    }
}

/**
 * Sleek minimal drag handle matching the bottom sheet in the uploaded mockup.
 */
@Composable
fun MinimalSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 4.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        )
    }
}

/**
 * Flat high-contrast hero banner card (ZERO gradients) with soft cool shadow.
 */
@Composable
fun FrostedGradientHeroCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MockupRadii.FeatureCard,
    content: @Composable BoxScope.() -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .then(
                if (!hero.isAmoled) {
                    Modifier.shadow(
                        elevation = if (hero.isDark) 4.dp else 14.dp,
                        shape = shape,
                        ambientColor = hero.start.copy(alpha = if (hero.isDark) 0.30f else 0.24f),
                        spotColor = hero.start.copy(alpha = if (hero.isDark) 0.35f else 0.32f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(hero.start)
            .border(
                width = if (hero.isAmoled) 1.dp else 0.dp,
                color = if (hero.isAmoled) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
                shape = shape
            ),
        content = content
    )
}

/**
 * Clean translucent inner band placed inside FrostedGradientHeroCard.
 */
@Composable
fun FrostedGlassInnerBand(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MockupRadii.InputPill,
    content: @Composable ColumnScope.() -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = if (hero.isDark) 0.08f else 0.13f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (hero.isDark) 0.10f else 0.15f),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        content = content
    )
}

/**
 * Soft tinted squircle icon tile matching the `#EEF0FF` rounded-square accents in the mockup.
 */
@Composable
fun FintechIconTile(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    size: Dp = 42.dp,
    cornerRadius: Dp = MockupRadii.IconTile,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

/**
 * Clean full-capsule status pill badge.
 */
@Composable
fun StatusPillBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = backgroundColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Solid minimalist circular progress ring (zero gradients).
 */
@Composable
fun GradientCircularProgressRing(
    progress: Float,
    centerPrimaryText: String,
    centerSecondaryText: String? = null,
    startColor: Color = LocalHeroGradientColors.current.shade1,
    endColor: Color = LocalHeroGradientColors.current.shade2,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    size: Dp = 104.dp,
    strokeWidth: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = startColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = centerPrimaryText,
                style = if (size >= 90.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            if (!centerSecondaryText.isNullOrBlank()) {
                Text(
                    text = centerSecondaryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun CircularMetricRing(
    progress: Float,
    centerLabel: String,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    size: Dp = 56.dp,
    strokeWidth: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    GradientCircularProgressRing(
        progress = progress,
        centerPrimaryText = centerLabel,
        startColor = activeColor,
        endColor = activeColor,
        trackColor = trackColor,
        size = size,
        strokeWidth = strokeWidth,
        modifier = modifier
    )
}

/**
 * Clean flat horizontal progress bar (zero gradient).
 */
@Composable
fun MiniGradientProgressBar(
    progress: Float,
    startColor: Color = LocalHeroGradientColors.current.shade1,
    endColor: Color = LocalHeroGradientColors.current.shade2,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "mini_progress_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        if (animated > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(startColor)
            )
        }
    }
}

/**
 * Single toggleable series rendered on the minimalist multi-series dashboard spline chart.
 */
data class MinimalChartSeries(
    val id: String,
    val values: List<Double>,
    val color: Color,
    val strokeWidthDp: Float = 2.6f,
    val normalizeIndependently: Boolean = false
)

/**
 * Compact, minimalist multi-series spline chart (30% shorter: 144.dp total, 104.dp plot area).
 */
@Composable
fun MinimalMultiSeriesSplineChart(
    pointCount: Int,
    seriesList: List<MinimalChartSeries>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    tooltipPrimaryText: String = "",
    tooltipSecondaryText: String = "",
    gridColor: Color = MaterialTheme.colorScheme.outlineVariant,
    surfaceColor: Color = MaterialTheme.colorScheme.surface,
    totalHeight: Dp = 90.dp,
    chartTopOffset: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val safeIdx = if (pointCount > 0) selectedIndex.coerceIn(0, pointCount - 1) else 0

    val sharedMonetaryMax = seriesList
        .filter { !it.normalizeIndependently }
        .flatMap { it.values }
        .maxOfOrNull { it.coerceAtLeast(0.0) }
        ?.coerceAtLeast(1.0)
        ?: 1.0

    val chartHeight = (totalHeight - chartTopOffset).coerceAtLeast(48.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
    ) {
        val totalWidthDp = maxWidth

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = chartTopOffset)
                .height(chartHeight)
                .pointerInput(pointCount) {
                    detectTapGestures { offset ->
                        if (pointCount > 0 && size.width > 0) {
                            val stepX = if (pointCount > 1) {
                                size.width.toFloat() / (pointCount - 1)
                            } else {
                                size.width.toFloat()
                            }
                            val idx = if (pointCount == 1) 0
                            else ((offset.x / stepX) + 0.5f).toInt().coerceIn(0, pointCount - 1)
                            onSelectIndex(idx)
                        }
                    }
                }
        ) {
            if (pointCount <= 0) return@Canvas

            val padH = 14.dp.toPx()
            val padTop = 8.dp.toPx()
            val padBottom = 8.dp.toPx()
            val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val baselineY = size.height - padBottom
            val stepX = if (pointCount > 1) usableW / (pointCount - 1) else 0f

            val dotEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f), 0f)
            for (idx in 0 until pointCount) {
                val x = if (pointCount == 1) size.width / 2f else padH + idx * stepX
                drawLine(
                    color = gridColor.copy(alpha = if (idx == safeIdx) 0.95f else 0.55f),
                    start = Offset(x, padTop),
                    end = Offset(x, baselineY),
                    strokeWidth = if (idx == safeIdx) 1.5.dp.toPx() else 1.dp.toPx(),
                    pathEffect = if (idx == safeIdx) null else dotEffect
                )
            }

            fun buildSmoothPath(coords: List<Offset>): Path {
                val path = Path()
                if (coords.isEmpty()) return path
                path.moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
                return path
            }

            seriesList.forEach { series ->
                if (series.values.isEmpty()) return@forEach
                val seriesMax = if (series.normalizeIndependently) {
                    (series.values.maxOfOrNull { it.coerceAtLeast(0.0) } ?: 1.0).coerceAtLeast(1.0)
                } else {
                    sharedMonetaryMax
                }
                val coords = series.values.take(pointCount).mapIndexed { idx, v ->
                    val x = if (pointCount == 1) size.width / 2f else padH + idx * stepX
                    val ratio = (v.coerceAtLeast(0.0) / seriesMax).toFloat().coerceIn(0f, 1f)
                    val y = baselineY - (usableH * ratio)
                    Offset(x, y)
                }
                if (coords.size >= 2) {
                    drawPath(
                        path = buildSmoothPath(coords),
                        color = series.color,
                        style = Stroke(width = series.strokeWidthDp.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                val sel = coords.getOrNull(safeIdx)
                if (sel != null) {
                    drawCircle(
                        color = surfaceColor,
                        radius = 6.dp.toPx(),
                        center = sel
                    )
                    drawCircle(
                        color = series.color,
                        radius = 4.4.dp.toPx(),
                        center = sel
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 2.dp.toPx(),
                        center = sel
                    )
                }
            }
        }

        if (pointCount > 0 && tooltipPrimaryText.isNotBlank()) {
            val fractionFromLeft = if (pointCount > 1) {
                safeIdx.toFloat() / (pointCount - 1).toFloat()
            } else 0.5f
            val tooltipWidthEstimate = 152.dp
            val targetFromRight = (totalWidthDp - 28.dp) * (1f - fractionFromLeft) + 14.dp - (tooltipWidthEstimate / 2)
            val clampedOffset = targetFromRight.coerceIn(0.dp, (totalWidthDp - tooltipWidthEstimate).coerceAtLeast(0.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = hero.tooltipBg,
                shadowElevation = if (hero.isAmoled) 0.dp else 6.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = clampedOffset, y = 0.dp)
                    .widthIn(min = 96.dp, max = 186.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tooltipPrimaryText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = hero.tooltipInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tooltipSecondaryText.isNotBlank()) {
                        Text(
                            text = tooltipSecondaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = hero.tooltipInk.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmoothAreaSplineChart(
    points: List<DashboardChartPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    tooltipPrimaryText: String = "",
    tooltipSecondaryText: String = "",
    primaryColor: Color = LocalHeroGradientColors.current.shade1,
    secondaryColor: Color = LocalHeroGradientColors.current.shade2,
    gridColor: Color = MaterialTheme.colorScheme.outlineVariant,
    surfaceColor: Color = MaterialTheme.colorScheme.surface,
    modifier: Modifier = Modifier
) {
    MinimalMultiSeriesSplineChart(
        pointCount = points.size,
        seriesList = listOf(
            MinimalChartSeries(id = "sales", values = points.map { it.revenue }, color = primaryColor, strokeWidthDp = 2.8f),
            MinimalChartSeries(id = "profit", values = points.map { it.profit }, color = secondaryColor, strokeWidthDp = 2.2f)
        ),
        selectedIndex = selectedIndex,
        onSelectIndex = onSelectIndex,
        tooltipPrimaryText = tooltipPrimaryText,
        tooltipSecondaryText = tooltipSecondaryText,
        gridColor = gridColor,
        surfaceColor = surfaceColor,
        modifier = modifier
    )
}

@Composable
fun FintechQuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    FintechSurfaceCard(
        onClick = onClick,
        cornerRadius = MockupRadii.Card,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FintechIconTile(icon = icon, size = 40.dp, cornerRadius = MockupRadii.IconTile)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Clean frameless icon touch target (`44.dp` minimum interactive area) with gentle
 * spring press-scale feedback for fluid, soft touch responsiveness.
 */
@Composable
fun FramelessHeaderIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fluidPressScale(interactionSource, pressedScale = 0.92f)
            .size(42.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        content = content
    )
}

/**
 * Shared fluid spring motion tokens crafted for silky, critically-damped transitions
 * without harsh abrupt cuts.
 */
object FluidMotion {
    val FluentEasing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1.0f)

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = 0.90f,
        stiffness = 380f
    )

    fun <T> tactileSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = 480f
    )

    fun <T> colorSpring() = tween<T>(
        durationMillis = 167,
        easing = FluentEasing
    )
}

/**
 * Subtle spring press-scale feedback that gives capsules, pills, and menu rows
 * a soft, tactile feel on touch.
 */
fun Modifier.fluidPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = FluidMotion.tactileSpring(),
        label = "fluid_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Applies real GPU-accelerated Gaussian blur on Android 12+ (API 31+) when [radius] > 0.dp.
 * Gracefully becomes a no-op on older API levels.
 */
fun Modifier.frostedBackdropBlur(radius: Dp): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        this
    }
}

/**
 * Fluent 2 Acrylic surface container with translucent luminosity layer, crisp 1dp hairline rim,
 * and subtle elevation shadow — zero gradients.
 */
@Composable
fun FrostedGlassCapsule(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(MockupRadii.FeatureCard),
    glassAlpha: Float = 0.84f,
    shadowElevation: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val effectiveAlpha = when {
        hero.isAmoled -> (glassAlpha + 0.08f).coerceAtMost(0.92f)
        hero.isDark -> (glassAlpha + 0.04f).coerceAtMost(0.88f)
        else -> glassAlpha
    }
    val glassFill = when {
        hero.isAmoled -> Color(0xFF14161D).copy(alpha = effectiveAlpha)
        hero.isDark -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = effectiveAlpha)
        else -> Color.White.copy(alpha = effectiveAlpha)
    }
    val glassRim = when {
        hero.isAmoled -> Color.White.copy(alpha = 0.14f)
        hero.isDark -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.96f)
    }
    val outerHairline = when {
        hero.isAmoled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        hero.isDark -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.85f)
    }
    val shadowMod = if (!hero.isAmoled && shadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = if (hero.isDark) (shadowElevation * 0.55f) else shadowElevation,
            shape = shape,
            ambientColor = hero.cardAmbientShadow,
            spotColor = hero.cardAmbientShadow
        )
    } else {
        Modifier
    }

    Surface(
        shape = shape,
        color = glassFill,
        border = BorderStroke(1.dp, outerHairline),
        modifier = modifier.then(shadowMod)
    ) {
        Box(
            modifier = Modifier
                .border(width = 0.75.dp, color = glassRim, shape = shape)
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Circular frosted-glass icon button (40.dp) matching the header circles and `↗` card corner
 * action buttons in the uploaded mockup.
 */
@Composable
fun CircularGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    badgeDot: Boolean = false
) {
    val hero = LocalHeroGradientColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val fill = when {
        hero.isAmoled -> MaterialTheme.colorScheme.surfaceContainer
        hero.isDark -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
        else -> Color.White.copy(alpha = 0.84f)
    }

    Box(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = fill,
            border = BorderStroke(1.dp, hero.glassBorder),
            modifier = Modifier
                .fluidPressScale(interactionSource, pressedScale = 0.92f)
                .size(size)
                .then(
                    if (!hero.isAmoled) {
                        Modifier.shadow(
                            elevation = if (hero.isDark) 3.dp else 8.dp,
                            shape = CircleShape,
                            ambientColor = hero.cardAmbientShadow,
                            spotColor = hero.cardAmbientShadow
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick
                )
                .minimumInteractiveComponentSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
        }
    }
}

/**
 * Large frosted bento glass wrapper (`26.dp`) with optional soft warm peach corner ambient bloom,
 * replicating the "Your Analytics" and "Product Performance" outer Bento frames in the mockup.
 */
@Composable
fun FrostedBentoContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MockupRadii.FeatureCard,
    warmCornerGlow: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseFill = when {
        hero.isAmoled -> MaterialTheme.colorScheme.surface
        hero.isDark -> MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
        else -> Color.White.copy(alpha = 0.64f)
    }

    Box(
        modifier = modifier
            .then(
                if (!hero.isAmoled) {
                    Modifier.shadow(
                        elevation = if (hero.isDark) 4.dp else 14.dp,
                        shape = shape,
                        ambientColor = hero.cardAmbientShadow,
                        spotColor = hero.cardAmbientShadow
                    )
                } else Modifier
            )
            .clip(shape)
            .background(baseFill)
            .then(
                if (warmCornerGlow && !hero.isAmoled) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    hero.peachTileStart.copy(alpha = if (hero.isDark) 0.25f else 0.52f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.14f),
                                radius = size.width * 0.68f
                            ),
                            radius = size.width * 0.68f,
                            center = Offset(size.width * 0.85f, size.height * 0.14f)
                        )
                    }
                } else Modifier
            )
            .border(width = 1.dp, color = hero.glassBorder, shape = shape)
            .padding(contentPadding)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/**
 * Nested 2x2 Bento KPI tile (`20.dp` radius) supporting both crisp frosted white glass and
 * the signature warm peach-blush highlighted KPI surface (`highlightedPeach = true`).
 */
@Composable
fun BentoKpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlightedPeach: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueTestTag: String? = null,
    onClick: (() -> Unit)? = null
) {
    val hero = LocalHeroGradientColors.current
    val shape = RoundedCornerShape(MockupRadii.Card)

    val bgBrush = if (highlightedPeach) {
        Brush.verticalGradient(
            colors = listOf(
                hero.peachTileStart.copy(alpha = if (hero.isDark) 0.92f else 0.88f),
                hero.peachTileEnd.copy(alpha = if (hero.isDark) 0.88f else 0.95f)
            )
        )
    } else {
        val neutral = when {
            hero.isAmoled -> MaterialTheme.colorScheme.surfaceContainerLow
            hero.isDark -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
            else -> Color.White.copy(alpha = 0.86f)
        }
        Brush.verticalGradient(colors = listOf(neutral, neutral))
    }

    val iconBg = if (highlightedPeach) {
        if (hero.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.68f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Box(
        modifier = modifier
            .then(
                if (!hero.isAmoled) {
                    Modifier.shadow(
                        elevation = if (hero.isDark) 2.dp else 6.dp,
                        shape = shape,
                        ambientColor = hero.cardAmbientShadow,
                        spotColor = hero.cardAmbientShadow
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, color = hero.glassBorder, shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 13.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(iconBg)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Cobalt-blue or mint-green delta badge pill matching `↗ +12.4%` & `↗ +18.2%` in the mockup.
 */
@Composable
fun MockupDeltaPill(
    text: String,
    cobaltStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val bg = if (cobaltStyle) hero.cobaltPill else hero.growthMintBg
    val ink = if (cobaltStyle) Color.White else hero.growthMintInk
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

/**
 * Segmented capsule tab bar matching "Daily | Weekly | Monthly" and "Top Selling | Best Revenue".
 */
@Composable
fun <T> MockupSegmentedTabStrip(
    items: List<Pair<T, String>>,
    selectedItem: T,
    onSelect: (T) -> Unit,
    obsidianSelected: Boolean = false,
    modifier: Modifier = Modifier,
    itemTagPrefix: String = "seg"
) {
    val hero = LocalHeroGradientColors.current
    val trackColor = if (hero.isDark) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        Color(0xFFE7ECF5).copy(alpha = 0.85f)
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = trackColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (item, label) ->
                val selected = item == selectedItem
                val selectedBg = if (obsidianSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    if (hero.isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White
                }
                val selectedFg = if (obsidianSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                Surface(
                    onClick = { onSelect(item) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) selectedBg else Color.Transparent,
                    shadowElevation = if (selected && !hero.isAmoled) 3.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${itemTagPrefix}_${item.toString().lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) selectedFg else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Signature Mockup Capsule Bar Chart with periwinkle vertical pill bars, diagonal-hatched warm
 * peach selected/peak bar + floating pill badge, plus optional overlaid multi-series spline lines.
 */
@Composable
fun MockupCapsuleBarChart(
    pointCount: Int,
    barValues: List<Double>,
    overlaySeriesList: List<MinimalChartSeries>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    floatingBadgeText: String = "",
    tooltipSecondaryText: String = "",
    totalHeight: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val hero = LocalHeroGradientColors.current
    val safeIdx = if (pointCount > 0) selectedIndex.coerceIn(0, pointCount - 1) else 0
    val barMax = (barValues.maxOfOrNull { it.coerceAtLeast(0.0) } ?: 1.0).coerceAtLeast(1.0)
    val sharedOverlayMax = overlaySeriesList
        .filter { !it.normalizeIndependently }
        .flatMap { it.values }
        .maxOfOrNull { it.coerceAtLeast(0.0) }
        ?.coerceAtLeast(barMax)
        ?: barMax

    val topOffset = 28.dp
    val chartHeight = (totalHeight - topOffset).coerceAtLeast(72.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
    ) {
        val totalWidthDp = maxWidth

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topOffset)
                .height(chartHeight)
                .pointerInput(pointCount) {
                    detectTapGestures { offset ->
                        if (pointCount > 0 && size.width > 0) {
                            val slotW = size.width.toFloat() / pointCount.toFloat()
                            val visualIdx = (offset.x / slotW).toInt().coerceIn(0, pointCount - 1)
                            // Note: labels in RTL row are drawn right-to-left (reversed in Row),
                            // so match visual X left-to-right to actual point index:
                            val actualIdx = (pointCount - 1 - visualIdx).coerceIn(0, pointCount - 1)
                            onSelectIndex(actualIdx)
                        }
                    }
                }
        ) {
            if (pointCount <= 0) return@Canvas

            val slotW = size.width / pointCount.toFloat()
            val barW = (slotW * 0.56f).coerceIn(14.dp.toPx(), 32.dp.toPx())
            val padTop = 6.dp.toPx()
            val padBottom = 4.dp.toPx()
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val baselineY = size.height - padBottom
            val minBarH = 18.dp.toPx()

            // Subtle horizontal guide lines
            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
            for (g in 1..2) {
                val gy = padTop + usableH * (g / 3f)
                drawLine(
                    color = hero.periwinkleBar.copy(alpha = 0.22f),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }

            // Draw Capsule Bars (RTL order: index 0 on the right, lastIndex on the left)
            for (actualIdx in 0 until pointCount) {
                val visualSlot = pointCount - 1 - actualIdx
                val centerX = visualSlot * slotW + slotW / 2f
                val value = barValues.getOrElse(actualIdx) { 0.0 }.coerceAtLeast(0.0)
                val ratio = (value / barMax).toFloat().coerceIn(0f, 1f)
                val barH = if (value > 0.0) (usableH * ratio).coerceAtLeast(minBarH) else minBarH * 0.55f
                val left = centerX - barW / 2f
                val top = baselineY - barH
                val cornerR = barW / 2f
                val isSelected = actualIdx == safeIdx

                val barPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(left, top, left + barW, baselineY),
                            cornerRadius = CornerRadius(cornerR, cornerR)
                        )
                    )
                }

                if (isSelected) {
                    drawPath(path = barPath, color = hero.peachBar)
                    clipPath(barPath) {
                        val step = 6.dp.toPx()
                        var y = top - barW
                        while (y < baselineY + barW) {
                            drawLine(
                                color = Color.White.copy(alpha = if (hero.isDark) 0.22f else 0.48f),
                                start = Offset(left - 4f, y + barW),
                                end = Offset(left + barW + 4f, y),
                                strokeWidth = 2.dp.toPx()
                            )
                            y += step
                        }
                    }
                } else {
                    val alpha = if (value > 0.0) 0.85f else 0.30f
                    drawPath(path = barPath, color = hero.periwinkleBar.copy(alpha = alpha))
                }
            }

            // Overlay multi-series smooth splines when comparison metrics are toggled on
            if (overlaySeriesList.isNotEmpty()) {
                fun buildPath(coords: List<Offset>): Path {
                    val p = Path()
                    if (coords.isEmpty()) return p
                    p.moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        p.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                    return p
                }

                overlaySeriesList.forEach { series ->
                    if (series.values.isEmpty()) return@forEach
                    val seriesMax = if (series.normalizeIndependently) {
                        (series.values.maxOfOrNull { it.coerceAtLeast(0.0) } ?: 1.0).coerceAtLeast(1.0)
                    } else {
                        sharedOverlayMax
                    }
                    val coords = (0 until pointCount).map { actualIdx ->
                        val visualSlot = pointCount - 1 - actualIdx
                        val cx = visualSlot * slotW + slotW / 2f
                        val v = series.values.getOrElse(actualIdx) { 0.0 }.coerceAtLeast(0.0)
                        val r = (v / seriesMax).toFloat().coerceIn(0f, 1f)
                        Offset(cx, baselineY - usableH * r)
                    }
                    if (coords.size >= 2) {
                        drawPath(
                            path = buildPath(coords),
                            color = series.color,
                            style = Stroke(width = series.strokeWidthDp.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    coords.getOrNull(safeIdx)?.let { sel ->
                        drawCircle(color = Color.White, radius = 5.dp.toPx(), center = sel)
                        drawCircle(color = series.color, radius = 3.5.dp.toPx(), center = sel)
                    }
                }
            }
        }

        // Floating Peach Value Badge Pill anchored above selected bar
        if (pointCount > 0 && floatingBadgeText.isNotBlank()) {
            val visualSlot = (pointCount - 1 - safeIdx).coerceIn(0, pointCount - 1)
            val centerFractionFromLeft = (visualSlot + 0.5f) / pointCount.toFloat()
            val badgeWidthEst = 112.dp
            // Parent Box is RTL; Alignment.TopStart is right edge, so compute offset from right:
            val centerFromRight = totalWidthDp * (1f - centerFractionFromLeft)
            val xOffset = (centerFromRight - badgeWidthEst / 2)
                .coerceIn(0.dp, (totalWidthDp - badgeWidthEst).coerceAtLeast(0.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = hero.tooltipBg,
                shadowElevation = if (hero.isAmoled) 0.dp else 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = xOffset, y = 0.dp)
                    .widthIn(min = 76.dp, max = 148.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = floatingBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = hero.tooltipInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tooltipSecondaryText.isNotBlank()) {
                        Text(
                            text = tooltipSecondaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = hero.tooltipInk.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

