package com.atomic22.sakuei

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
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
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat

/**
 * Lightweight Android companion app for Sakuei Studio (v0.4.0).
 * Connects to a desktop/server Sakuei instance (`sakuei serve --host 0.0.0.0 --port 7842`)
 * over LAN (with NSD/mDNS auto-discovery) or Tailscale, preserving Quantos charcoal chrome
 * and native file uploads.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var hostLabelView: TextView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private var nsdManager: NsdManager? = null
    private var activeDiscoveryListeners: MutableList<NsdManager.DiscoveryListener> = mutableListOf()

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

    private fun updateHostLabel() {
        val u = Uri.parse(serverUrl())
        val hostPart = u.host ?: "10.0.2.2"
        val portPart = if (u.port > 0) ":${u.port}" else ""
        hostLabelView.text = "SAKUEI · $hostPart$portPart"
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

        // Minimal Quantos host strip (mDNS LAN discovery + manual URL entry)
        val hostBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(chromeBg)
            setPadding(32, 14, 24, 14)
        }
        hostLabelView = TextView(this).apply {
            setTextColor(Color.parseColor("#8b9bb2"))
            textSize = 11f
            letterSpacing = 0.08f
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        updateHostLabel()

        val discoverBtn = TextView(this).apply {
            text = "DISCOVER LAN"
            setTextColor(Color.parseColor("#7fd8a6"))
            textSize = 11f
            letterSpacing = 0.07f
            setPadding(18, 8, 18, 8)
            setOnClickListener { showLanDiscoveryDialog() }
        }
        val switchBtn = TextView(this).apply {
            text = "CHANGE SERVER"
            setTextColor(Color.parseColor("#78b6ff"))
            textSize = 11f
            letterSpacing = 0.07f
            setPadding(16, 8, 8, 8)
            setOnClickListener { showHostDialog() }
        }
        hostBar.addView(hostLabelView)
        hostBar.addView(discoverBtn)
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
                userAgentString = "$userAgentString SakueiAndroid/0.9.1"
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

    override fun onDestroy() {
        stopLanDiscovery()
        super.onDestroy()
    }

    private fun connectToUrl(rawUrl: String) {
        val url = normalizeServerUrl(rawUrl)
        prefs().edit().putString("server_url", url).apply()
        updateHostLabel()
        webView.loadUrl(url)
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
                connectToUrl(input.text.toString())
            }
            .setNeutralButton("Scan LAN") { _, _ ->
                showLanDiscoveryDialog()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @Suppress("DEPRECATION")
    private fun showLanDiscoveryDialog() {
        stopLanDiscovery()
        val discoveredUrls = mutableListOf<String>()
        val displayLabels = mutableListOf("Scanning local network for _sakuei._tcp.…")
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayLabels)
        val listView = ListView(this).apply {
            this.adapter = adapter
            setPadding(24, 12, 24, 12)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Discover Sakuei on LAN")
            .setMessage("Broadcast your host via mDNS (_sakuei._tcp. on port 7842) or tap Manual URL.")
            .setView(listView)
            .setNeutralButton("Manual URL") { _, _ ->
                stopLanDiscovery()
                showHostDialog()
            }
            .setNegativeButton("Close") { _, _ ->
                stopLanDiscovery()
            }
            .setOnDismissListener { stopLanDiscovery() }
            .create()

        listView.setOnItemClickListener { _, _, position, _ ->
            if (position < discoveredUrls.size) {
                val chosen = discoveredUrls[position]
                dialog.dismiss()
                connectToUrl(chosen)
            }
        }

        dialog.show()

        val mgr = getSystemService(Context.NSD_SERVICE) as? NsdManager
        if (mgr == null) {
            displayLabels.clear()
            displayLabels.add("LAN discovery unavailable on this device. Tap Manual URL.")
            adapter.notifyDataSetChanged()
            return
        }
        nsdManager = mgr

        val serviceTypes = listOf(NSD_SERVICE_TYPE, "_http._tcp.")
        for (svcType in serviceTypes) {
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (!isSakueiService(serviceInfo.serviceName, serviceInfo.serviceType)) return
                    try {
                        mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(resolved: NsdServiceInfo) {
                                val host = resolved.host?.hostAddress ?: return
                                val port = if (resolved.port > 0) resolved.port else 7842
                                val url = formatServiceUrl(host, port)
                                runOnUiThread {
                                    if (!discoveredUrls.contains(url)) {
                                        if (discoveredUrls.isEmpty()) displayLabels.clear()
                                        discoveredUrls.add(url)
                                        displayLabels.add("${resolved.serviceName} — $url")
                                        adapter.notifyDataSetChanged()
                                    }
                                }
                            }
                        })
                    } catch (_: Exception) {
                        // Ignore concurrent resolve failures
                    }
                }
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    try { mgr.stopServiceDiscovery(this) } catch (_: Exception) {}
                }
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    try { mgr.stopServiceDiscovery(this) } catch (_: Exception) {}
                }
            }
            try {
                mgr.discoverServices(svcType, NsdManager.PROTOCOL_DNS_SD, listener)
                activeDiscoveryListeners.add(listener)
            } catch (_: Exception) {
                // Ignore unsupported discovery error
            }
        }
    }

    private fun stopLanDiscovery() {
        val mgr = nsdManager ?: return
        val listeners = activeDiscoveryListeners.toList()
        activeDiscoveryListeners.clear()
        for (listener in listeners) {
            try {
                mgr.stopServiceDiscovery(listener)
            } catch (_: Exception) {
                // Already stopped
            }
        }
    }

    companion object {
        // Default points to Android Emulator host loopback; tap "DISCOVER LAN" or "CHANGE SERVER" for LAN/Tailscale IP.
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:7842"
        const val NSD_SERVICE_TYPE = "_sakuei._tcp."

        internal fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return DEFAULT_SERVER_URL
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
        }

        internal fun formatServiceUrl(host: String, port: Int): String {
            val cleanHost = host.trim()
            val safePort = if (port > 0) port else 7842
            return if (cleanHost.contains(":") && !cleanHost.startsWith("[")) {
                "http://[$cleanHost]:$safePort"
            } else {
                "http://$cleanHost:$safePort"
            }
        }

        internal fun isSakueiService(serviceName: String?, serviceType: String?): Boolean {
            val type = (serviceType ?: "").lowercase()
            if (type.contains("_sakuei._tcp")) return true
            val name = (serviceName ?: "").lowercase()
            return name.contains("sakuei")
        }
    }
}
