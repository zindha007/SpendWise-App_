package com.example.spendwise

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import java.io.File

class MainActivity : AppCompatActivity() {

    private companion object {
        const val DOMAIN = "appassets.androidplatform.net"
        const val REQ_FILE_CHOOSER = 1001
    }

    private lateinit var webView: WebView
    private lateinit var assetLoader: WebViewAssetLoader
    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private var cameraOutputUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFFF1F5F9.toInt())
            overScrollMode = View.OVER_SCROLL_NEVER

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(false)
                allowFileAccess = false
                allowContentAccess = true
            }
        }

        setContentView(webView)
        webView.webViewClient = Client()
        webView.webChromeClient = Chrome()
        webView.loadUrl("https://$DOMAIN/assets/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                webView.evaluateJavascript("(window.__swBack ? window.__swBack() : 'exit')") { raw ->
                    if (raw?.trim()?.trim('"') == "handled") return@evaluateJavascript
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private inner class Client : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest
        ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest
        ): Boolean {
            val url = request.url
            if (url.host == DOMAIN) return false
            return try {
                startActivity(Intent(Intent.ACTION_VIEW, url)); true
            } catch (_: ActivityNotFoundException) { true }
        }
    }

    private inner class Chrome : WebChromeClient() {
        override fun onShowFileChooser(
            webView: WebView?,
            filePathCallback: ValueCallback<Array<Uri>>?,
            fileChooserParams: FileChooserParams?
        ): Boolean {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = filePathCallback

            val contentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }

            val chooser = Intent.createChooser(contentIntent, "Select photo")
            buildCameraIntent()?.let {
                chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(it))
            }

            return try {
                startActivityForResult(chooser, REQ_FILE_CHOOSER)
                true
            } catch (_: ActivityNotFoundException) {
                pendingFileCallback = null
                false
            }
        }
    }

    private fun buildCameraIntent(): Intent? = try {
        val dir = File(cacheDir, "bills").apply { mkdirs() }
        val photo = File.createTempFile("capture_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", photo)
        cameraOutputUri = uri
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } catch (_: Exception) {
        null
    }

    @Deprecated("Uses legacy result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_FILE_CHOOSER) return
        val cb = pendingFileCallback ?: return
        pendingFileCallback = null

        var results: Array<Uri>? = null
        if (resultCode == Activity.RESULT_OK) {
            results = when {
                data?.clipData != null ->
                    Array(data.clipData!!.itemCount) { data.clipData!!.getItemAt(it).uri }
                data?.data != null -> arrayOf(data.data!!)
                cameraOutputUri != null -> arrayOf(cameraOutputUri!!)
                else -> null
            }
        }
        cb.onReceiveValue(results)
        cameraOutputUri = null
    }
}
