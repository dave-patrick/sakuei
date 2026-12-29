package com.atomic22.sakuei.data

data class HealthInfo(
    val ok: Boolean = false,
    val app: String = "Sakuei Studio",
    val version: String = "0.0.0",
    val ffmpegAvailable: Boolean = false,
    val espeakAvailable: Boolean = false,
    val mcpPolicyMode: String = "auto"
)

data class ProjectSummary(
    val id: Long,
    val title: String,
    val brief: String = "",
    val pipelineId: String = "explainer",
    val status: String = "draft",
    val width: Int = 1280,
    val height: Int = 720,
    val fps: Int = 24,
    val bgMusicPath: String = "",
    val bgMusicVolume: Int = 25
)

data class ShotItem(
    val id: Long,
    val projectId: Long,
    val orderIndex: Int = 0,
    val title: String = "",
    val narration: String = "",
    val visualPrompt: String = "",
    val mediaKind: String = "gradient_card",
    val mediaPath: String = "",
    val bgColor: String = "#0c131d",
    val accentColor: String = "#78b6ff",
    val motion: String = "zoom_in",
    val transition: String = "cut",
    val durationMs: Long = 3000L,
    val captionText: String = "",
    val providerUsed: String = "",
    val voiceoverPath: String = "",
    val voiceoverUrl: String = "",
    val voiceoverProvider: String = "",
    val voiceoverVoice: String = "",
    val voiceoverVolume: Int = 100,
    val lockVisual: Int = 0,
    val lockAudio: Int = 0
)

data class ProjectBundle(
    val project: ProjectSummary,
    val shots: List<ShotItem> = emptyList(),
    val totalDurationMs: Long = 0L,
    val allGatesApproved: Boolean = false
)

data class ShotTake(
    val id: Long,
    val shotId: Long,
    val projectId: Long,
    val version: Int,
    val title: String,
    val narration: String,
    val motion: String,
    val transition: String,
    val durationMs: Long,
    val providerUsed: String
)

data class DirectorRequest(
    val mode: String = "direction",
    val prompt: String = "",
    val harness: String = "none",
    val modelId: String = "h66",
    val modelEndpoint: String = "http://100.112.198.119:8090/v1/chat/completions",
    val modelName: String = "qwen4:35b-a3b",
    val apiKeyEnv: String = "",
    val temperature: Double = 0.4,
    val timeoutS: Int = 120,
    val houseStyle: String = "",
    val pacing: String = "hype",
    val style: String = "cyan",
    val attachments: List<String> = emptyList(),
    val autoVoice: Boolean = true,
    val voiceProvider: String = "espeak-ng",
    val voice: String = "en-us",
    val dryRun: Boolean = false,
    val skills: List<String> = emptyList(),
    val useSignature: Boolean = true
)

data class ProposedScene(
    val title: String = "",
    val voiceover: String = "",
    val caption: String = "",
    val motion: String = "zoom_in",
    val transition: String = "fade",
    val durationMs: Long = 3500L
)

data class DirectorResponse(
    val ok: Boolean,
    val usedModel: String,
    val summary: String,
    val updatedShots: Int,
    val skippedLocked: Int,
    val bundle: ProjectBundle? = null,
    val batchId: Long = 0L,
    val dryRun: Boolean = false,
    val proposed: List<ProposedScene> = emptyList()
)

data class SkillInfo(
    val slug: String,
    val name: String,
    val description: String = "",
    val body: String = "",
    val source: String = "builtin"
)

data class EditingSignature(
    val preferredTransition: String = "cut",
    val preferredMotion: String = "zoom_in",
    val avgDurationMs: Long = 3500L,
    val preferredVoice: String = "en-us",
    val approvedCount: Int = 0
)

data class MediaLibraryItem(
    val id: Long,
    val projectId: Long,
    val projectTitle: String,
    val filename: String,
    val mediaKind: String,
    val path: String,
    val tags: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L
)

data class TranscriptSegment(
    val shotId: Long,
    val orderIndex: Int,
    val title: String,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
    val hasAudio: Boolean
)

data class LocalModelStatus(
    val id: String,
    val name: String,
    val kind: String,
    val available: Boolean,
    val detail: String
)

data class ActiveJobInfo(
    val projectId: Long,
    val projectTitle: String,
    val stage: String,
    val percent: Int,
    val message: String
)

data class RenderProgress(
    val projectId: Long,
    val stage: String = "",
    val percent: Int = 0,
    val currentShot: Int = 0,
    val totalShots: Int = 0,
    val message: String = ""
)

data class UploadResult(
    val path: String,
    val url: String,
    val kind: String,
    val mediaKind: String,
    val filename: String,
    val sizeBytes: Long,
    val durationMs: Long
)

data class McpConfig(
    val policyMode: String = "auto",
    val allowCloudProviders: Boolean = true,
    val allowDestructive: Boolean = true,
    val defaultTtsProvider: String = "espeak-ng",
    val defaultTtsVoice: String = "en-us",
    val defaultMediaProvider: String = "local-procedural",
    val defaultStockProvider: String = "nasa"
)

data class StudioSettingsState(
    val rawJson: String = "{}",
    val houseStyle: String = "",
    val outDir: String = "",
    val mcpEnabled: Boolean = true
)

data class OkMessage(
    val ok: Boolean,
    val message: String
)

data class ListModelsResult(
    val ok: Boolean,
    val models: List<String> = emptyList(),
    val message: String = ""
)

data class UploadedFileItem(
    val name: String,
    val remotePath: String,
    val mediaKind: String,
    val sizeBytes: Long
)
