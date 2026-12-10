package com.pypisan.sanchitra.presentation.screens.auth

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GlossyContinueButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "glossyBtnScale"
    )

    val shape = RoundedCornerShape(50)

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // Outer glow ring when focused (10-foot TV readability)
            .then(
                if (isFocused) {
                    Modifier.border(
                        width = 3.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(if (isFocused) 3.dp else 0.dp)
            .clip(shape)
            // Keep focus modifiers right before clickable()
            .focusRequester(focusRequester)
            .focusProperties {
                up = FocusRequester.Cancel
                down = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Prevents Material scrim from washing out the gloss
                onClick = onClick
            )
            // 1. Frosted / smoked glass base with diagonal depth
            .background(
                brush = Brush.linearGradient(
                    colors = if (isFocused) {
                        listOf(
                            Color(0xFF3A3A4A).copy(alpha = 0.88f),
                            Color(0xFF1F1F29).copy(alpha = 0.92f)
                        )
                    } else {
                        listOf(
                            Color(0xFF282834).copy(alpha = 0.70f),
                            Color(0xFF14141C).copy(alpha = 0.75f)
                        )
                    }
                )
            )
            // 2. Crisp glass specular highlight (sharp top shine, clean bottom reflection)
            .background(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = if (isFocused) 0.42f else 0.24f),
                    0.45f to Color.White.copy(alpha = if (isFocused) 0.12f else 0.06f),
                    0.50f to Color.Transparent,
                    0.85f to Color.Transparent,
                    1.00f to Color.White.copy(alpha = if (isFocused) 0.16f else 0.08f)
                )
            )
            // 3. Diagonal metallic/glass rim border
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isFocused) 0.95f else 0.50f),
                        Color.White.copy(alpha = if (isFocused) 0.25f else 0.12f),
                        Color.White.copy(alpha = if (isFocused) 0.65f else 0.30f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = 32.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Continue Without Login",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.82f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = if (isFocused) Color.White else Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}