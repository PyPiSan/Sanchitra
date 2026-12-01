package com.pypisan.sanchitra.presentation.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pypisan.sanchitra.data.entities.TrendingChannel
import com.pypisan.sanchitra.utils.Padding


// Organic Amorphous Glass Frame Shape
private val AmorphousGlassShape = RoundedCornerShape(
    topStart = 22.dp,
    topEnd = 10.dp,
    bottomEnd = 26.dp,
    bottomStart = 14.dp
)

// Inner Image Clip Shape (Matching amorphous contours)
private val AmorphousImageShape = RoundedCornerShape(
    topStart = 12.dp,
    topEnd = 8.dp,
    bottomEnd = 18.dp,
    bottomStart = 8.dp
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun FeaturedGlassHomeCarousel(
    modifier: Modifier = Modifier,
    channels: List<TrendingChannel>,
    padding: Padding,
    goToTVPlayer: (id: Int) -> Unit,
    isActive: Boolean = false,
    nextFocusDown: FocusRequester? = null,
    onCarouselFocused: () -> Unit = {}
) {
    if (channels.isEmpty()) return

    var activeIndex by rememberSaveable { mutableIntStateOf(0) }
    var isStackFocused by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val latestIsActive by rememberUpdatedState(isActive)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && latestIsActive) {
                try {
                    focusRequester.requestFocus()
                } catch (e: Exception) {
                    // Ignore gracefully
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val density = LocalDensity.current
    val isLastCard = activeIndex == channels.size - 1

    val cardSpringSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )

    // Dynamic Sizing: On non-last cards, use 96% width & 97% height so Card 2 can peek right and up.
    // On the last card, dynamically expand to 100% full width and 100% full height!
    val targetWidthFraction = if (isLastCard) 1.0f else 0.96f
    val targetHeightFraction = if (isLastCard) 1.0f else 0.97f

    val widthFraction by animateFloatAsState(
        targetValue = targetWidthFraction,
        animationSpec = cardSpringSpec,
        label = "WidthFraction"
    )

    val heightFraction by animateFloatAsState(
        targetValue = targetHeightFraction,
        animationSpec = cardSpringSpec,
        label = "HeightFraction"
    )

    Box(
        modifier = modifier
            .padding(
                start = padding.start,
                end = padding.start,
                top = padding.top
            )
            .focusProperties {
                nextFocusDown?.let { down = it }
            }
            .onFocusChanged { state ->
                val focused = state.isFocused || state.hasFocus
                isStackFocused = focused
                if (focused) {
                    onCarouselFocused()
                }
            }
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            if (activeIndex > 0) {
                                activeIndex--
                                true
                            } else false
                        }

                        Key.DirectionRight -> {
                            if (activeIndex < channels.size - 1) {
                                activeIndex++
                                true
                            } else false
                        }

                        Key.DirectionCenter, Key.Enter -> {
                            goToTVPlayer(channels[activeIndex].id)
                            true
                        }

                        else -> false
                    }
                } else false
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterStart
        ) {
            val visibleCount = 3
            for (i in (activeIndex + visibleCount - 1) downTo activeIndex) {
                if (i in channels.indices) {
                    val stackOffset = i - activeIndex

                    // Card peeks right (width), NO vertical translation
                    val translateXPx = with(density) { (stackOffset * 42).dp.toPx() }

                    val isFocusedCard = isStackFocused && stackOffset == 0

                    val translateX by animateFloatAsState(
                        targetValue = translateXPx,
                        animationSpec = cardSpringSpec,
                        label = "TranslateX"
                    )

                    // Width stays mostly full (or slightly reduced)
                    val targetScaleX = (1f - (stackOffset * 0.02f)) * (if (isFocusedCard) 1.02f else 1f)

                    // Height is reduced (e.g., 12% per offset: 100% -> 88% -> 76%)
                    val targetScaleY = (1f - (stackOffset * 0.12f)) * (if (isFocusedCard) 1.02f else 1f)

                    val scaleX by animateFloatAsState(
                        targetValue = targetScaleX,
                        animationSpec = cardSpringSpec,
                        label = "ScaleX"
                    )
                    val scaleY by animateFloatAsState(
                        targetValue = targetScaleY,
                        animationSpec = cardSpringSpec,
                        label = "ScaleY"
                    )

                    val cardAlpha by animateFloatAsState(
                        targetValue = if (stackOffset == 0) 1f else 0.8f,
                        animationSpec = cardSpringSpec,
                        label = "Alpha"
                    )

                    GlassStackCard(
                        channel = channels[i],
                        isFocused = isFocusedCard,
                        itemCount = channels.size,
                        activeIndex = activeIndex,
                        showIndicator = stackOffset == 0,
                        modifier = Modifier
                            .fillMaxHeight(heightFraction)
                            .fillMaxWidth(widthFraction)
                            .zIndex((channels.size - stackOffset).toFloat())
                            .graphicsLayer {
                                this.scaleX = scaleX
                                this.scaleY = scaleY
                                this.translationX = translateX
                                this.translationY = 0f // No vertical shift -> stays centered vertically
                                this.alpha = cardAlpha

                                // Center origin shrinks height symmetrically from TOP AND BOTTOM
                                this.transformOrigin = TransformOrigin(0.5f, 0.5f)
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassStackCard(
    channel: TrendingChannel,
    isFocused: Boolean,
    itemCount: Int,
    activeIndex: Int,
    showIndicator: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasValidUrl = !channel.bannerUrl.isNullOrBlank()
    var isImageLoaded by remember(channel.bannerUrl) { mutableStateOf(false) }
    var isImageError by remember(channel.bannerUrl) { mutableStateOf(false) }

    Box(modifier = modifier) {
        // Outer Amorphous Frosted Glass Frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(AmorphousGlassShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.80f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(1000f, 1000f)
                    )
                )
                .border(
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.6f),
                                Color.White.copy(alpha = 0.15f)
                            )
                        )
                    ),
                    shape = AmorphousGlassShape
                )
        ) {
            // Inner Artwork Container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .clip(AmorphousImageShape)
                    .background(Color(0xFF12131A))
            ) {
                // 1. Beautiful Generative Fallback (shown when URL is empty, loading, or failed)
                AnimatedVisibility(
                    visible = !hasValidUrl || isImageError || !isImageLoaded,
                    exit = fadeOut(animationSpec = tween(350))
                ) {
                    ChannelArtFallback(
                        channelName = channel.name,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 2. Real Banner Image (only loaded if URL is present)
                if (hasValidUrl && !isImageError) {
                    AsyncImage(
                        model = remember(channel.bannerUrl) {
                            ImageRequest.Builder(context)
                                .data(channel.bannerUrl)
                                .crossfade(300)
                                .build()
                        },
                        contentDescription = channel.name,
                        onSuccess = { isImageLoaded = true },
                        onError = { isImageError = true },
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop // Crop/FillWidth depending on your aspect ratio
                    )
                }

                // 3. Dark Bottom Scrim for Text Contrast (applied over both real image & fallback)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.25f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.88f)
                            )
                        )
                )
            }

            // Text & Action Overlay Details
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.displayMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.95f),
                                offset = Offset(x = 2f, y = 4f),
                                blurRadius = 6f
                            )
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = channel.description?.takeIf { it.isNotBlank() } ?: channel.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.95f),
                                offset = Offset(x = 2f, y = 4f),
                                blurRadius = 6f
                            )
                        ),
                        maxLines = 2,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    AnimatedVisibility(
                        visible = isFocused,
                        modifier = Modifier.padding(top = 14.dp)
                    ) {
                        WatchNowButton()
                    }
                }

                if (showIndicator) {
                    GlassDotIndicator(
                        itemCount = itemCount,
                        activeIndex = activeIndex,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            }
        }

        // Bold Electric Focus Outline
        if (isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(999f)
                    .clip(AmorphousGlassShape)
                    .border(
                        width = 3.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White,
                                Color(0xFFB2EBF2),
                                Color.White.copy(alpha = 0.9f)
                            )
                        ),
                        shape = AmorphousGlassShape
                    )
            )
        }
    }
}

