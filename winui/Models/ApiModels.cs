using System.Text.Json.Nodes;
using System.Text.Json.Serialization;

namespace Sakuei.WinUI.Models;

public sealed class HealthResp
{
    [JsonPropertyName("ok")] public bool Ok { get; set; }
    [JsonPropertyName("app")] public string App { get; set; } = "Sakuei Studio";
    [JsonPropertyName("version")] public string Version { get; set; } = "0.0.0";
    [JsonPropertyName("ffmpeg_available")] public bool FfmpegAvailable { get; set; }
    [JsonPropertyName("espeak_available")] public bool EspeakAvailable { get; set; }
    [JsonPropertyName("data_dir")] public string DataDir { get; set; } = "";
    [JsonPropertyName("providers_configured")] public int ProvidersConfigured { get; set; }
    [JsonPropertyName("tts_providers_configured")] public int TtsProvidersConfigured { get; set; }
    [JsonPropertyName("stock_providers_configured")] public int StockProvidersConfigured { get; set; }
    [JsonPropertyName("mcp_policy_mode")] public string McpPolicyMode { get; set; } = "auto";
}

public sealed class ProjectSummary
{
    [JsonPropertyName("id")] public long Id { get; set; }
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("brief")] public string Brief { get; set; } = "";
    [JsonPropertyName("pipeline_id")] public string PipelineId { get; set; } = "explainer";
    [JsonPropertyName("status")] public string Status { get; set; } = "draft";
    [JsonPropertyName("width")] public int Width { get; set; } = 1280;
    [JsonPropertyName("height")] public int Height { get; set; } = 720;
    [JsonPropertyName("fps")] public int Fps { get; set; } = 24;
    [JsonPropertyName("bg_music_path")] public string BgMusicPath { get; set; } = "";
    [JsonPropertyName("bg_music_volume")] public int BgMusicVolume { get; set; } = 25;
    [JsonPropertyName("loudnorm_lufs")] public int LoudnormLufs { get; set; } = -14;
    [JsonPropertyName("sidechain_duck")] public int SidechainDuck { get; set; } = 1;
    public override string ToString() => Title;
}

public sealed class CreateProjectReq
{
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("brief")] public string Brief { get; set; } = "";
    [JsonPropertyName("pipeline_id")] public string PipelineId { get; set; } = "explainer";
    [JsonPropertyName("width")] public int Width { get; set; } = 1920;
    [JsonPropertyName("height")] public int Height { get; set; } = 1080;
    [JsonPropertyName("fps")] public int Fps { get; set; } = 30;
}

public sealed class UpdateProjectReq
{
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("brief")] public string Brief { get; set; } = "";
    [JsonPropertyName("status")] public string Status { get; set; } = "draft";
    [JsonPropertyName("width")] public int Width { get; set; } = 1280;
    [JsonPropertyName("height")] public int Height { get; set; } = 720;
    [JsonPropertyName("fps")] public int Fps { get; set; } = 24;
    [JsonPropertyName("bg_music_path")] public string BgMusicPath { get; set; } = "";
    [JsonPropertyName("bg_music_volume")] public int BgMusicVolume { get; set; } = 25;
    [JsonPropertyName("loudnorm_lufs")] public int LoudnormLufs { get; set; } = -14;
    [JsonPropertyName("sidechain_duck")] public int SidechainDuck { get; set; } = 1;
}

