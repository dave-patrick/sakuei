package com.atomic22.sakuei

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat

/**
 * Lightweight Android companion app for Sakuei Studio.
 * Connects to a desktop/server Sakuei instance (`sakuei serve --host 0.0.0.0 --port 7842`)
 * over LAN or Tailscale, preserving Quantos charcoal chrome and native file uploads.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        filePathCallback?.onReceiveValue(uris)
        filePathCallback = null
    }

    private fun prefs() = getSharedPreferences("sakuei_prefs", Context.MODE_PRIVATE)

    private fun serverUrl(): String {
        return prefs().getString("server_url", DEFAULT_SERVER_URL) ?: DEFAULT_SERVER_URL
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Quantos charcoal system chrome (#252628)
        val chromeBg = Color.parseColor("#252628")
        window.statusBarColor = chromeBg
        window.navigationBarColor = chromeBg
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#2a2b2d"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Minimal host switcher strip (tap to configure desktop LAN/Tailscale URL)
        val hostBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(chromeBg)
            setPadding(32, 14, 32, 14)
        }
        val titleView = TextView(this).apply {
            text = "SAKUEI HOST"
            setTextColor(Color.parseColor("#8b9bb2"))
            textSize = 11f
            letterSpacing = 0.09f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val switchBtn = TextView(this).apply {
            text = "CHANGE SERVER"
            setTextColor(Color.parseColor("#78b6ff"))
            textSize = 11f
            letterSpacing = 0.08f
            setPadding(24, 8, 8, 8)
            setOnClickListener { showHostDialog() }
        }
        hostBar.addView(titleView)
        hostBar.addView(switchBtn)

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#2a2b2d"))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = true
                cacheMode = WebSettings.LOAD_DEFAULT
                userAgentString = "$userAgentString SakueiAndroid/0.3.1"
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val host = Uri.parse(serverUrl()).host
                    return if (uri.host == host) {
                        false
                    } else {
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                        true
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = filePathCallback
                    val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    return try {
                        fileChooserLauncher.launch(intent)
                        true
                    } catch (_: Exception) {
                        this@MainActivity.filePathCallback?.onReceiveValue(null)
                        this@MainActivity.filePathCallback = null
                        false
                    }
                }
            }
        }

        val webContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            addView(webView)
        }

        root.addView(hostBar)
        root.addView(webContainer)
        setContentView(root)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })

        webView.loadUrl(serverUrl())
    }

    private fun showHostDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setText(serverUrl())
            hint = "http://192.168.1.50:7842"
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("Sakuei Studio Server URL")
            .setMessage("Enter your desktop or Tailscale Sakuei URL (run: sakuei serve --host 0.0.0.0 --port 7842)")
            .setView(input)
            .setPositiveButton("Connect") { _, _ ->
                val url = normalizeServerUrl(input.text.toString())
                prefs().edit().putString("server_url", url).apply()
                webView.loadUrl(url)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    companion object {
        // Default points to Android Emulator host loopback; tap "CHANGE SERVER" for LAN/Tailscale IP.
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:7842"

        internal fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return DEFAULT_SERVER_URL
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
        }
    }
}