@Composable
private fun GlassDotIndicator(
    itemCount: Int,
    activeIndex: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.5f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val maxVisibleDots = 8
            val displayCount = itemCount.coerceAtMost(maxVisibleDots)

            repeat(displayCount) { index ->
                val isSelected = if (itemCount <= maxVisibleDots) {
                    index == activeIndex
                } else {
                    index == (activeIndex * maxVisibleDots / itemCount)
                }

                val width by animateFloatAsState(
                    targetValue = if (isSelected) 16f else 6f,
                    label = "DotWidth"
                )
                Box(
                    modifier = Modifier
                        .height(5.dp)
                        .width(width.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (isSelected) Color.White
                            else Color.White.copy(alpha = 0.35f)
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WatchNowButton() {
    Button(
        onClick =  {},
        enabled = true,
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(8.dp)),
        colors = ButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.onSurface,
            focusedContentColor = MaterialTheme.colorScheme.surface
        ),
        scale = ButtonDefaults.scale(
            scale = 1f,
            focusedScale = 1.05f
        ),
        glow = ButtonDefaults.glow(
            focusedGlow = Glow(
                elevationColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                elevation = 12.dp // Corrected property
            )
        )
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize)
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = "Watch Now",
            style = MaterialTheme.typography.titleSmall
        )
    }
}


