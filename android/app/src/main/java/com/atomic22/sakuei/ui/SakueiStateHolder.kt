package com.atomic22.sakuei.ui

import com.atomic22.sakuei.data.DirectorRequest
import com.atomic22.sakuei.data.DirectorResponse
import com.atomic22.sakuei.data.EditingSignature
import com.atomic22.sakuei.data.LocalModelStatus
import com.atomic22.sakuei.data.McpConfig
import com.atomic22.sakuei.data.MediaLibraryItem
import com.atomic22.sakuei.data.ProjectBundle
import com.atomic22.sakuei.data.ProjectSummary
import com.atomic22.sakuei.data.RenderProgress
import com.atomic22.sakuei.data.SakueiApiClient
import com.atomic22.sakuei.data.ShotItem
import com.atomic22.sakuei.data.ShotTake
import com.atomic22.sakuei.data.SkillInfo
import com.atomic22.sakuei.data.StudioSettingsState
import com.atomic22.sakuei.data.TranscriptSegment
import com.atomic22.sakuei.data.UploadedFileItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SakueiTab(val label: String) {
    Preview("Preview"),
    Shots("Shots"),
    Director("Director"),
    Files("Files")
}

data class SakueiUiState(
    val serverUrl: String = "",
    val version: String = "0.10.0",
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val activeTab: SakueiTab = SakueiTab.Shots,
    val projects: List<ProjectSummary> = emptyList(),
    val activeBundle: ProjectBundle? = null,
    val selectedShotIndex: Int = 0,
    val isPlaying: Boolean = false,
    val playheadMs: Long = 0L,
    val timelineZoom: Float = 1.0f,
    val isRendering: Boolean = false,
    val renderProgress: RenderProgress? = null,
    val directorMode: String = "direction",
    val directorPrompt: String = "",
    val directorConfig: DirectorRequest = DirectorRequest(),
    val directorBusy: Boolean = false,
    val lastDirectorResult: DirectorResponse? = null,
    val reviewDiff: Boolean = false,
    val selectedProposalIndices: Set<Int> = emptySet(),
    val lastBatchId: Long = 0L,
    val availableSkills: List<SkillInfo> = emptyList(),
    val selectedSkills: List<String> = emptyList(),
    val editingSignature: EditingSignature = EditingSignature(),
    val localModels: List<LocalModelStatus> = emptyList(),
    val mediaLibrary: List<MediaLibraryItem> = emptyList(),
    val libraryQuery: String = "",
    val filesSubTab: String = "project",
    val transcript: List<TranscriptSegment> = emptyList(),
    val markedRemoveShots: Set<Long> = emptySet(),
    val isRecordingVo: Boolean = false,
    val proMode: Boolean = false,
    val attachedFiles: List<String> = emptyList(),
    val uploadedFiles: List<UploadedFileItem> = emptyList(),
    val shotTakes: List<ShotTake> = emptyList(),
    val takesShotTitle: String? = null,
    val studioSettings: StudioSettingsState = StudioSettingsState(),
    val mcpConfig: McpConfig = McpConfig(),
    val discoveredModels: List<String> = emptyList(),
    val modelTestStatus: String? = null,
    val exportedFcpxmlPreview: String? = null,
    val statusMessage: String? = null
) {
    val activeShot: ShotItem?
        get() = activeBundle?.shots?.getOrNull(selectedShotIndex)

    val totalDurationMs: Long
        get() = activeBundle?.let { b ->
            maxOf(b.totalDurationMs, b.shots.sumOf { it.durationMs })
        } ?: 0L
}

