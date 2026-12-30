package com.atomic22.sakuei

import android.content.Context
import android.graphics.Color
import com.atomic22.sakuei.data.SakueiApiClient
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
    fun apiClient_parsesHealthBundleAndDirectorJson() {
        val health = SakueiApiClient.parseHealth(
            """{"ok":true,"app":"Sakuei Studio","version":"0.10.0","ffmpeg_available":true,"espeak_available":false,"mcp_policy_mode":"auto"}"""
        )
        assertTrue(health.ok)
        assertEquals("0.10.0", health.version)
        assertTrue(health.ffmpegAvailable)
        assertFalse(health.espeakAvailable)

        val bundle = SakueiApiClient.parseProjectBundle(
            """
            {
              "project":{"id":3,"title":"Hermes Hype Reel","width":1280,"height":720,"fps":24},
              "shots":[{"id":11,"project_id":3,"order_index":0,"title":"Opening Hook","duration_ms":3942,"lock_visual":1,"lock_audio":0}],
              "total_duration_ms":3942,
              "all_gates_approved":true
            }
            """.trimIndent()
        )
        assertEquals("Hermes Hype Reel", bundle.project.title)
        assertEquals(1, bundle.shots.size)
        assertEquals(1, bundle.shots[0].lockVisual)
        assertTrue(bundle.allGatesApproved)

        val dir = SakueiApiClient.parseDirectorResponse(
            """{"ok":true,"used_model":"h66:qwen4:35b-a3b","summary":"Planned 1 shot.","updated_shots":1,"skipped_locked":0,"batch_id":9,"dry_run":true,"proposed":[{"title":"Hook","voiceover":"Meet Sakuei","motion":"zoom_in","transition":"cut","duration_ms":2500}]}"""
        )
        assertTrue(dir.ok)
        assertTrue(dir.dryRun)
        assertEquals(9L, dir.batchId)
        assertEquals(1, dir.proposed.size)
        assertEquals("Hook", dir.proposed[0].title)

        val skills = SakueiApiClient.parseSkills("""[{"slug":"hype-reel","name":"Hype Reel","description":"Fast cuts","body":"Keep short","source":"builtin"}]""")
        assertEquals(1, skills.size)
        assertEquals("hype-reel", skills[0].slug)

        val sig = SakueiApiClient.parseSignature("""{"preferred_transition":"cut","preferred_motion":"pan_left","avg_duration_ms":2800,"preferred_voice":"Puck","approved_count":4}""")
        assertEquals(4, sig.approvedCount)
        assertEquals("Puck", sig.preferredVoice)

        val lib = SakueiApiClient.parseMediaLibrary("""[{"id":1,"project_id":3,"project_title":"Hermes","filename":"rain.mp4","media_kind":"video","path":"/p/rain.mp4","tags":"rain"}]""")
        assertEquals(1, lib.size)
        assertEquals("rain.mp4", lib[0].filename)

        val segs = SakueiApiClient.parseTranscript("""[{"shot_id":11,"order_index":0,"title":"Intro","text":"Hello world","start_ms":0,"end_ms":3000,"duration_ms":3000,"has_audio":true}]""")
        assertEquals(1, segs.size)
        assertTrue(segs[0].hasAudio)
    }

    @Test
    fun mainActivity_configuresDarkChromeAndSavedServerUrl() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("sakuei_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("server_url", "http://100.64.0.12:7842")
            .commit()

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        assertEquals(Color.parseColor("#0F1218"), activity.window.statusBarColor)
        assertEquals(Color.parseColor("#0F1218"), activity.window.navigationBarColor)
        assertEquals("http://100.64.0.12:7842", activity.serverUrl())
        assertNotNull(activity.findViewById<android.view.ViewGroup>(android.R.id.content))
    }
}
