using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;
using Sakuei.WinUI.Models;

namespace Sakuei.WinUI.Services;

public sealed class SakueiApiClient
{
    private readonly HttpClient _http;
    private static readonly JsonSerializerOptions JsonOpts = new()
    {
        PropertyNameCaseInsensitive = true
    };

    public string BaseUrl { get; private set; }

    public SakueiApiClient(string baseUrl)
    {
        BaseUrl = baseUrl.TrimEnd('/');
        _http = new HttpClient { Timeout = TimeSpan.FromSeconds(150) };
    }

    public string GetShotMediaUrl(long projectId, long shotId) =>
        $"{BaseUrl}/api/projects/{projectId}/shots/{shotId}/media";

    public string GetAbsoluteMediaUrl(string relativeOrFull)
    {
        if (string.IsNullOrWhiteSpace(relativeOrFull)) return "";
        if (relativeOrFull.StartsWith("http://", StringComparison.OrdinalIgnoreCase) ||
            relativeOrFull.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            return relativeOrFull;
        return $"{BaseUrl}/{relativeOrFull.TrimStart('/')}";
    }

    public async Task<HealthResp> GetHealthAsync(CancellationToken ct = default) =>
        await GetJsonAsync<HealthResp>("/api/health", ct);

    public async Task<List<ProjectSummary>> ListProjectsAsync(CancellationToken ct = default) =>
        await GetJsonAsync<List<ProjectSummary>>("/api/projects", ct);

    public async Task<ProjectBundle> GetProjectAsync(long id, CancellationToken ct = default) =>
        await GetJsonAsync<ProjectBundle>($"/api/projects/{id}", ct);

    public async Task<ProjectBundle> CreateProjectAsync(CreateProjectReq req, CancellationToken ct = default) =>
        await SendJsonAsync<CreateProjectReq, ProjectBundle>(HttpMethod.Post, "/api/projects", req, ct);

    public async Task<ProjectSummary> UpdateProjectAsync(long id, UpdateProjectReq req, CancellationToken ct = default) =>
        await SendJsonAsync<UpdateProjectReq, ProjectSummary>(HttpMethod.Put, $"/api/projects/{id}", req, ct);

    public async Task DeleteProjectAsync(long id, CancellationToken ct = default)
    {
        using var resp = await _http.DeleteAsync($"{BaseUrl}/api/projects/{id}", ct);
        resp.EnsureSuccessStatusCode();
    }

    public async Task<DirectorResp> DirectProjectAsync(long projectId, DirectorReq req, CancellationToken ct = default) =>
        await SendJsonAsync<DirectorReq, DirectorResp>(HttpMethod.Post, $"/api/projects/{projectId}/direct", req, ct);

    public async Task<ShotItem> CreateShotAsync(long projectId, CreateShotReq req, CancellationToken ct = default) =>
        await SendJsonAsync<CreateShotReq, ShotItem>(HttpMethod.Post, $"/api/projects/{projectId}/shots", req, ct);

    public async Task<ShotItem> UpdateShotAsync(long projectId, long shotId, UpdateShotReq req, CancellationToken ct = default) =>
        await SendJsonAsync<UpdateShotReq, ShotItem>(HttpMethod.Put, $"/api/projects/{projectId}/shots/{shotId}", req, ct);

    public async Task DeleteShotAsync(long projectId, long shotId, CancellationToken ct = default)
    {
        using var resp = await _http.DeleteAsync($"{BaseUrl}/api/projects/{projectId}/shots/{shotId}", ct);
        resp.EnsureSuccessStatusCode();
    }

    public async Task<List<ShotItem>> ReorderShotsAsync(long projectId, List<long> shotIds, CancellationToken ct = default) =>
        await SendJsonAsync<ReorderShotsReq, List<ShotItem>>(
            HttpMethod.Post,
            $"/api/projects/{projectId}/reorder-shots",
            new ReorderShotsReq { ShotIds = shotIds },
            ct);

    public async Task<List<ShotTake>> GetShotTakesAsync(long projectId, long shotId, CancellationToken ct = default) =>
        await GetJsonAsync<List<ShotTake>>($"/api/projects/{projectId}/shots/{shotId}/takes", ct);

    public async Task<ShotItem> RestoreShotTakeAsync(long projectId, long shotId, long takeId, CancellationToken ct = default) =>
        await SendJsonAsync<object, ShotItem>(
            HttpMethod.Post,
            $"/api/projects/{projectId}/shots/{shotId}/takes/{takeId}/restore",
            new { },
            ct);

    public async Task<ShotItem> GenerateShotTtsAsync(long projectId, long shotId, GenerateTtsReq req, CancellationToken ct = default) =>
        await SendJsonAsync<GenerateTtsReq, ShotItem>(HttpMethod.Post, $"/api/projects/{projectId}/shots/{shotId}/tts", req, ct);

    public async Task<UploadMediaResp> UploadFileAsync(long projectId, string filePath, CancellationToken ct = default)
    {
        var bytes = await File.ReadAllBytesAsync(filePath, ct);
        using var content = new ByteArrayContent(bytes);
        content.Headers.ContentType = new MediaTypeHeaderValue("application/octet-stream");
        using var req = new HttpRequestMessage(HttpMethod.Post, $"{BaseUrl}/api/projects/{projectId}/upload")
        {
            Content = content
        };
        req.Headers.Add("x-sakuei-filename", Path.GetFileName(filePath));
        using var resp = await _http.SendAsync(req, ct);
        resp.EnsureSuccessStatusCode();
        var body = await resp.Content.ReadAsStringAsync(ct);
        return JsonSerializer.Deserialize<UploadMediaResp>(body, JsonOpts) ?? new UploadMediaResp();
    }

    public async Task<RenderJob> RenderProjectAsync(long projectId, RenderReq req, CancellationToken ct = default) =>
        await SendJsonAsync<RenderReq, RenderJob>(HttpMethod.Post, $"/api/projects/{projectId}/render", req, ct);

    public async Task<RenderProgressResp> GetRenderProgressAsync(long projectId, CancellationToken ct = default) =>
        await GetJsonAsync<RenderProgressResp>($"/api/projects/{projectId}/render-progress", ct);

    public async Task<string> ExportFcpxmlAsync(long projectId, CancellationToken ct = default)
    {
        using var resp = await _http.GetAsync($"{BaseUrl}/api/projects/{projectId}/export/fcpxml", ct);
        resp.EnsureSuccessStatusCode();
        return await resp.Content.ReadAsStringAsync(ct);
    }

    public async Task<StudioSettingsWrapper> GetStudioSettingsAsync(CancellationToken ct = default)
    {
        var text = await _http.GetStringAsync($"{BaseUrl}/api/studio/settings", ct);
        var node = JsonNode.Parse(text) as JsonObject ?? new JsonObject();
        return new StudioSettingsWrapper { Raw = node };
    }

    public async Task<StudioSettingsWrapper> SaveStudioSettingsAsync(StudioSettingsWrapper settings, CancellationToken ct = default)
    {
        var json = settings.Raw.ToJsonString();
        using var content = new StringContent(json, Encoding.UTF8, "application/json");
        using var resp = await _http.PutAsync($"{BaseUrl}/api/studio/settings", content, ct);
        resp.EnsureSuccessStatusCode();
        var body = await resp.Content.ReadAsStringAsync(ct);
        var node = JsonNode.Parse(body) as JsonObject ?? settings.Raw;
        return new StudioSettingsWrapper { Raw = node };
    }

    public async Task<OkResp> TestModelAsync(DirectorReq req, CancellationToken ct = default) =>
        await SendJsonAsync<DirectorReq, OkResp>(HttpMethod.Post, "/api/studio/test-model", req, ct);

    public async Task<ListModelsResp> ListModelsAsync(DirectorReq req, CancellationToken ct = default) =>
        await SendJsonAsync<DirectorReq, ListModelsResp>(HttpMethod.Post, "/api/studio/list-models", req, ct);

    public async Task<McpConfig> GetMcpConfigAsync(CancellationToken ct = default) =>
        await GetJsonAsync<McpConfig>("/api/mcp/config", ct);

    public async Task<McpConfig> SaveMcpConfigAsync(McpConfig cfg, CancellationToken ct = default) =>
        await SendJsonAsync<McpConfig, McpConfig>(HttpMethod.Put, "/api/mcp/config", cfg, ct);

    public async Task<DirectorResp> ApplyDirectorBatchAsync(long projectId, ApplyDirectorBatchReq req, CancellationToken ct = default) =>
        await SendJsonAsync<ApplyDirectorBatchReq, DirectorResp>(HttpMethod.Post, $"/api/projects/{projectId}/director/apply", req, ct);

    public async Task<ProjectBundle> UndoDirectorBatchAsync(long projectId, long batchId = 0, CancellationToken ct = default) =>
        await SendJsonAsync<UndoDirectorBatchReq, ProjectBundle>(
            HttpMethod.Post,
            $"/api/projects/{projectId}/director/undo",
            new UndoDirectorBatchReq { BatchId = batchId },
            ct);

    public async Task<List<SkillInfo>> ListSkillsAsync(CancellationToken ct = default) =>
        await GetJsonAsync<List<SkillInfo>>("/api/skills", ct);

    public async Task<EditingSignature> GetSignatureAsync(CancellationToken ct = default) =>
        await GetJsonAsync<EditingSignature>("/api/studio/signature", ct);

    public async Task<EditingSignature> SaveSignatureAsync(EditingSignature sig, CancellationToken ct = default) =>
        await SendJsonAsync<EditingSignature, EditingSignature>(HttpMethod.Put, "/api/studio/signature", sig, ct);

    public async Task<EditingSignature> ResetSignatureAsync(CancellationToken ct = default)
    {
        using var resp = await _http.DeleteAsync($"{BaseUrl}/api/studio/signature", ct);
        resp.EnsureSuccessStatusCode();
        var body = await resp.Content.ReadAsStringAsync(ct);
        return JsonSerializer.Deserialize<EditingSignature>(body, JsonOpts) ?? new EditingSignature();
    }

    public async Task<List<MediaLibraryItem>> SearchMediaLibraryAsync(string query = "", string kind = "", CancellationToken ct = default) =>
        await GetJsonAsync<List<MediaLibraryItem>>(
            $"/api/media/library?q={Uri.EscapeDataString(query)}&kind={Uri.EscapeDataString(kind)}",
            ct);

    public async Task<List<TranscriptSegment>> GetTranscriptAsync(long projectId, CancellationToken ct = default) =>
        await GetJsonAsync<List<TranscriptSegment>>($"/api/projects/{projectId}/transcript", ct);

    public async Task<ProjectBundle> EditTranscriptAsync(long projectId, TranscriptEditReq req, CancellationToken ct = default) =>
        await SendJsonAsync<TranscriptEditReq, ProjectBundle>(HttpMethod.Post, $"/api/projects/{projectId}/transcript/edit", req, ct);

    public async Task<ShotItem> TrimShotSilenceAsync(long projectId, long shotId, CancellationToken ct = default) =>
        await SendJsonAsync<object, ShotItem>(HttpMethod.Post, $"/api/projects/{projectId}/shots/{shotId}/trim-silence", new { }, ct);

    public async Task<List<LocalModelStatus>> GetLocalModelsAsync(CancellationToken ct = default) =>
        await GetJsonAsync<List<LocalModelStatus>>("/api/studio/local-models", ct);

    public async Task<List<ActiveJobInfo>> GetJobsAsync(CancellationToken ct = default) =>
        await GetJsonAsync<List<ActiveJobInfo>>("/api/jobs", ct);

    private async Task<T> GetJsonAsync<T>(string path, CancellationToken ct)
    {
        using var resp = await _http.GetAsync($"{BaseUrl}{path}", ct);
        resp.EnsureSuccessStatusCode();
        var body = await resp.Content.ReadAsStringAsync(ct);
        return JsonSerializer.Deserialize<T>(body, JsonOpts)
               ?? throw new InvalidOperationException($"Empty JSON response from {path}");
    }

    private async Task<TOut> SendJsonAsync<TIn, TOut>(HttpMethod method, string path, TIn payload, CancellationToken ct)
    {
        var json = JsonSerializer.Serialize(payload, JsonOpts);
        using var req = new HttpRequestMessage(method, $"{BaseUrl}{path}")
        {
            Content = new StringContent(json, Encoding.UTF8, "application/json")
        };
        using var resp = await _http.SendAsync(req, ct);
        resp.EnsureSuccessStatusCode();
        var body = await resp.Content.ReadAsStringAsync(ct);
        return JsonSerializer.Deserialize<TOut>(body, JsonOpts)
               ?? throw new InvalidOperationException($"Empty JSON response from {path}");
    }
}