public sealed class ShotItem
{
    [JsonPropertyName("id")] public long Id { get; set; }
    [JsonPropertyName("project_id")] public long ProjectId { get; set; }
    [JsonPropertyName("order_index")] public long OrderIndex { get; set; }
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("narration")] public string Narration { get; set; } = "";
    [JsonPropertyName("visual_prompt")] public string VisualPrompt { get; set; } = "";
    [JsonPropertyName("media_kind")] public string MediaKind { get; set; } = "gradient_card";
    [JsonPropertyName("media_path")] public string MediaPath { get; set; } = "";
    [JsonPropertyName("bg_color")] public string BgColor { get; set; } = "#0c131d";
    [JsonPropertyName("accent_color")] public string AccentColor { get; set; } = "#78b6ff";
    [JsonPropertyName("motion")] public string Motion { get; set; } = "zoom_in";
    [JsonPropertyName("transition")] public string Transition { get; set; } = "cut";
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; } = 3000;
    [JsonPropertyName("caption_text")] public string CaptionText { get; set; } = "";
    [JsonPropertyName("provider_used")] public string ProviderUsed { get; set; } = "";
    [JsonPropertyName("voiceover_path")] public string VoiceoverPath { get; set; } = "";
    [JsonPropertyName("voiceover_url")] public string VoiceoverUrl { get; set; } = "";
    [JsonPropertyName("voiceover_provider")] public string VoiceoverProvider { get; set; } = "";
    [JsonPropertyName("voiceover_voice")] public string VoiceoverVoice { get; set; } = "";
    [JsonPropertyName("voiceover_volume")] public int VoiceoverVolume { get; set; } = 100;
    [JsonPropertyName("overlay_path")] public string OverlayPath { get; set; } = "";
    [JsonPropertyName("overlay_url")] public string OverlayUrl { get; set; } = "";
    [JsonPropertyName("overlay_style")] public string OverlayStyle { get; set; } = "none";
    [JsonPropertyName("lower_third_title")] public string LowerThirdTitle { get; set; } = "";
    [JsonPropertyName("lower_third_subtitle")] public string LowerThirdSubtitle { get; set; } = "";
    [JsonPropertyName("trim_start_ms")] public long TrimStartMs { get; set; }
    [JsonPropertyName("trim_end_ms")] public long TrimEndMs { get; set; }
    [JsonPropertyName("sfx_path")] public string SfxPath { get; set; } = "";
    [JsonPropertyName("sfx_url")] public string SfxUrl { get; set; } = "";
    [JsonPropertyName("sfx_volume")] public int SfxVolume { get; set; } = 80;
    [JsonPropertyName("speaker")] public string Speaker { get; set; } = "";
    [JsonPropertyName("lock_visual")] public int LockVisual { get; set; }
    [JsonPropertyName("lock_audio")] public int LockAudio { get; set; }
}

public sealed class CreateShotReq
{
    [JsonPropertyName("title")] public string Title { get; set; } = "New Shot";
    [JsonPropertyName("narration")] public string Narration { get; set; } = "";
    [JsonPropertyName("visual_prompt")] public string VisualPrompt { get; set; } = "";
    [JsonPropertyName("media_kind")] public string MediaKind { get; set; } = "gradient_card";
    [JsonPropertyName("media_path")] public string MediaPath { get; set; } = "";
    [JsonPropertyName("bg_color")] public string BgColor { get; set; } = "#0c131d";
    [JsonPropertyName("accent_color")] public string AccentColor { get; set; } = "#78b6ff";
    [JsonPropertyName("motion")] public string Motion { get; set; } = "zoom_in";
    [JsonPropertyName("transition")] public string Transition { get; set; } = "fade";
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; } = 3000;
    [JsonPropertyName("caption_text")] public string CaptionText { get; set; } = "";
}

