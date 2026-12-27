package com.atomic22.sakuei

import android.content.Context
import android.graphics.Color
import android.webkit.WebView
import org.junit.Assert.assertEquals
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
    fun mainActivity_configuresQuantosChromeAndWebView() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        assertEquals(Color.parseColor("#252628"), activity.window.statusBarColor)
        assertEquals(Color.parseColor("#252628"), activity.window.navigationBarColor)

        val root = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
        val webView = findWebView(root)
        assertNotNull("WebView should be mounted", webView)
        assertTrue(webView!!.settings.javaScriptEnabled)
        assertTrue(webView.settings.domStorageEnabled)
        assertTrue(webView.settings.userAgentString.contains("SakueiAndroid/0.3.1"))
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
}
