package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.model.RetroPalette

val LocalRetroPalette = staticCompositionLocalOf { RetroPalette.Default }

val SargamShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SargamTheme(
    targetPalette: RetroPalette = RetroPalette.Default,
    content: @Composable () -> Unit
) {
    val animSpec = tween<androidx.compose.ui.graphics.Color>(
        durationMillis = 680,
        easing = FastOutSlowInEasing
    )

    val animatedPalette = RetroPalette(
        primarySurface = animateColorAsState(targetPalette.primarySurface, animSpec, label = "primarySurface").value,
        cardSurface = animateColorAsState(targetPalette.cardSurface, animSpec, label = "cardSurface").value,
        accent = animateColorAsState(targetPalette.accent, animSpec, label = "accent").value,
        secondaryAccent = animateColorAsState(targetPalette.secondaryAccent, animSpec, label = "secondaryAccent").value,
        onSurface = animateColorAsState(targetPalette.onSurface, animSpec, label = "onSurface").value,
        onAccent = animateColorAsState(targetPalette.onAccent, animSpec, label = "onAccent").value,
        mutedInk = animateColorAsState(targetPalette.mutedInk, animSpec, label = "mutedInk").value,
        outline = animateColorAsState(targetPalette.outline, animSpec, label = "outline").value,
        isExtracted = targetPalette.isExtracted
    )

    val colorScheme = darkColorScheme(
        primary = animatedPalette.accent,
        onPrimary = animatedPalette.onAccent,
        primaryContainer = animatedPalette.cardSurface,
        onPrimaryContainer = animatedPalette.accent,
        secondary = animatedPalette.secondaryAccent,
        onSecondary = animatedPalette.onAccent,
        secondaryContainer = animatedPalette.cardSurface,
        onSecondaryContainer = animatedPalette.onSurface,
        background = animatedPalette.primarySurface,
        onBackground = animatedPalette.onSurface,
        surface = animatedPalette.primarySurface,
        onSurface = animatedPalette.onSurface,
        surfaceVariant = animatedPalette.cardSurface,
        onSurfaceVariant = animatedPalette.mutedInk,
        outline = animatedPalette.outline,
        outlineVariant = animatedPalette.outline.copy(alpha = 0.6f)
    )

    CompositionLocalProvider(LocalRetroPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SargamTypography,
            shapes = SargamShapes,
            content = content
        )
    }
}
