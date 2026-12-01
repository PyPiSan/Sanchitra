package com.pypisan.sanchitra.presentation.screens.common

import android.view.KeyEvent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pypisan.sanchitra.presentation.common.Loading
import android.webkit.WebViewClient

@Composable
fun TvWebViewDialog(
    url: String,
    title: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(0.9f),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header bar with Title & Close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Button(onClick = onDismiss) {
                        Text("Close")
                    }
                }

                var isLoading by remember { mutableStateOf(true) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            WebView(context).apply {
                                isFocusable = true
                                isFocusableInTouchMode = true

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                                        isLoading = false
                                        view?.requestFocus() // Give WebView focus so D-Pad scrolls immediately
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUrl = request?.url?.toString().orEmpty()
                                        // Only allow staying on your own domain; block mailto: / external sites
                                        return !targetUrl.startsWith("https://sanchitra.pypisan.com")
                                    }
                                }

                                // Enable smooth D-Pad remote scrolling
                                setOnKeyListener { view, keyCode, event ->
                                    if (event.action == KeyEvent.ACTION_DOWN) {
                                        when (keyCode) {
                                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                                if (view.canScrollVertically(1)) {
                                                    view.scrollBy(0, 150)
                                                }
                                                true
                                            }
                                            KeyEvent.KEYCODE_DPAD_UP -> {
                                                if (view.canScrollVertically(-1)) {
                                                    view.scrollBy(0, -150)
                                                    true
                                                } else {
                                                    false // At top: allow focus to move up to "Close" button
                                                }
                                            }
                                            KeyEvent.KEYCODE_BACK -> {
                                                onDismiss()
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }

                                loadUrl(url)
                            }
                        }
                    )

                    if (isLoading) {
                        Loading()
                    }
                }
            }
        }
    }
}