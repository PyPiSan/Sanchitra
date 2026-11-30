package com.pypisan.sanchitra.presentation.screens.mediamanager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypisan.sanchitra.presentation.common.Loading
import com.pypisan.sanchitra.presentation.screens.common.TvGlassDialog
import com.pypisan.sanchitra.presentation.screens.common.TvTextField

@Composable
fun ImportUrlDialog(
    showDialog: Boolean = true,
    isLoading: Boolean = false,
    serverError: String? = null,
    successMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    val defaultURLPrefix = "https://"
    val duplicateSchemaRegex = Regex("^https?://(?=https?://)", RegexOption.IGNORE_CASE)

    var url by remember { mutableStateOf(defaultURLPrefix) }

    // Clear old inputs whenever the dialog is closed
    LaunchedEffect(showDialog) {
        if (!showDialog) {
            name = ""
            url = defaultURLPrefix
            validationError = null
        }
    }

//    val trimmedUrl = url.trim()
//    if (trimmedUrl.isBlank() ||
//        trimmedUrl.equals("https://", ignoreCase = true) ||
//        trimmedUrl.equals("http://", ignoreCase = true)
//    ) {
//        validationError = "Please enter a playlist or media URL."
//    } else if (name.isBlank()) {
//        validationError = "Please enter a name for the source."
//    } else {
//        validationError = null
//        onConfirm(name.trim(), trimmedUrl)
//    }

    val isSuccess = !successMessage.isNullOrBlank()
    val displayedError = if (isLoading || isSuccess) null else (validationError ?: serverError)

    TvGlassDialog(
        showDialog = showDialog,
        title = "Import IPTV Channels from URL",
        confirmText = when {
            isLoading -> "Importing..."
            isSuccess -> "Done"
            else -> "Import"
        },
        isLoading = isLoading,
        onDismiss = { if (!isLoading) onDismiss() },
        onConfirm = {
            if (!isLoading && !isSuccess) {
                if (url.isBlank()) {
                    validationError = "Please enter a playlist or media URL."
                } else if (name.isBlank()) {
                    validationError = "Please enter a name for the source."
                } else {
                    validationError = null
                    onConfirm(name.trim(), url.trim())
                }
            }
        }
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // Form fields (dimmed while loading so dialog size stays stable)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (isLoading) 0.18f else 1f }
            ) {
                TvTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = "Playlist / Source Name",
                    placeholder = "My Channels",
                    enabled = !isLoading && !isSuccess,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                )
                Spacer(modifier = Modifier.height(14.dp))
                TvTextField(
                    value = url,
                    onValueChange = { newValue ->
                        url = newValue.replaceFirst(duplicateSchemaRegex, "")
                        validationError = null
                    },
                    label = "Web URL (M3U / M3U8 / JSON)",
                    placeholder = "https://sanchitra.pypisan.com/playlist.json",
                    enabled = !isLoading && !isSuccess,
                    imeAction = ImeAction.Done,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                )

                // Error Message
                displayedError?.let {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = it,
                        color = Color(0xFFFF6B6B),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (isSuccess) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF22C55E).copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = Color(0xFF4ADE80).copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Import successful",
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = successMessage,
                        color = Color(0xFF86EFAC),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            // Circular Loader while importing
            if (isLoading) {
                Loading()
            }
        }
    }
}
