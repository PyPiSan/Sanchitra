package com.pypisan.sanchitra.presentation.screens.auth

import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.pypisan.sanchitra.R
import com.pypisan.sanchitra.data.util.StringConstants.API.UIURL
import com.pypisan.sanchitra.data.util.GenerateQR
import com.pypisan.sanchitra.data.util.StringConstants


@OptIn(UnstableApi::class)
@Composable
fun QRLoginScreen(
    loginURL: String,
    loginCode: String,
    backgroundUrl: String,
    onContinueWithoutLogin: () -> Unit
) {
    // Generate QR
    var isVideoReady by remember { mutableStateOf(false) }

    // Setup ExoPlayer
    val player = loopPlayer(
        videoUrl = backgroundUrl
    )
    player.setPlaybackSpeed(0.9f)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    isVideoReady = true
                }
            }
        }
        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
        }
    }

    // Release player when composable leaves
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 🔹 Placeholder (shown first)
        if (!isVideoReady) {
            AsyncImage(
                model = StringConstants.API.QR_IMAGE,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
        }

        // Background Video
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    this.player = player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isVideoReady) 1f else 0f)
        )

        // Dark overlay for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Main Layout
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(60.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {

            // LEFT: QR Section
//            Column(
//                verticalArrangement = Arrangement.Bottom
//            ) {
//                GenerateQR(
//                    text = loginURL,
//                    logoRes = R.mipmap.ic_channel_foreground
//                )
//                Spacer(modifier = Modifier.height(16.dp))
//                Text(
//                    text = "Scan to login",
//                    fontSize = 20.sp,
//                    fontWeight = FontWeight.Medium,
//                    color = Color.White
//                )
//            }

            // RIGHT: Instructions + Code
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Bottom
            ) {

//                Text(
//                    text = "Sign in to your account",
//                    color = Color.White,
//                    fontSize = 30.sp,
//                    fontWeight = FontWeight.Bold
//                )
//
//                Spacer(modifier = Modifier.height(16.dp))
//
//                Text(
//                    text = "Go to $UIURL and enter the code below",
//                    color = Color.White.copy(alpha = 0.8f),
//                    fontSize = 18.sp
//                )
//
//                Spacer(modifier = Modifier.height(20.dp))
//
//                Text(
//                    text = loginCode,
//                    fontSize = 46.sp,
//                    fontWeight = FontWeight.Bold,
//                    letterSpacing = 6.sp,
//                    style = TextStyle(
//                        brush = Brush.linearGradient(
//                            colors = listOf(
//                                Color(0xFFFFE082), // gold
//                                Color(0xFFFF5722), // red-orange
//                                Color(0xFFB71C1C)  // deep red
//                            )
//                        )
//                    )
//                )

                GlossyContinueButton(
                    onClick = { onContinueWithoutLogin() }
                )
            }
        }
    }
}


@Composable
fun GlossyContinueButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        label = "glossyBtnScale"
    )

    // Automatically focus this button as soon as the screen enters composition
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .focusRequester(focusRequester)
            // Prevent D-pad arrows from moving focus away since it's the only button
            .focusProperties {
                up = FocusRequester.Cancel
                down = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
            .onFocusChanged { isFocused = it.isFocused }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(50), // Pill shape (use 14.dp to match your cards)
        color = Color.Transparent,
        contentColor = Color.Red,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isFocused) 0.90f else 0.45f), // Bright top rim
                    Color.White.copy(alpha = if (isFocused) 0.22f else 0.12f),
                    Color.White.copy(alpha = if (isFocused) 0.55f else 0.25f)  // Subtle bottom catchlight
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                // 1. Smoked glass base
                .background(Color(0xFF1A1A24).copy(alpha = if (isFocused) 0.75f else 0.55f))
                // 2. 4-stop glossy horizon reflection (gives the shiny glass look)
                .background(
                    brush = Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = if (isFocused) 0.36f else 0.22f),
                        0.48f to Color.White.copy(alpha = if (isFocused) 0.14f else 0.08f),
                        0.50f to Color.White.copy(alpha = 0.03f), // Glossy reflection break
                        1.00f to Color.White.copy(alpha = if (isFocused) 0.14f else 0.06f)
                    )
                )
                .padding(horizontal = 36.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Continue Without Login",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}