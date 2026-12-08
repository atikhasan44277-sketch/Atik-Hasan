package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.TtsCatalog

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortalScreen(
  targetUrl: String,
  reloadNonce: Int,
  onReturnToExplore: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var loadProgress by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(true) }
  var hasError by remember { mutableStateOf(false) }
  var canGoBack by remember { mutableStateOf(false) }
  var canGoForward by remember { mutableStateOf(false) }
  var currentTitle by remember { mutableStateOf("www.ttsksa.com") }

  BackHandler(enabled = canGoBack) {
    webViewRef?.goBack()
  }

  DisposableEffect(Unit) {
    onDispose {
      webViewRef?.stopLoading()
      webViewRef?.destroy()
      webViewRef = null
    }
  }

  LaunchedEffect(targetUrl, reloadNonce) {
    webViewRef?.let { wv ->
      hasError = false
      if (wv.url != targetUrl) {
        wv.loadUrl(targetUrl)
      } else if (reloadNonce > 0) {
        wv.reload()
      }
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      tonalElevation = 1.dp,
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          IconButton(
            onClick = { webViewRef?.goBack() },
            enabled = canGoBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          IconButton(
            onClick = { webViewRef?.goForward() },
            enabled = canGoForward,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_forward_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
          }

          Surface(
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = MaterialTheme.shapes.small,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "HTTPS",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = currentTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          IconButton(
            onClick = {
              hasError = false
              webViewRef?.reload()
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_reload_button"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Reload")
          }

          IconButton(
            onClick = {
              val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webViewRef?.url ?: targetUrl))
              runCatching { context.startActivity(intent) }
            },
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("portal_external_browser_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = stringResource(R.string.action_open_browser),
            )
          }
        }

        if (isLoading && loadProgress < 100) {
          LinearProgressIndicator(
            progress = { loadProgress / 100f },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    Box(modifier = Modifier.fillMaxSize()) {
      AndroidView(
        modifier = Modifier.fillMaxSize().testTag("portal_webview"),
        factory = { ctx ->
          WebView(ctx).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.allowContentAccess = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false

            webChromeClient =
              object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                  loadProgress = newProgress
                  isLoading = newProgress < 100
                }
              }

            webViewClient =
              object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                  hasError = false
                  isLoading = true
                  url?.let {
                    currentTitle = Uri.parse(it).host ?: TtsCatalog.WEBSITE_URL
                  }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                  isLoading = false
                  canGoBack = view?.canGoBack() == true
                  canGoForward = view?.canGoForward() == true
                  url?.let {
                    currentTitle = Uri.parse(it).host ?: "www.ttsksa.com"
                  }
                }

                override fun onReceivedSslError(
                  view: WebView?,
                  handler: SslErrorHandler?,
                  error: SslError?,
                ) {
                  handler?.cancel()
                  hasError = true
                  isLoading = false
                }

                override fun onReceivedError(
                  view: WebView?,
                  request: WebResourceRequest?,
                  error: WebResourceError?,
                ) {
                  if (request?.isForMainFrame == true) {
                    hasError = true
                    isLoading = false
                  }
                }

                override fun shouldOverrideUrlLoading(
                  view: WebView?,
                  request: WebResourceRequest?,
                ): Boolean {
                  val uri = request?.url ?: return false
                  val scheme = uri.scheme?.lowercase() ?: return false
                  if (scheme == "http" || scheme == "https") {
                    return false
                  }
                  if (scheme in setOf("tel", "mailto", "whatsapp")) {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                  }
                  return true
                }
              }

            loadUrl(targetUrl)
            webViewRef = this
          }
        },
        update = { wv -> webViewRef = wv },
      )

      if (hasError) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.CloudOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.size(14.dp))
            Text(
              text = stringResource(R.string.portal_offline_title),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.size(8.dp))
            Text(
              text = stringResource(R.string.portal_offline_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = {
                  hasError = false
                  webViewRef?.loadUrl(targetUrl)
                },
                modifier = Modifier.testTag("portal_retry_button"),
              ) {
                Text(stringResource(R.string.action_retry))
              }
              OutlinedButton(
                onClick = onReturnToExplore,
                modifier = Modifier.testTag("portal_back_services_button"),
              ) {
                Text("Explore Offline")
              }
            }
          }
        }
      }
    }
  }
}