public sealed class UpdateShotReq
{
    [JsonPropertyName("order_index")] public long OrderIndex { get; set; }
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("narration")] public string Narration { get; set; } = "";
    [JsonPropertyName("visual_prompt")] public string VisualPrompt { get; set; } = "";
    [JsonPropertyName("media_kind")] public string MediaKind { get; set; } = "gradient_card";
    [JsonPropertyName("media_path")] public string MediaPath { get; set; } = "";
    [JsonPropertyName("bg_color")] public string BgColor { get; set; } = "#0c131d";
    [JsonPropertyName("accent_color")] public string AccentColor { get; set; } = "#78b6ff";
    [JsonPropertyName("motion")] public string Motion { get; set; } = "zoom_in";
    [JsonPropertyName("transition")] public string Transition { get; set; } = "fade";
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; } = 3000;
    [JsonPropertyName("caption_text")] public string CaptionText { get; set; } = "";
    [JsonPropertyName("voiceover_path")] public string VoiceoverPath { get; set; } = "";
    [JsonPropertyName("voiceover_url")] public string VoiceoverUrl { get; set; } = "";
    [JsonPropertyName("voiceover_volume")] public int VoiceoverVolume { get; set; } = 100;
    [JsonPropertyName("overlay_path")] public string OverlayPath { get; set; } = "";
    [JsonPropertyName("overlay_url")] public string OverlayUrl { get; set; } = "";
    [JsonPropertyName("overlay_style")] public string OverlayStyle { get; set; } = "none";
    [JsonPropertyName("lower_third_title")] public string LowerThirdTitle { get; set; } = "";
    [JsonPropertyName("lower_third_subtitle")] public string LowerThirdSubtitle { get; set; } = "";
    [JsonPropertyName("trim_start_ms")] public long TrimStartMs { get; set; }
    [JsonPropertyName("trim_end_ms")] public long TrimEndMs { get; set; }
    [JsonPropertyName("sfx_path")] public string SfxPath { get; set; } = "";
    [JsonPropertyName("sfx_url")] public string SfxUrl { get; set; } = "";
    [JsonPropertyName("sfx_volume")] public int SfxVolume { get; set; } = 80;
    [JsonPropertyName("speaker")] public string Speaker { get; set; } = "";
    [JsonPropertyName("lock_visual")] public int LockVisual { get; set; }
    [JsonPropertyName("lock_audio")] public int LockAudio { get; set; }

    public static UpdateShotReq FromShot(ShotItem s) => new()
    {
        OrderIndex = s.OrderIndex,
        Title = s.Title,
        Narration = s.Narration,
        VisualPrompt = s.VisualPrompt,
        MediaKind = s.MediaKind,
        MediaPath = s.MediaPath,
        BgColor = s.BgColor,
        AccentColor = s.AccentColor,
        Motion = s.Motion,
        Transition = s.Transition,
        DurationMs = s.DurationMs,
        CaptionText = s.CaptionText,
        VoiceoverPath = s.VoiceoverPath,
        VoiceoverUrl = s.VoiceoverUrl,
        VoiceoverVolume = s.VoiceoverVolume,
        OverlayPath = s.OverlayPath,
        OverlayUrl = s.OverlayUrl,
        OverlayStyle = s.OverlayStyle,
        LowerThirdTitle = s.LowerThirdTitle,
        LowerThirdSubtitle = s.LowerThirdSubtitle,
        TrimStartMs = s.TrimStartMs,
        TrimEndMs = s.TrimEndMs,
        SfxPath = s.SfxPath,
        SfxUrl = s.SfxUrl,
        SfxVolume = s.SfxVolume,
        Speaker = s.Speaker,
        LockVisual = s.LockVisual,
        LockAudio = s.LockAudio
    };
}

public sealed class ReorderShotsReq
{
    [JsonPropertyName("shot_ids")] public List<long> ShotIds { get; set; } = [];
}

public sealed class RenderJob
{
    [JsonPropertyName("id")] public long Id { get; set; }
    [JsonPropertyName("project_id")] public long ProjectId { get; set; }
    [JsonPropertyName("output_path")] public string OutputPath { get; set; } = "";
    [JsonPropertyName("media_url")] public string MediaUrl { get; set; } = "";
    [JsonPropertyName("status")] public string Status { get; set; } = "";
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; }
    [JsonPropertyName("size_bytes")] public long SizeBytes { get; set; }
}

public sealed class ProjectBundle
{
    [JsonPropertyName("project")] public ProjectSummary Project { get; set; } = new();
    [JsonPropertyName("shots")] public List<ShotItem> Shots { get; set; } = [];
    [JsonPropertyName("renders")] public List<RenderJob> Renders { get; set; } = [];
    [JsonPropertyName("total_duration_ms")] public long TotalDurationMs { get; set; }
    [JsonPropertyName("all_gates_approved")] public bool AllGatesApproved { get; set; }
}

public sealed class ShotTake
{
    [JsonPropertyName("id")] public long Id { get; set; }
    [JsonPropertyName("shot_id")] public long ShotId { get; set; }
    [JsonPropertyName("project_id")] public long ProjectId { get; set; }
    [JsonPropertyName("version")] public long Version { get; set; }
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("narration")] public string Narration { get; set; } = "";
    [JsonPropertyName("visual_prompt")] public string VisualPrompt { get; set; } = "";
    [JsonPropertyName("motion")] public string Motion { get; set; } = "";
    [JsonPropertyName("transition")] public string Transition { get; set; } = "";
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; }
    [JsonPropertyName("provider_used")] public string ProviderUsed { get; set; } = "";
    [JsonPropertyName("created_at")] public long CreatedAt { get; set; }
}

