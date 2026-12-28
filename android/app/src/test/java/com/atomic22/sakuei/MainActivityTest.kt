package com.atomic22.sakuei

import android.content.Context
import android.graphics.Color
import android.webkit.WebView
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityTest {

    @Test
    fun normalizeServerUrl_handlesBlankAndBareHosts() {
        assertEquals(MainActivity.DEFAULT_SERVER_URL, MainActivity.normalizeServerUrl(""))
        assertEquals(MainActivity.DEFAULT_SERVER_URL, MainActivity.normalizeServerUrl("   "))
        assertEquals("http://192.168.1.50:7842", MainActivity.normalizeServerUrl("192.168.1.50:7842"))
        assertEquals("https://studio.example.com", MainActivity.normalizeServerUrl("  https://studio.example.com "))
    }

    @Test
    fun lanDiscoveryHelpers_formatUrlsAndFilterServices() {
        assertEquals("http://192.168.1.42:7842", MainActivity.formatServiceUrl("192.168.1.42", 7842))
        assertEquals("http://192.168.1.42:7842", MainActivity.formatServiceUrl("192.168.1.42", 0))
        assertEquals("http://[fe80::1]:7842", MainActivity.formatServiceUrl("fe80::1", 7842))

        assertTrue(MainActivity.isSakueiService("Studio-Desktop", "_sakuei._tcp."))
        assertTrue(MainActivity.isSakueiService("Sakuei Studio", "_http._tcp."))
        assertFalse(MainActivity.isSakueiService("HP Printer", "_http._tcp."))
    }

    @Test
    fun mainActivity_configuresQuantosChromeWebViewAndLanDiscovery() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        assertEquals(Color.parseColor("#252628"), activity.window.statusBarColor)
        assertEquals(Color.parseColor("#252628"), activity.window.navigationBarColor)

        val root = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
        val webView = findWebView(root)
        assertNotNull("WebView should be mounted", webView)
        assertTrue(webView!!.settings.javaScriptEnabled)
        assertTrue(webView.settings.domStorageEnabled)
        assertTrue(webView.settings.userAgentString.contains("SakueiAndroid/0.8.2"))

        val texts = collectTextViews(root)
        assertTrue("Expected DISCOVER LAN button", texts.any { it == "DISCOVER LAN" })
        assertTrue("Expected CHANGE SERVER button", texts.any { it == "CHANGE SERVER" })
    }

    @Test
    fun mainActivity_respectsSavedServerUrl() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("sakuei_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("server_url", "http://100.64.0.12:7842")
            .commit()

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val root = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
        val webView = findWebView(root)
        assertNotNull(webView)
        assertEquals("http://100.64.0.12:7842", webView!!.url)
        assertTrue(collectTextViews(root).any { it.contains("100.64.0.12:7842") })
    }

    private fun findWebView(group: android.view.ViewGroup): WebView? {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is WebView) return child
            if (child is android.view.ViewGroup) {
                val found = findWebView(child)
                if (found != null) return found
            }
        }
        return null
    }

    private fun collectTextViews(group: android.view.ViewGroup): List<String> {
        val out = mutableListOf<String>()
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is TextView) out.add(child.text.toString())
            if (child is android.view.ViewGroup) out.addAll(collectTextViews(child))
        }
        return out
    }
}
