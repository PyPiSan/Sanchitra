package com.pypisan.sanchitra.presentation.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypisan.sanchitra.data.util.StringConstants.Composable.Placeholders.EmptyScreen
import com.pypisan.sanchitra.utils.Gray300

@Composable
fun EmptyStateView(
    modifier: Modifier = Modifier,
    message: String = EmptyScreen,
    isFocusable: Boolean = false,
    focusColor: Color = Gray300, // TV app accent color
    onAddClick: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocusedState by interactionSource.collectIsFocusedAsState()
    val isPressedState by interactionSource.collectIsPressedAsState()

    val isFocused = isFocusable && isFocusedState
    val isPressed = isFocusable && isPressedState

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.95f
            isFocused -> 1.08f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 350f),
        label = "tvCardScale"
    )

    val outerBgTop by animateColorAsState(
        targetValue = if (isFocused) focusColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(220), label = "outerBgTop"
    )
    val outerBgBottom by animateColorAsState(
        targetValue = if (isFocused) focusColor.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.04f),
        animationSpec = tween(220), label = "outerBgBottom"
    )
    val outerBorderColor by animateColorAsState(
        targetValue = if (isFocused) focusColor else Color.White.copy(alpha = 0.28f),
        animationSpec = tween(220), label = "outerBorderColor"
    )
    val outerBorderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.5.dp else 1.dp,
        animationSpec = tween(220), label = "outerBorderWidth"
    )

    val innerBgTop by animateColorAsState(
        targetValue = if (isFocused) focusColor else Color.White.copy(alpha = 0.20f),
        animationSpec = tween(220), label = "innerBgTop"
    )
    val innerBgBottom by animateColorAsState(
        targetValue = if (isFocused) focusColor.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(220), label = "innerBgBottom"
    )
    val innerBorderColor by animateColorAsState(
        targetValue = if (isFocused) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.38f),
        animationSpec = tween(220), label = "innerBorderColor"
    )
    val glowColor by animateColorAsState(
        targetValue = if (isFocused) focusColor.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(250), label = "ambientGlow"
    )
    val textColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.75f),
        animationSpec = tween(220), label = "messageTextColor"
    )

    val outerShape = RoundedCornerShape(28.dp)
    val innerShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 64.dp),
        // ADAPTIVE FIX: BiasAlignment smoothly centers it on ANY screen,
        // with -0.15f lifting it slightly up so it's optically perfectly balanced.
        contentAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = -0.15f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Layer 1: Outer Frosted Glass Card (16:9 Rectangle)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .drawBehind {
                        // Stretches the glow into a wide oval that matches the 16:9 rectangle
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                            ),
                            // Make the glow 30% wider and 50% taller than the card itself
                            size = androidx.compose.ui.geometry.Size(size.width * 1.3f, size.height * 1.5f),
                            // Center the glow behind the card
                            topLeft = androidx.compose.ui.geometry.Offset(-size.width * 0.15f, -size.height * 0.25f)
                        )
                    }
                    .width(320.dp)
                    .height(180.dp)
                    .clip(outerShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(outerBgTop, outerBgBottom)
                        )
                    )
                    .border(
                        width = outerBorderWidth,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                outerBorderColor,
                                if (isFocused) focusColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f)
                            )
                        ),
                        shape = outerShape
                    )
                    .then(
                        if (isFocusable) {
                            Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = onAddClick
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                // Layer 2: Inner Elevated Glass Card
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(innerShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(innerBgTop, innerBgBottom)
                            )
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    innerBorderColor,
                                    Color.White.copy(alpha = 0.10f)
                                )
                            ),
                            shape = innerShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add media",
                        tint = Color.White,
                        modifier = Modifier.size(128.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp)) // Nice, tight spacing between card and text

            // TV-sized message below the card
            Text(
                text = message,
                color = textColor,
                fontSize = 22.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 520.dp)
            )
        }
    }
}