public sealed class DirectorReq
{
    [JsonPropertyName("mode")] public string Mode { get; set; } = "direction";
    [JsonPropertyName("prompt")] public string Prompt { get; set; } = "";
    [JsonPropertyName("harness")] public string Harness { get; set; } = "none";
    [JsonPropertyName("model_id")] public string ModelId { get; set; } = "h66";
    [JsonPropertyName("model_endpoint")] public string ModelEndpoint { get; set; } = "";
    [JsonPropertyName("model_name")] public string ModelName { get; set; } = "";
    [JsonPropertyName("api_key_env")] public string ApiKeyEnv { get; set; } = "";
    [JsonPropertyName("temperature")] public double Temperature { get; set; } = 0.4;
    [JsonPropertyName("timeout_s")] public int TimeoutS { get; set; } = 120;
    [JsonPropertyName("house_style")] public string HouseStyle { get; set; } = "";
    [JsonPropertyName("pacing")] public string Pacing { get; set; } = "hype";
    [JsonPropertyName("style")] public string Style { get; set; } = "cyan";
    [JsonPropertyName("attachments")] public List<string> Attachments { get; set; } = [];
    [JsonPropertyName("auto_voice")] public bool AutoVoice { get; set; } = true;
    [JsonPropertyName("voice_provider")] public string VoiceProvider { get; set; } = "espeak-ng";
    [JsonPropertyName("voice")] public string Voice { get; set; } = "en-us";
    [JsonPropertyName("dry_run")] public bool DryRun { get; set; }
    [JsonPropertyName("skills")] public List<string> Skills { get; set; } = [];
    [JsonPropertyName("use_signature")] public bool UseSignature { get; set; } = true;
}

public sealed class ScriptSceneSpec
{
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("voiceover")] public string Voiceover { get; set; } = "";
    [JsonPropertyName("caption")] public string Caption { get; set; } = "";
    [JsonPropertyName("visual_prompt")] public string VisualPrompt { get; set; } = "";
    [JsonPropertyName("motion")] public string Motion { get; set; } = "zoom_in";
    [JsonPropertyName("transition")] public string Transition { get; set; } = "fade";
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; } = 3500;
}

public sealed class DirectorResp
{
    [JsonPropertyName("ok")] public bool Ok { get; set; }
    [JsonPropertyName("used_model")] public string UsedModel { get; set; } = "";
    [JsonPropertyName("summary")] public string Summary { get; set; } = "";
    [JsonPropertyName("updated_shots")] public long UpdatedShots { get; set; }
    [JsonPropertyName("skipped_locked")] public long SkippedLocked { get; set; }
    [JsonPropertyName("bundle")] public ProjectBundle Bundle { get; set; } = new();
    [JsonPropertyName("batch_id")] public long BatchId { get; set; }
    [JsonPropertyName("dry_run")] public bool DryRun { get; set; }
    [JsonPropertyName("proposed")] public List<ScriptSceneSpec> Proposed { get; set; } = [];
}

public sealed class ApplyDirectorBatchReq
{
    [JsonPropertyName("batch_id")] public long BatchId { get; set; }
    [JsonPropertyName("selected_indices")] public List<int> SelectedIndices { get; set; } = [];
    [JsonPropertyName("auto_voice")] public bool AutoVoice { get; set; } = true;
    [JsonPropertyName("voice_provider")] public string VoiceProvider { get; set; } = "espeak-ng";
    [JsonPropertyName("voice")] public string Voice { get; set; } = "en-us";
}

public sealed class UndoDirectorBatchReq
{
    [JsonPropertyName("batch_id")] public long BatchId { get; set; }
}