class SakueiStateHolder(
    private val api: SakueiApiClient,
    private val scope: CoroutineScope,
    initialUrl: String
) {
    private val _state = MutableStateFlow(SakueiUiState(serverUrl = initialUrl))
    val state: StateFlow<SakueiUiState> = _state.asStateFlow()

    private var playJob: Job? = null
    private var pollJob: Job? = null

    fun refreshAll() {
        scope.launch {
            _state.update { it.copy(isLoading = true, statusMessage = null) }
            try {
                val health = api.getHealth()
                val projects = api.listProjects()
                _state.update {
                    it.copy(
                        isConnected = health.ok,
                        version = health.version,
                        projects = projects,
                        isLoading = false
                    )
                }
                val targetId = _state.value.activeBundle?.project?.id ?: projects.firstOrNull()?.id
                if (targetId != null) loadProject(targetId)
                runCatching { api.getStudioSettings() }.onSuccess { s ->
                    _state.update { it.copy(studioSettings = s) }
                }
                runCatching { api.getMcpConfig() }.onSuccess { m ->
                    _state.update { it.copy(mcpConfig = m) }
                }
                runCatching { api.listSkills() }.onSuccess { sk ->
                    _state.update { it.copy(availableSkills = sk) }
                }
                runCatching { api.getSignature() }.onSuccess { sig ->
                    _state.update { it.copy(editingSignature = sig) }
                }
                runCatching { api.getLocalModels() }.onSuccess { lm ->
                    _state.update { it.copy(localModels = lm) }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isConnected = false,
                        isLoading = false,
                        statusMessage = "Offline: ${e.message}"
                    )
                }
            }
        }
    }

    fun onServerUrlChanged(url: String) {
        _state.update { it.copy(serverUrl = url) }
        refreshAll()
    }

    fun selectTab(tab: SakueiTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun clearStatus() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun loadProject(id: Long) {
        scope.launch {
            try {
                val bundle = api.getProject(id)
                _state.update {
                    val idx = it.selectedShotIndex.coerceIn(0, (bundle.shots.size - 1).coerceAtLeast(0))
                    it.copy(activeBundle = bundle, selectedShotIndex = idx, playheadMs = 0L)
                }
            } catch (e: Exception) {
                _state.update { it.copy(statusMessage = "Load project failed: ${e.message}") }
            }
        }
    }

    fun selectShot(index: Int) {
        val shots = _state.value.activeBundle?.shots ?: return
        val clamped = index.coerceIn(0, (shots.size - 1).coerceAtLeast(0))
        val startMs = shots.take(clamped).sumOf { it.durationMs }
        _state.update { it.copy(selectedShotIndex = clamped, playheadMs = startMs) }
    }

    fun seekTo(ms: Long) {
        val shots = _state.value.activeBundle?.shots ?: return
        val total = shots.sumOf { it.durationMs }.coerceAtLeast(1L)
        val clamped = ms.coerceIn(0L, total)
        var acc = 0L
        var target = 0
        for (i in shots.indices) {
            acc += shots[i].durationMs
            if (clamped < acc || i == shots.lastIndex) {
                target = i
                break
            }
        }
        _state.update { it.copy(playheadMs = clamped, selectedShotIndex = target) }
    }

    fun togglePlay() {
        val next = !_state.value.isPlaying
        _state.update { it.copy(isPlaying = next) }
        playJob?.cancel()
        if (next) {
            playJob = scope.launch {
                while (_state.value.isPlaying) {
                    delay(80L)
                    val total = _state.value.totalDurationMs.coerceAtLeast(1L)
                    val nextMs = _state.value.playheadMs + 80L
                    if (nextMs >= total) {
                        seekTo(0L)
                        _state.update { it.copy(isPlaying = false) }
                    } else {
                        seekTo(nextMs)
                    }
                }
            }
        }
    }

    fun adjustZoom() {
        _state.update {
            val next = if (it.timelineZoom >= 2.0f) 0.8f else it.timelineZoom + 0.4f
            it.copy(timelineZoom = next)
        }
    }

    fun toggleLock(shot: ShotItem, visual: Boolean) {
        val pid = _state.value.activeBundle?.project?.id ?: return
        val updated = if (visual) {
            shot.copy(lockVisual = if (shot.lockVisual == 0) 1 else 0)
        } else {
            shot.copy(lockAudio = if (shot.lockAudio == 0) 1 else 0)
        }
        scope.launch {
            runCatching { api.updateShot(pid, updated) }
                .onSuccess { loadProject(pid) }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Lock failed: ${e.message}") } }
        }
    }

    fun moveShot(index: Int, delta: Int) {
        val bundle = _state.value.activeBundle ?: return
        val target = index + delta
        if (target !in bundle.shots.indices) return
        val ids = bundle.shots.map { it.id }.toMutableList()
        val tmp = ids[index]
        ids[index] = ids[target]
        ids[target] = tmp
        scope.launch {
            runCatching { api.reorderShots(bundle.project.id, ids) }
                .onSuccess {
                    _state.update { it.copy(selectedShotIndex = target) }
                    loadProject(bundle.project.id)
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Reorder failed: ${e.message}") } }
        }
    }

    fun updateShotText(shot: ShotItem, narration: String, caption: String) {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            runCatching { api.updateShot(pid, shot.copy(narration = narration, captionText = caption)) }
                .onSuccess {
                    loadProject(pid)
                    _state.update { it.copy(statusMessage = "Shot updated") }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Update failed: ${e.message}") } }
        }
    }

    fun generateTts(shot: ShotItem) {
        val pid = _state.value.activeBundle?.project?.id ?: return
        val cfg = _state.value.directorConfig
        scope.launch {
            _state.update { it.copy(statusMessage = "Generating TTS for ${shot.title}...") }
            runCatching { api.generateTts(pid, shot.id, cfg.voiceProvider, cfg.voice) }
                .onSuccess {
                    loadProject(pid)
                    _state.update { it.copy(statusMessage = "TTS ready") }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "TTS failed: ${e.message}") } }
        }
    }

    fun deleteShot(shot: ShotItem) {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            runCatching { api.deleteShot(pid, shot.id) }
                .onSuccess { loadProject(pid) }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Delete failed: ${e.message}") } }
        }
    }

    fun addShot() {
        val bundle = _state.value.activeBundle ?: return
        scope.launch {
            runCatching {
                api.createShot(bundle.project.id, "Shot ${bundle.shots.size + 1}", "New narration line.", 3500L)
            }.onSuccess { loadProject(bundle.project.id) }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Add shot failed: ${e.message}") } }
        }
    }

    fun openTakes(shot: ShotItem) {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            runCatching { api.getShotTakes(pid, shot.id) }
                .onSuccess { takes ->
                    _state.update { it.copy(shotTakes = takes, takesShotTitle = shot.title) }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Takes failed: ${e.message}") } }
        }
    }

    fun closeTakes() {
        _state.update { it.copy(shotTakes = emptyList(), takesShotTitle = null) }
    }

    fun restoreTake(take: ShotTake) {
        scope.launch {
            runCatching { api.restoreTake(take.projectId, take.shotId, take.id) }
                .onSuccess {
                    closeTakes()
                    loadProject(take.projectId)
                    _state.update { it.copy(statusMessage = "Restored take v${take.version}") }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Restore failed: ${e.message}") } }
        }
    }

    fun setDirectorMode(mode: String) {
        _state.update { it.copy(directorMode = mode) }
    }

    fun setDirectorPrompt(prompt: String) {
        _state.update { it.copy(directorPrompt = prompt) }
    }

    fun updateDirectorConfig(cfg: DirectorRequest) {
        _state.update { it.copy(directorConfig = cfg) }
    }

    fun toggleAttachFile(path: String) {
        _state.update {
            val next = if (it.attachedFiles.contains(path)) it.attachedFiles - path else it.attachedFiles + path
            it.copy(attachedFiles = next)
        }
    }

    fun runDirector() {
        val bundle = _state.value.activeBundle ?: return
        val prompt = _state.value.directorPrompt.trim().ifEmpty { bundle.project.brief }
        if (prompt.isEmpty()) {
            _state.update { it.copy(statusMessage = "Enter a Director prompt first") }
            return
        }
        val req = _state.value.directorConfig.copy(
            mode = _state.value.directorMode,
            prompt = prompt,
            houseStyle = _state.value.studioSettings.houseStyle,
            attachments = _state.value.attachedFiles,
            skills = _state.value.selectedSkills,
            dryRun = _state.value.reviewDiff
        )
        scope.launch {
            _state.update { it.copy(directorBusy = true) }
            runCatching { api.directProject(bundle.project.id, req) }
                .onSuccess { resp ->
                    _state.update {
                        it.copy(
                            directorBusy = false,
                            lastDirectorResult = resp,
                            lastBatchId = resp.batchId,
                            selectedProposalIndices = resp.proposed.indices.toSet(),
                            activeBundle = if (resp.dryRun) it.activeBundle else (resp.bundle ?: it.activeBundle),
                            statusMessage = if (resp.dryRun) "Review ${resp.proposed.size} proposed shot(s)" else "Updated ${resp.updatedShots} shot(s) via ${resp.usedModel}"
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(directorBusy = false, statusMessage = "Direct failed: ${e.message}")
                    }
                }
        }
    }

    fun testModel() {
        scope.launch {
            _state.update { it.copy(modelTestStatus = "Testing...") }
            runCatching { api.testModel(_state.value.directorConfig) }
                .onSuccess { r -> _state.update { it.copy(modelTestStatus = r.message) } }
                .onFailure { e -> _state.update { it.copy(modelTestStatus = "Error: ${e.message}") } }
        }
    }

    fun discoverModels() {
        scope.launch {
            _state.update { it.copy(modelTestStatus = "Listing models...") }
            runCatching { api.listModels(_state.value.directorConfig) }
                .onSuccess { r ->
                    _state.update {
                        it.copy(
                            discoveredModels = r.models,
                            modelTestStatus = if (r.ok) "Found ${r.models.size} model(s)" else r.message
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(modelTestStatus = "Error: ${e.message}") } }
        }
    }

    fun uploadFile(filename: String, bytes: ByteArray) {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            _state.update { it.copy(statusMessage = "Uploading $filename...") }
            runCatching { api.uploadFile(pid, filename, bytes) }
                .onSuccess { res ->
                    _state.update {
                        it.copy(
                            uploadedFiles = it.uploadedFiles + UploadedFileItem(
                                name = filename,
                                remotePath = res.path,
                                mediaKind = res.mediaKind,
                                sizeBytes = res.sizeBytes
                            ),
                            statusMessage = "Uploaded $filename"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Upload failed: ${e.message}") } }
        }
    }

    fun startRender() {
        val pid = _state.value.activeBundle?.project?.id ?: return
        if (_state.value.isRendering) return
        _state.update { it.copy(isRendering = true, renderProgress = RenderProgress(pid, "starting", 0, 0, 0, "Starting render...")) }
        pollJob?.cancel()
        pollJob = scope.launch {
            while (_state.value.isRendering) {
                delay(1200L)
                runCatching { api.getRenderProgress(pid) }.onSuccess { p ->
                    _state.update { it.copy(renderProgress = p) }
                }
            }
        }
        scope.launch {
            runCatching { api.renderProject(pid) }
                .onSuccess {
                    pollJob?.cancel()
                    _state.update {
                        it.copy(
                            isRendering = false,
                            renderProgress = null,
                            statusMessage = "Render complete!"
                        )
                    }
                    loadProject(pid)
                }
                .onFailure { e ->
                    pollJob?.cancel()
                    _state.update {
                        it.copy(
                            isRendering = false,
                            renderProgress = null,
                            statusMessage = "Render failed: ${e.message}"
                        )
                    }
                }
        }
    }

    fun exportFcpxml() {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            runCatching { api.exportFcpxml(pid) }
                .onSuccess { xml ->
                    _state.update {
                        it.copy(
                            exportedFcpxmlPreview = xml.take(800),
                            statusMessage = "Exported FCPXML (${xml.length} bytes)"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Export failed: ${e.message}") } }
        }
    }

    fun dismissFcpxml() {
        _state.update { it.copy(exportedFcpxmlPreview = null) }
    }

    fun saveSettings(settings: StudioSettingsState, mcp: McpConfig) {
        scope.launch {
            runCatching {
                val s = api.saveStudioSettings(settings)
                val m = api.saveMcpConfig(mcp)
                Pair(s, m)
            }.onSuccess { (s, m) ->
                _state.update { it.copy(studioSettings = s, mcpConfig = m, statusMessage = "Settings saved") }
            }.onFailure { e ->
                _state.update { it.copy(statusMessage = "Save failed: ${e.message}") }
            }
        }
    }

    fun shotMediaUrl(shot: ShotItem): String {
        val pid = _state.value.activeBundle?.project?.id ?: return ""
        return api.shotMediaUrl(pid, shot.id)
    }

    fun setReviewDiff(enabled: Boolean) {
        _state.update { it.copy(reviewDiff = enabled) }
    }

    fun toggleProposalIndex(index: Int) {
        _state.update {
            val next = if (it.selectedProposalIndices.contains(index)) {
                it.selectedProposalIndices - index
            } else {
                it.selectedProposalIndices + index
            }
            it.copy(selectedProposalIndices = next)
        }
    }

    fun applyProposedBatch() {
        val pid = _state.value.activeBundle?.project?.id ?: return
        val batchId = _state.value.lastBatchId
        if (batchId <= 0L) return
        val selected = _state.value.selectedProposalIndices.sorted()
        val cfg = _state.value.directorConfig
        scope.launch {
            _state.update { it.copy(directorBusy = true) }
            runCatching {
                api.applyDirectorBatch(pid, batchId, selected, cfg.autoVoice, cfg.voiceProvider, cfg.voice)
            }.onSuccess { resp ->
                _state.update {
                    it.copy(
                        directorBusy = false,
                        lastDirectorResult = resp,
                        activeBundle = resp.bundle ?: it.activeBundle,
                        statusMessage = resp.summary
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(directorBusy = false, statusMessage = "Apply failed: ${e.message}") }
            }
        }
    }

    fun undoLastBatch() {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            runCatching { api.undoDirectorBatch(pid, _state.value.lastBatchId) }
                .onSuccess { bundle ->
                    _state.update {
                        it.copy(activeBundle = bundle, lastBatchId = 0L, statusMessage = "Reverted last batch")
                    }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Undo failed: ${e.message}") } }
        }
    }

    fun toggleSkill(slug: String) {
        _state.update {
            val next = if (it.selectedSkills.contains(slug)) it.selectedSkills - slug else it.selectedSkills + slug
            it.copy(selectedSkills = next)
        }
    }

    fun resetSignature() {
        scope.launch {
            runCatching { api.resetSignature() }
                .onSuccess { sig ->
                    _state.update { it.copy(editingSignature = sig, statusMessage = "Signature reset") }
                }
        }
    }

    fun setProMode(enabled: Boolean) {
        _state.update { it.copy(proMode = enabled) }
    }

    fun setFilesSubTab(tab: String) {
        _state.update { it.copy(filesSubTab = tab) }
        if (tab == "library") searchLibrary(_state.value.libraryQuery)
    }

    fun searchLibrary(query: String) {
        _state.update { it.copy(libraryQuery = query) }
        scope.launch {
            runCatching { api.searchMediaLibrary(query) }
                .onSuccess { items -> _state.update { it.copy(mediaLibrary = items) } }
        }
    }

    fun loadTranscript() {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            runCatching { api.getTranscript(pid) }
                .onSuccess { segs -> _state.update { it.copy(transcript = segs, markedRemoveShots = emptySet()) } }
        }
    }

    fun toggleRemoveShotInTranscript(shotId: Long) {
        _state.update {
            val next = if (it.markedRemoveShots.contains(shotId)) it.markedRemoveShots - shotId else it.markedRemoveShots + shotId
            it.copy(markedRemoveShots = next)
        }
    }

    fun applyTranscriptCut(stripFillers: Boolean) {
        val pid = _state.value.activeBundle?.project?.id ?: return
        scope.launch {
            runCatching { api.editTranscript(pid, _state.value.markedRemoveShots.toList(), stripFillers) }
                .onSuccess { bundle ->
                    _state.update { it.copy(activeBundle = bundle, markedRemoveShots = emptySet(), statusMessage = "Transcript cut applied") }
                    loadTranscript()
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Transcript edit failed: ${e.message}") } }
        }
    }

    fun trimActiveShotSilence() {
        val pid = _state.value.activeBundle?.project?.id ?: return
        val shot = _state.value.activeShot ?: return
        scope.launch {
            runCatching { api.trimShotSilence(pid, shot.id) }
                .onSuccess {
                    loadProject(pid)
                    _state.update { it.copy(statusMessage = "Trimmed silence on ${shot.title}") }
                }
                .onFailure { e -> _state.update { it.copy(statusMessage = "Trim failed: ${e.message}") } }
        }
    }

    fun setRecordingVo(recording: Boolean) {
        _state.update { it.copy(isRecordingVo = recording) }
    }
}
