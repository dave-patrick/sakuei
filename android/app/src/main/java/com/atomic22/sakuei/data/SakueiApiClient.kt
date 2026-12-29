package com.atomic22.sakuei.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class SakueiApiClient(private val baseUrlProvider: () -> String) {

    fun baseUrl(): String = baseUrlProvider().trimEnd('/')

    fun shotMediaUrl(projectId: Long, shotId: Long): String =
        "${baseUrl()}/api/projects/$projectId/shots/$shotId/media"

    suspend fun getHealth(): HealthInfo = withContext(Dispatchers.IO) {
        parseHealth(request("GET", "/api/health"))
    }

    suspend fun listProjects(): List<ProjectSummary> = withContext(Dispatchers.IO) {
        val arr = JSONArray(request("GET", "/api/projects"))
        buildList {
            for (i in 0 until arr.length()) {
                add(parseProjectSummary(arr.getJSONObject(i)))
            }
        }
    }

    suspend fun createProject(title: String, brief: String, pipelineId: String = "explainer"): ProjectBundle =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("title", title)
                .put("brief", brief)
                .put("pipeline_id", pipelineId)
                .put("width", 1280)
                .put("height", 720)
                .put("fps", 24)
            parseProjectBundle(request("POST", "/api/projects", payload.toString()))
        }

    suspend fun getProject(id: Long): ProjectBundle = withContext(Dispatchers.IO) {
        parseProjectBundle(request("GET", "/api/projects/$id"))
    }

    suspend fun directProject(projectId: Long, req: DirectorRequest): DirectorResponse =
        withContext(Dispatchers.IO) {
            val payload = directorReqToJson(req)
            parseDirectorResponse(request("POST", "/api/projects/$projectId/direct", payload.toString(), timeoutMs = 150_000))
        }

    suspend fun createShot(projectId: Long, title: String, narration: String, durationMs: Long = 3500L): ShotItem =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("title", title)
                .put("narration", narration)
                .put("duration_ms", durationMs)
            parseShot(JSONObject(request("POST", "/api/projects/$projectId/shots", payload.toString())))
        }

    suspend fun updateShot(projectId: Long, shot: ShotItem): ShotItem =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("order_index", shot.orderIndex)
                .put("title", shot.title)
                .put("narration", shot.narration)
                .put("visual_prompt", shot.visualPrompt)
                .put("media_kind", shot.mediaKind)
                .put("media_path", shot.mediaPath)
                .put("bg_color", shot.bgColor)
                .put("accent_color", shot.accentColor)
                .put("motion", shot.motion)
                .put("transition", shot.transition)
                .put("duration_ms", shot.durationMs)
                .put("caption_text", shot.captionText)
                .put("voiceover_path", shot.voiceoverPath)
                .put("voiceover_url", shot.voiceoverUrl)
                .put("voiceover_volume", shot.voiceoverVolume)
                .put("lock_visual", shot.lockVisual)
                .put("lock_audio", shot.lockAudio)
            parseShot(JSONObject(request("PUT", "/api/projects/$projectId/shots/${shot.id}", payload.toString())))
        }

    suspend fun deleteShot(projectId: Long, shotId: Long) = withContext(Dispatchers.IO) {
        request("DELETE", "/api/projects/$projectId/shots/$shotId")
    }

    suspend fun reorderShots(projectId: Long, shotIds: List<Long>): List<ShotItem> =
        withContext(Dispatchers.IO) {
            val arr = JSONArray()
            shotIds.forEach { arr.put(it) }
            val payload = JSONObject().put("shot_ids", arr)
            val resp = JSONArray(request("POST", "/api/projects/$projectId/reorder-shots", payload.toString()))
            buildList {
                for (i in 0 until resp.length()) add(parseShot(resp.getJSONObject(i)))
            }
        }

    suspend fun getShotTakes(projectId: Long, shotId: Long): List<ShotTake> =
        withContext(Dispatchers.IO) {
            val arr = JSONArray(request("GET", "/api/projects/$projectId/shots/$shotId/takes"))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ShotTake(
                            id = o.optLong("id"),
                            shotId = o.optLong("shot_id"),
                            projectId = o.optLong("project_id"),
                            version = o.optInt("version", 1),
                            title = o.optString("title"),
                            narration = o.optString("narration"),
                            motion = o.optString("motion"),
                            transition = o.optString("transition"),
                            durationMs = o.optLong("duration_ms", 3000L),
                            providerUsed = o.optString("provider_used")
                        )
                    )
                }
            }
        }

    suspend fun restoreTake(projectId: Long, shotId: Long, takeId: Long): ShotItem =
        withContext(Dispatchers.IO) {
            parseShot(JSONObject(request("POST", "/api/projects/$projectId/shots/$shotId/takes/$takeId/restore", "{}")))
        }

    suspend fun generateTts(projectId: Long, shotId: Long, provider: String, voice: String): ShotItem =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("provider", provider)
                .put("voice", voice)
                .put("auto_fit_duration", true)
            parseShot(JSONObject(request("POST", "/api/projects/$projectId/shots/$shotId/tts", payload.toString())))
        }

    suspend fun uploadFile(projectId: Long, filename: String, bytes: ByteArray): UploadResult =
        withContext(Dispatchers.IO) {
            val conn = (URL("${baseUrl()}/api/projects/$projectId/upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 60_000
                setRequestProperty("Content-Type", "application/octet-stream")
                setRequestProperty("x-sakuei-filename", filename)
                setFixedLengthStreamingMode(bytes.size)
            }
            try {
                conn.outputStream.use { it.write(bytes) }
                val code = conn.responseCode
                val text = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
                if (code !in 200..299) throw IllegalStateException("HTTP $code: $text")
                val o = JSONObject(text)
                UploadResult(
                    path = o.optString("path"),
                    url = o.optString("url"),
                    kind = o.optString("kind"),
                    mediaKind = o.optString("media_kind", "file"),
                    filename = o.optString("filename", filename),
                    sizeBytes = o.optLong("size_bytes", bytes.size.toLong()),
                    durationMs = o.optLong("duration_ms", 0L)
                )
            } finally {
                conn.disconnect()
            }
        }

    suspend fun renderProject(projectId: Long, burnCaptions: Boolean = true): JSONObject =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("force_draft", true)
                .put("burn_captions", burnCaptions)
                .put("caption_style", "ass")
            JSONObject(request("POST", "/api/projects/$projectId/render", payload.toString(), timeoutMs = 180_000))
        }

    suspend fun getRenderProgress(projectId: Long): RenderProgress =
        withContext(Dispatchers.IO) {
            val o = JSONObject(request("GET", "/api/projects/$projectId/render-progress"))
            RenderProgress(
                projectId = o.optLong("project_id", projectId),
                stage = o.optString("stage"),
                percent = o.optInt("percent", 0),
                currentShot = o.optInt("current_shot", 0),
                totalShots = o.optInt("total_shots", 0),
                message = o.optString("message")
            )
        }

    suspend fun exportFcpxml(projectId: Long): String = withContext(Dispatchers.IO) {
        request("GET", "/api/projects/$projectId/export/fcpxml")
    }

    suspend fun getStudioSettings(): StudioSettingsState = withContext(Dispatchers.IO) {
        val raw = request("GET", "/api/studio/settings")
        val o = JSONObject(raw)
        StudioSettingsState(
            rawJson = raw,
            houseStyle = o.optString("houseStyle"),
            outDir = o.optString("outDir"),
            mcpEnabled = o.optBoolean("mcpEnabled", true)
        )
    }

    suspend fun saveStudioSettings(state: StudioSettingsState): StudioSettingsState =
        withContext(Dispatchers.IO) {
            val o = runCatching { JSONObject(state.rawJson) }.getOrElse { JSONObject() }
            o.put("houseStyle", state.houseStyle)
            o.put("outDir", state.outDir)
            o.put("mcpEnabled", state.mcpEnabled)
            val saved = request("PUT", "/api/studio/settings", o.toString())
            val out = runCatching { JSONObject(saved) }.getOrElse { o }
            StudioSettingsState(
                rawJson = saved,
                houseStyle = out.optString("houseStyle"),
                outDir = out.optString("outDir"),
                mcpEnabled = out.optBoolean("mcpEnabled", true)
            )
        }

    suspend fun testModel(req: DirectorRequest): OkMessage = withContext(Dispatchers.IO) {
        val o = JSONObject(request("POST", "/api/studio/test-model", directorReqToJson(req).toString()))
        OkMessage(o.optBoolean("ok"), o.optString("message"))
    }

    suspend fun listModels(req: DirectorRequest): ListModelsResult = withContext(Dispatchers.IO) {
        val o = JSONObject(request("POST", "/api/studio/list-models", directorReqToJson(req).toString()))
        val arr = o.optJSONArray("models") ?: JSONArray()
        val list = buildList {
            for (i in 0 until arr.length()) add(arr.optString(i))
        }
        ListModelsResult(o.optBoolean("ok"), list, o.optString("message"))
    }

    suspend fun getMcpConfig(): McpConfig = withContext(Dispatchers.IO) {
        val o = JSONObject(request("GET", "/api/mcp/config"))
        McpConfig(
            policyMode = o.optString("policy_mode", "auto"),
            allowCloudProviders = o.optInt("allow_cloud_providers", 1) != 0,
            allowDestructive = o.optInt("allow_destructive", 1) != 0,
            defaultTtsProvider = o.optString("default_tts_provider", "espeak-ng"),
            defaultTtsVoice = o.optString("default_tts_voice", "en-us"),
            defaultMediaProvider = o.optString("default_media_provider", "local-procedural"),
            defaultStockProvider = o.optString("default_stock_provider", "nasa")
        )
    }

    suspend fun saveMcpConfig(cfg: McpConfig): McpConfig = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("policy_mode", cfg.policyMode)
            .put("allow_cloud_providers", if (cfg.allowCloudProviders) 1 else 0)
            .put("allow_destructive", if (cfg.allowDestructive) 1 else 0)
            .put("default_tts_provider", cfg.defaultTtsProvider)
            .put("default_tts_voice", cfg.defaultTtsVoice)
            .put("default_media_provider", cfg.defaultMediaProvider)
            .put("default_stock_provider", cfg.defaultStockProvider)
        val o = JSONObject(request("PUT", "/api/mcp/config", payload.toString()))
        McpConfig(
            policyMode = o.optString("policy_mode", cfg.policyMode),
            allowCloudProviders = o.optInt("allow_cloud_providers", 1) != 0,
            allowDestructive = o.optInt("allow_destructive", 1) != 0,
            defaultTtsProvider = o.optString("default_tts_provider", cfg.defaultTtsProvider),
            defaultTtsVoice = o.optString("default_tts_voice", cfg.defaultTtsVoice),
            defaultMediaProvider = o.optString("default_media_provider", cfg.defaultMediaProvider),
            defaultStockProvider = o.optString("default_stock_provider", cfg.defaultStockProvider)
        )
    }

    private fun request(
        method: String,
        path: String,
        body: String? = null,
        timeoutMs: Int = 20_000
    ): String {
        val conn = (URL("${baseUrl()}$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        return try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = readStream(stream)
            if (code !in 200..299) throw IllegalStateException("HTTP $code: $text")
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun readStream(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun directorReqToJson(req: DirectorRequest): JSONObject {
        val atts = JSONArray()
        req.attachments.forEach { atts.put(it) }
        return JSONObject()
            .put("mode", req.mode)
            .put("prompt", req.prompt)
            .put("harness", req.harness)
            .put("model_id", req.modelId)
            .put("model_endpoint", req.modelEndpoint)
            .put("model_name", req.modelName)
            .put("api_key_env", req.apiKeyEnv)
            .put("temperature", req.temperature)
            .put("timeout_s", req.timeoutS)
            .put("house_style", req.houseStyle)
            .put("pacing", req.pacing)
            .put("style", req.style)
            .put("attachments", atts)
            .put("auto_voice", req.autoVoice)
            .put("voice_provider", req.voiceProvider)
            .put("voice", req.voice)
    }

    companion object {
        internal fun parseHealth(json: String): HealthInfo {
            val o = JSONObject(json)
            return HealthInfo(
                ok = o.optBoolean("ok", false),
                app = o.optString("app", "Sakuei Studio"),
                version = o.optString("version", "0.0.0"),
                ffmpegAvailable = o.optBoolean("ffmpeg_available", false),
                espeakAvailable = o.optBoolean("espeak_available", false),
                mcpPolicyMode = o.optString("mcp_policy_mode", "auto")
            )
        }

        internal fun parseProjectSummary(o: JSONObject): ProjectSummary = ProjectSummary(
            id = o.optLong("id"),
            title = o.optString("title", "Untitled"),
            brief = o.optString("brief"),
            pipelineId = o.optString("pipeline_id", "explainer"),
            status = o.optString("status", "draft"),
            width = o.optInt("width", 1280),
            height = o.optInt("height", 720),
            fps = o.optInt("fps", 24),
            bgMusicPath = o.optString("bg_music_path"),
            bgMusicVolume = o.optInt("bg_music_volume", 25)
        )

        internal fun parseShot(o: JSONObject): ShotItem = ShotItem(
            id = o.optLong("id"),
            projectId = o.optLong("project_id"),
            orderIndex = o.optInt("order_index", 0),
            title = o.optString("title"),
            narration = o.optString("narration"),
            visualPrompt = o.optString("visual_prompt"),
            mediaKind = o.optString("media_kind", "gradient_card"),
            mediaPath = o.optString("media_path"),
            bgColor = o.optString("bg_color", "#0c131d"),
            accentColor = o.optString("accent_color", "#78b6ff"),
            motion = o.optString("motion", "zoom_in"),
            transition = o.optString("transition", "cut"),
            durationMs = o.optLong("duration_ms", 3000L),
            captionText = o.optString("caption_text"),
            providerUsed = o.optString("provider_used"),
            voiceoverPath = o.optString("voiceover_path"),
            voiceoverUrl = o.optString("voiceover_url"),
            voiceoverProvider = o.optString("voiceover_provider"),
            voiceoverVoice = o.optString("voiceover_voice"),
            voiceoverVolume = o.optInt("voiceover_volume", 100),
            lockVisual = o.optInt("lock_visual", 0),
            lockAudio = o.optInt("lock_audio", 0)
        )

        internal fun parseProjectBundle(json: String): ProjectBundle {
            val o = JSONObject(json)
            val proj = parseProjectSummary(o.getJSONObject("project"))
            val shotsArr = o.optJSONArray("shots") ?: JSONArray()
            val shots = buildList {
                for (i in 0 until shotsArr.length()) add(parseShot(shotsArr.getJSONObject(i)))
            }
            val total = o.optLong("total_duration_ms", shots.sumOf { it.durationMs })
            return ProjectBundle(
                project = proj,
                shots = shots,
                totalDurationMs = total,
                allGatesApproved = o.optBoolean("all_gates_approved", false)
            )
        }

        internal fun parseDirectorResponse(json: String): DirectorResponse {
            val o = JSONObject(json)
            val bundleObj = o.optJSONObject("bundle")
            return DirectorResponse(
                ok = o.optBoolean("ok", false),
                usedModel = o.optString("used_model", "local-procedural"),
                summary = o.optString("summary"),
                updatedShots = o.optInt("updated_shots", 0),
                skippedLocked = o.optInt("skipped_locked", 0),
                bundle = bundleObj?.let { parseProjectBundle(it.toString()) }
            )
        }
    }
}