public sealed class SkillInfo
{
    [JsonPropertyName("slug")] public string Slug { get; set; } = "";
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("description")] public string Description { get; set; } = "";
    [JsonPropertyName("body")] public string Body { get; set; } = "";
    [JsonPropertyName("source")] public string Source { get; set; } = "builtin";
}

public sealed class EditingSignature
{
    [JsonPropertyName("preferred_transition")] public string PreferredTransition { get; set; } = "cut";
    [JsonPropertyName("preferred_motion")] public string PreferredMotion { get; set; } = "zoom_in";
    [JsonPropertyName("avg_duration_ms")] public long AvgDurationMs { get; set; } = 3500;
    [JsonPropertyName("preferred_voice")] public string PreferredVoice { get; set; } = "en-us";
    [JsonPropertyName("notes")] public string Notes { get; set; } = "";
    [JsonPropertyName("approved_count")] public long ApprovedCount { get; set; }
    [JsonPropertyName("updated_at")] public long UpdatedAt { get; set; }
}

public sealed class MediaLibraryItem
{
    [JsonPropertyName("id")] public long Id { get; set; }
    [JsonPropertyName("project_id")] public long ProjectId { get; set; }
    [JsonPropertyName("project_title")] public string ProjectTitle { get; set; } = "";
    [JsonPropertyName("filename")] public string Filename { get; set; } = "";
    [JsonPropertyName("media_kind")] public string MediaKind { get; set; } = "file";
    [JsonPropertyName("path")] public string Path { get; set; } = "";
    [JsonPropertyName("url")] public string Url { get; set; } = "";
    [JsonPropertyName("tags")] public string Tags { get; set; } = "";
    [JsonPropertyName("transcript")] public string Transcript { get; set; } = "";
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; }
    [JsonPropertyName("size_bytes")] public long SizeBytes { get; set; }
}

public sealed class TranscriptSegment
{
    [JsonPropertyName("shot_id")] public long ShotId { get; set; }
    [JsonPropertyName("order_index")] public long OrderIndex { get; set; }
    [JsonPropertyName("title")] public string Title { get; set; } = "";
    [JsonPropertyName("text")] public string Text { get; set; } = "";
    [JsonPropertyName("start_ms")] public long StartMs { get; set; }
    [JsonPropertyName("end_ms")] public long EndMs { get; set; }
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; }
    [JsonPropertyName("has_audio")] public bool HasAudio { get; set; }
}

public sealed class TranscriptEditReq
{
    [JsonPropertyName("remove_shot_ids")] public List<long> RemoveShotIds { get; set; } = [];
    [JsonPropertyName("strip_fillers")] public bool StripFillers { get; set; }
}

public sealed class LocalModelStatus
{
    [JsonPropertyName("id")] public string Id { get; set; } = "";
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("kind")] public string Kind { get; set; } = "";
    [JsonPropertyName("available")] public bool Available { get; set; }
    [JsonPropertyName("detail")] public string Detail { get; set; } = "";
}

public sealed class ActiveJobInfo
{
    [JsonPropertyName("project_id")] public long ProjectId { get; set; }
    [JsonPropertyName("project_title")] public string ProjectTitle { get; set; } = "";
    [JsonPropertyName("stage")] public string Stage { get; set; } = "";
    [JsonPropertyName("percent")] public int Percent { get; set; }
    [JsonPropertyName("message")] public string Message { get; set; } = "";
    [JsonPropertyName("updated_at")] public long UpdatedAt { get; set; }
}

public sealed class GenerateTtsReq
{
    [JsonPropertyName("provider")] public string Provider { get; set; } = "espeak-ng";
    [JsonPropertyName("voice")] public string Voice { get; set; } = "en-us";
    [JsonPropertyName("auto_fit_duration")] public bool AutoFitDuration { get; set; } = true;
}

public sealed class UploadMediaResp
{
    [JsonPropertyName("path")] public string Path { get; set; } = "";
    [JsonPropertyName("url")] public string Url { get; set; } = "";
    [JsonPropertyName("kind")] public string Kind { get; set; } = "";
    [JsonPropertyName("media_kind")] public string MediaKind { get; set; } = "";
    [JsonPropertyName("filename")] public string Filename { get; set; } = "";
    [JsonPropertyName("size_bytes")] public long SizeBytes { get; set; }
    [JsonPropertyName("duration_ms")] public long DurationMs { get; set; }
}

