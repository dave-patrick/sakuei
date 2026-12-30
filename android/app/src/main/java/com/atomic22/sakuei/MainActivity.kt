package com.atomic22.sakuei

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.MediaRecorder
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.atomic22.sakuei.data.SakueiApiClient
import com.atomic22.sakuei.ui.SakueiApp
import com.atomic22.sakuei.ui.SakueiStateHolder
import com.atomic22.sakuei.ui.theme.SakueiTheme
import java.io.File

/**
 * Native Jetpack Compose (Material 3 Dark) Android companion app for Sakuei Studio (v0.10.0).
 * Connects directly to the Sakuei REST API over LAN (with NSD/mDNS auto-discovery) or Tailscale.
 */
class MainActivity : AppCompatActivity() {

    private var nsdManager: NsdManager? = null
    private val activeDiscoveryListeners: MutableList<NsdManager.DiscoveryListener> = mutableListOf()
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecording()
    }

    private lateinit var apiClient: SakueiApiClient
    private lateinit var stateHolder: SakueiStateHolder

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) handlePickedFile(uri)
    }

    private fun prefs() = getSharedPreferences("sakuei_prefs", Context.MODE_PRIVATE)

    internal fun serverUrl(): String {
        return prefs().getString("server_url", DEFAULT_SERVER_URL) ?: DEFAULT_SERVER_URL
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bg = Color.parseColor("#0F1218")
        window.statusBarColor = bg
        window.navigationBarColor = bg
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        apiClient = SakueiApiClient { serverUrl() }
        stateHolder = SakueiStateHolder(apiClient, lifecycleScope, serverUrl())

        setContent {
            SakueiTheme {
                SakueiApp(
                    holder = stateHolder,
                    onPickFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                    onToggleRecordVo = { toggleVoiceRecording() },
                    onOpenLanDiscovery = { showLanDiscoveryDialog() },
                    onSaveServerUrl = { raw -> connectToUrl(raw) }
                )
            }
        }

        stateHolder.refreshAll()
    }

    override fun onDestroy() {
        stopLanDiscovery()
        runCatching { mediaRecorder?.release() }
        super.onDestroy()
    }

    private fun toggleVoiceRecording() {
        if (mediaRecorder != null) {
            stopAndUploadVoiceRecording()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startVoiceRecording()
    }

    @Suppress("DEPRECATION")
    private fun startVoiceRecording() {
        try {
            val out = File(cacheDir, "sakuei_vo_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else MediaRecorder()
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(out.absolutePath)
            rec.prepare()
            rec.start()
            mediaRecorder = rec
            recordingFile = out
            stateHolder.setRecordingVo(true)
        } catch (_: Exception) {
            mediaRecorder = null
            recordingFile = null
            stateHolder.setRecordingVo(false)
        }
    }

    private fun stopAndUploadVoiceRecording() {
        val file = recordingFile
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
        }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        recordingFile = null
        stateHolder.setRecordingVo(false)
        if (file != null && file.exists() && file.length() > 0) {
            stateHolder.uploadFile(file.name, file.readBytes())
        }
    }

    private fun connectToUrl(rawUrl: String) {
        val url = normalizeServerUrl(rawUrl)
        prefs().edit().putString("server_url", url).apply()
        stateHolder.onServerUrlChanged(url)
    }

    private fun handlePickedFile(uri: Uri) {
        try {
            val name = resolveDisplayName(uri) ?: "upload.bin"
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return
            stateHolder.uploadFile(name, bytes)
        } catch (_: Exception) {
            // Ignore unreadable URI.
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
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
            .setMessage("Broadcast your host via mDNS (_sakuei._tcp. on port 7842).")
            .setView(listView)
            .setNegativeButton("Close") { _, _ -> stopLanDiscovery() }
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
            displayLabels.add("LAN discovery unavailable on this device.")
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
            }
        }
    }

    companion object {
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
