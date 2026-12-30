package com.example.ui.components

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Track
import com.example.ui.theme.LocalRetroPalette

/**
 * Builds an Apple Music–style AnnotatedString that sweeps smoothly left-to-right across words
 * from muted translucent white to luminous pure white.
 */
fun buildWordByWordKaraokeText(
    text: String,
    smoothProgress: Float,
    glowColor: Color = Color.White,
    unfilledAlpha: Float = 0.32f,
    filledColor: Color = Color.White,
    leadColor: Color = Color.White
): AnnotatedString {
    if (text.isBlank()) return AnnotatedString("")
    val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return AnnotatedString(text)
    val clamped = smoothProgress.coerceIn(0f, 1f)
    return buildAnnotatedString {
        val total = words.size.toFloat()
        val softWindow = 0.65f / total
        words.forEachIndexed { idx, word ->
            val startFrac = idx / total
            val endFrac = (idx + 1) / total
            val centerFrac = (startFrac + endFrac) * 0.5f
            val distToHead = kotlin.math.abs(clamped - centerFrac)
            val isLeadingEdge = distToHead <= softWindow && clamped >= startFrac - 0.04f
            val wordFill = ((clamped - startFrac) / (endFrac - startFrac)).coerceIn(0f, 1f)
            val color = when {
                isLeadingEdge -> lerp(leadColor, filledColor, 0.5f)
                wordFill >= 1f -> filledColor
                else -> lerp(Color.White.copy(alpha = unfilledAlpha), filledColor, wordFill)
            }
            pushStyle(
                SpanStyle(
                    color = color,
                    shadow = if (isLeadingEdge) {
                        Shadow(color = glowColor.copy(alpha = 0.58f), blurRadius = 18f)
                    } else null
                )
            )
            append(word)
            pop()
            if (idx < words.lastIndex) {
                append(" ")
            }
        }
    }
}

/**
 * Apple Music–style synced lyric row featuring left-aligned heavy typography,
 * pure white word-by-word highlight progression, distance-based blur/fade depth,
 * tap-to-seek, and long-press to share a lyric card.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WordByWordLyricLineRow(
    text: String,
    isActive: Boolean,
    lineProgress: Float,
    distance: Int,
    glowColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val smoothProgress by animateFloatAsState(
        targetValue = if (isActive) lineProgress.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
        label = "wordProgress"
    )
    val targetAlpha = when {
        isActive -> 1.0f
        distance == 1 -> 0.42f
        else -> 0.24f
    }
    val lineAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 220f),
        label = "lyricAlpha"
    )
    val targetScale = when {
        isActive -> 1.045f
        distance == 1 -> 0.965f
        else -> 0.935f
    }
    val lineScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 220f),
        label = "lyricScale"
    )
    val lineOffsetY by animateFloatAsState(
        targetValue = if (isActive) -4f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "lyricSlideY"
    )

    val displayText = remember(text) { capitalizeFirstLetter(text) }

    val annotatedText = remember(displayText, isActive, smoothProgress) {
        if (!isActive || displayText.isBlank()) {
            AnnotatedString(displayText)
        } else {
            buildWordByWordKaraokeText(
                text = displayText,
                smoothProgress = smoothProgress,
                glowColor = Color.White,
                unfilledAlpha = 0.34f,
                filledColor = Color.White,
                leadColor = Color.White
            )
        }
    }

    val blurDp = when {
        isActive -> 0.dp
        distance == 1 -> 1.2.dp
        else -> 2.2.dp
    }

    Text(
        text = annotatedText,
        textAlign = TextAlign.Start,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = if (isActive) 30.sp else if (distance == 1) 24.sp else 22.sp,
            lineHeight = if (isActive) 37.sp else if (distance == 1) 30.sp else 28.sp,
            fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
            letterSpacing = if (isActive) (-0.75).sp else (-0.45).sp,
            shadow = if (isActive) Shadow(color = Color.White.copy(alpha = 0.42f), blurRadius = 20f) else null
        ),
        color = Color.White,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = lineAlpha
                scaleX = lineScale
                scaleY = lineScale
                translationY = lineOffsetY
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .then(
                if (blurDp > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(blurDp)
                } else Modifier
            )
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 5.dp, horizontal = 4.dp)
    )
}

/**
 * Floating quiet frosted pill button shown whenever the user manually scrolls lyrics.
 */
@Composable
fun FloatingSyncPill(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.72f)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.88f),
        modifier = modifier
    ) {
        BlurGlassSurface(
            cornerRadius = 99.dp,
            blurRadius = 28.dp,
            tintColor = Color(0xFF141422),
            tintAlpha = 0.86f,
            borderTopAlpha = 0.36f,
            borderBottomAlpha = 0.16f,
            borderWidth = 0.75.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .height(48.dp)
                .clickable(onClick = onClick)
                .testTag("lyrics_sync_floating_btn")
        ) {
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = "Re-sync lyrics",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Sync",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * In-window animated Share Lyric Card modal preview opened on long-press of any lyric line.
 * Avoids detached Dialog windows to prevent window-insets flicker.
 */
@Composable
fun ShareLyricCardOverlay(
    track: Track,
    lyricText: String?,
    onDismiss: () -> Unit
) {
    val palette = LocalRetroPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember(lyricText) { mutableStateOf(false) }

    if (lyricText != null) {
        BackHandler(onBack = onDismiss)
    }

    AnimatedVisibility(
        visible = lyricText != null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06060C).copy(alpha = 0.86f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (lyricText != null) {
                AnimatedVisibility(
                    visible = true,
                    enter = scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.78f)) + fadeIn(),
                    exit = scaleOut(targetScale = 0.92f) + fadeOut()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .widthIn(max = 380.dp)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        // Top bar with label & close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Share Lyric Card",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("share_lyric_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close preview",
                                    tint = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        // Flagship Shareable Card (24.dp outer / 16.dp inner artwork / 0.5.dp border)
                        val cardShape = RoundedCornerShape(24.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            palette.cardSurface.copy(alpha = 0.96f),
                                            Color(0xFF0E0E16)
                                        )
                                    )
                                )
                                .border(0.5.dp, Color.White.copy(alpha = 0.18f), cardShape)
                                .padding(20.dp)
                                .testTag("share_lyric_card_preview")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                // Track header
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AlbumArtwork(
                                        url = track.artworkUrl,
                                        contentDescription = track.title,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.displayArtist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.68f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Highlighted lyric quote
                                Text(
                                    text = "“${capitalizeFirstLetter(lyricText)}”",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 23.sp,
                                        lineHeight = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                        shadow = Shadow(
                                            color = palette.accent.copy(alpha = 0.45f),
                                            blurRadius = 14f
                                        )
                                    ),
                                    color = Color.White
                                )

                                // Minimal Dorian footer with custom bass clef logo
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    androidx.compose.foundation.Image(
                                        painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.ic_dorian_logo),
                                        contentDescription = "Dorian logo",
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    )
                                    Text(
                                        text = "DORIAN",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.6.sp
                                        ),
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }

                        // Copy & Share Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString("“$lyricText” — ${track.title} by ${track.displayArtist}")
                                    )
                                    copied = true
                                },
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_lyric_copy_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy lyric",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (copied) "Copied" else "Copy",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "“$lyricText”\n— ${track.title} · ${track.displayArtist}\nvia Dorian"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share lyric"))
                                },
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF0A0A10)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_lyric_send_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share lyric",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Share",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