public sealed class RenderReq
{
    [JsonPropertyName("force_draft")] public bool ForceDraft { get; set; } = true;
    [JsonPropertyName("burn_captions")] public bool BurnCaptions { get; set; } = true;
    [JsonPropertyName("caption_style")] public string CaptionStyle { get; set; } = "ass";
}

public sealed class RenderProgressResp
{
    [JsonPropertyName("project_id")] public long ProjectId { get; set; }
    [JsonPropertyName("stage")] public string Stage { get; set; } = "";
    [JsonPropertyName("percent")] public int Percent { get; set; }
    [JsonPropertyName("current_shot")] public int CurrentShot { get; set; }
    [JsonPropertyName("total_shots")] public int TotalShots { get; set; }
    [JsonPropertyName("message")] public string Message { get; set; } = "";
}

public sealed class OkResp
{
    [JsonPropertyName("ok")] public bool Ok { get; set; }
    [JsonPropertyName("message")] public string Message { get; set; } = "";
}

public sealed class ListModelsResp
{
    [JsonPropertyName("ok")] public bool Ok { get; set; }
    [JsonPropertyName("models")] public List<string> Models { get; set; } = [];
    [JsonPropertyName("message")] public string Message { get; set; } = "";
}

public sealed class McpConfig
{
    [JsonPropertyName("id")] public long Id { get; set; } = 1;
    [JsonPropertyName("policy_mode")] public string PolicyMode { get; set; } = "auto";
    [JsonPropertyName("allow_cloud_providers")] public int AllowCloudProviders { get; set; } = 1;
    [JsonPropertyName("allow_destructive")] public int AllowDestructive { get; set; } = 1;
    [JsonPropertyName("default_tts_provider")] public string DefaultTtsProvider { get; set; } = "espeak-ng";
    [JsonPropertyName("default_tts_voice")] public string DefaultTtsVoice { get; set; } = "en-us";
    [JsonPropertyName("default_media_provider")] public string DefaultMediaProvider { get; set; } = "local-procedural";
    [JsonPropertyName("default_stock_provider")] public string DefaultStockProvider { get; set; } = "nasa";
}

public sealed class StudioSettingsWrapper
{
    public JsonObject Raw { get; set; } = new();

    public string HouseStyle
    {
        get => Raw["houseStyle"]?.GetValue<string>() ?? "";
        set => Raw["houseStyle"] = value;
    }

    public string OutDir
    {
        get => Raw["outDir"]?.GetValue<string>() ?? "";
        set => Raw["outDir"] = value;
    }

    public string OutFormat
    {
        get => Raw["outFormat"]?.GetValue<string>() ?? "MP4 (H.264 / AAC)";
        set => Raw["outFormat"] = value;
    }

    public bool McpEnabled
    {
        get => Raw["mcpEnabled"]?.GetValue<bool>() ?? true;
        set => Raw["mcpEnabled"] = value;
    }
}

public sealed class DirectorModelChoice
{
    public string Harness { get; set; } = "none";
    public string ModelId { get; set; } = "h66";
    public string Endpoint { get; set; } = "http://100.112.198.119:8090/v1/chat/completions";
    public string ModelName { get; set; } = "qwen4:35b-a3b";
    public string ApiKeyEnv { get; set; } = "";
    public double Temperature { get; set; } = 0.4;
    public int TimeoutS { get; set; } = 120;
    public bool AutoVoice { get; set; } = true;
    public string VoiceProvider { get; set; } = "espeak-ng";
    public string Voice { get; set; } = "en-us";

    public string SummaryLine =>
        $"{(Harness == "none" ? "Direct" : Harness)} · {ModelId} · {(string.IsNullOrWhiteSpace(ModelName) ? "default" : ModelName)} · VO {(AutoVoice ? "ON" : "OFF")}";
}

public sealed class LocalFileEntry
{
    public string FileName { get; set; } = "";
    public string FullPath { get; set; } = "";
    public string RemotePath { get; set; } = "";
    public string MediaKind { get; set; } = "file";
    public long SizeBytes { get; set; }
}