private data class FallbackPalette(
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val badgeAccent: Color
)

private val FallbackPalettes = listOf(
    FallbackPalette(Color(0xFF00E5FF), Color(0xFF3D5AFE), Color(0xFFB2EBF2)), // Electric Cyan & Indigo
    FallbackPalette(Color(0xFFFF6E40), Color(0xFF7C4DFF), Color(0xFFFFCCBC)), // Sunset Coral & Violet
    FallbackPalette(Color(0xFF00E676), Color(0xFF0091EA), Color(0xFFB9F6CA)), // Aurora Emerald & Blue
    FallbackPalette(Color(0xFFFF4081), Color(0xFF651FFF), Color(0xFFFF80AB)), // Neon Rose & Plum
    FallbackPalette(Color(0xFFFFAB40), Color(0xFFD50000), Color(0xFFFFE0B2)), // Cinema Amber & Crimson
    FallbackPalette(Color(0xFF40C4FF), Color(0xFF536DFE), Color(0xFF80D8FF))  // Ice Blue & Royal Slate
)


@Composable
private fun ChannelArtFallback(
    channelName: String,
    modifier: Modifier = Modifier
) {
    val palette = remember(channelName) {
        val index = kotlin.math.abs(channelName.hashCode()) % FallbackPalettes.size
        FallbackPalettes[index]
    }
    val initials = remember(channelName) { extractChannelInitials(channelName) }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1A1C28),
                    Color(0xFF0E0F16)
                )
            )
        )
    ) {
        // 1. Aurora Glow Orbs & Subtle Concentric Broadcast Rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right primary glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryGlow.copy(alpha = 0.34f),
                        palette.primaryGlow.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.80f, size.height * 0.25f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.80f, size.height * 0.25f)
            )

            // Mid-left secondary glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondaryGlow.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.45f),
                    radius = size.maxDimension * 0.50f
                ),
                radius = size.maxDimension * 0.50f,
                center = Offset(size.width * 0.22f, size.height * 0.45f)
            )

            // Subtle concentric broadcast rings around the top-right emblem
            val ringCenter = Offset(size.width * 0.82f, size.height * 0.34f)
            listOf(0.18f, 0.28f, 0.38f).forEachIndexed { i, factor ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f - (i * 0.015f)),
                    radius = size.minDimension * factor,
                    center = ringCenter,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        // 2. Giant Subtle Editorial Watermark Typography across the upper background
        Text(
            text = channelName.uppercase(),
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 92.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 6.sp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.07f),
                        palette.badgeAccent.copy(alpha = 0.03f),
                        Color.Transparent
                    )
                )
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 16.dp)
        )

        // 3. Frosted Glass Monogram Emblem (Top-Right focal point)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 28.dp, end = 36.dp)
                .size(104.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            palette.primaryGlow.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.35f)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.badgeAccent.copy(alpha = 0.70f),
                            Color.White.copy(alpha = 0.15f)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White,
                            palette.badgeAccent
                        )
                    ),
                    shadow = Shadow(
                        color = palette.primaryGlow.copy(alpha = 0.55f),
                        offset = Offset(0f, 4f),
                        blurRadius = 16f
                    )
                )
            )
        }
    }
}

private fun extractChannelInitials(name: String): String {
    val words = name.trim()
        .split(Regex("[\\s\\-_|:]+"))
        .map { it.filter { ch -> ch.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }

    return when {
        words.isEmpty() -> "TV"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> "${words[0].first()}${words[1].first()}".uppercase()
    }
}
