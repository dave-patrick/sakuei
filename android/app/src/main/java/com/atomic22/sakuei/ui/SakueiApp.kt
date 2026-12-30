package com.atomic22.sakuei.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.atomic22.sakuei.R
import com.atomic22.sakuei.data.DirectorRequest
import com.atomic22.sakuei.data.ShotItem
import com.atomic22.sakuei.ui.theme.SakueiColors
import java.util.Locale

@Composable
fun SakueiApp(
    holder: SakueiStateHolder,
    onPickFile: () -> Unit,
    onToggleRecordVo: () -> Unit,
    onOpenLanDiscovery: () -> Unit,
    onSaveServerUrl: (String) -> Unit
) {
    val state by holder.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            holder.clearStatus()
        }
    }

    Scaffold(
        containerColor = SakueiColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SakueiTopBar(
                state = state,
                onSelectProject = { holder.loadProject(it) },
                onOpenSettings = { showSettingsDialog = true }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { holder.startRender() },
                containerColor = SakueiColors.PrimaryBlueContainer,
                contentColor = SakueiColors.OnPrimaryDark,
                shape = RoundedCornerShape(16.dp),
                icon = {
                    if (state.isRendering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = SakueiColors.OnPrimaryDark
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Render")
                    }
                },
                text = {
                    Text(
                        text = if (state.isRendering) "${state.renderProgress?.percent ?: 0}%" else "Render",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF141821),
                tonalElevation = 0.dp
            ) {
                val items = listOf(
                    Triple(SakueiTab.Preview, Icons.Default.Videocam, "Preview"),
                    Triple(SakueiTab.Shots, Icons.Default.VideoLibrary, "Shots"),
                    Triple(SakueiTab.Director, Icons.Default.AutoAwesome, "Director"),
                    Triple(SakueiTab.Files, Icons.Default.Folder, "Files")
                )
                items.forEach { (tab, icon, label) ->
                    NavigationBarItem(
                        selected = state.activeTab == tab,
                        onClick = { holder.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SakueiColors.PrimaryBlue,
                            selectedTextColor = SakueiColors.PrimaryBlue,
                            indicatorColor = Color(0xFF233248),
                            unselectedIconColor = SakueiColors.TextSecondary,
                            unselectedTextColor = SakueiColors.TextSecondary
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
        ) {
            if (state.isRendering && state.renderProgress != null) {
                val rp = state.renderProgress!!
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    LinearProgressIndicator(
                        progress = { (rp.percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = SakueiColors.PrimaryBlue,
                        trackColor = SakueiColors.SurfaceElevated
                    )
                    Text(
                        text = "${rp.percent}% · ${rp.message}",
                        fontSize = 11.sp,
                        color = SakueiColors.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            when (state.activeTab) {
                SakueiTab.Shots -> ShotsTabContent(state, holder)
                SakueiTab.Preview -> PreviewTabContent(state, holder)
                SakueiTab.Director -> DirectorTabContent(state, holder) { showModelDialog = true }
                SakueiTab.Files -> FilesTabContent(state, holder, onPickFile, onToggleRecordVo)
            }
        }
    }

    if (showSettingsDialog) {
        ServerAndSettingsDialog(
            state = state,
            onDismiss = { showSettingsDialog = false },
            onSaveServer = {
                onSaveServerUrl(it)
                showSettingsDialog = false
            },
            onScanLan = {
                showSettingsDialog = false
                onOpenLanDiscovery()
            },
            onTogglePro = { holder.setProMode(it) },
            onResetSignature = { holder.resetSignature() },
            onSaveStudio = { settings, mcp ->
                holder.saveSettings(settings, mcp)
                showSettingsDialog = false
            }
        )
    }

    if (showModelDialog) {
        ModelConfigDialog(
            config = state.directorConfig,
            discoveredModels = state.discoveredModels,
            testStatus = state.modelTestStatus,
            onDismiss = { showModelDialog = false },
            onTest = { cfg ->
                holder.updateDirectorConfig(cfg)
                holder.testModel()
            },
            onDiscover = { cfg ->
                holder.updateDirectorConfig(cfg)
                holder.discoverModels()
            },
            onSave = { cfg ->
                holder.updateDirectorConfig(cfg)
                showModelDialog = false
            }
        )
    }

    if (state.takesShotTitle != null) {
        AlertDialog(
            onDismissRequest = { holder.closeTakes() },
            containerColor = SakueiColors.Surface,
            title = { Text("Takes · ${state.takesShotTitle}", color = SakueiColors.TextPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.shotTakes.isEmpty()) {
                        Text("No saved takes yet.", color = SakueiColors.TextSecondary, fontSize = 13.sp)
                    }
                    state.shotTakes.forEach { take ->
                        Surface(
                            color = SakueiColors.SurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SakueiColors.Outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("v${take.version} · ${take.title}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        "${formatSec(take.durationMs)} · ${take.providerUsed}",
                                        fontSize = 11.sp,
                                        color = SakueiColors.TextSecondary
                                    )
                                }
                                TextButton(onClick = { holder.restoreTake(take) }) {
                                    Text("Restore", color = SakueiColors.PrimaryBlue)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { holder.closeTakes() }) { Text("Close") }
            }
        )
    }

    if (state.exportedFcpxmlPreview != null) {
        AlertDialog(
            onDismissRequest = { holder.dismissFcpxml() },
            containerColor = SakueiColors.Surface,
            title = { Text("FCPXML Exported") },
            text = {
                Text(
                    state.exportedFcpxmlPreview ?: "",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = SakueiColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { holder.dismissFcpxml() }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SakueiTopBar(
    state: SakueiUiState,
    onSelectProject: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.sakuei_icon),
            contentDescription = "Sakuei",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .border(1.dp, Color(0xFF2E4059), RoundedCornerShape(7.dp))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Sakuei",
            color = SakueiColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            color = Color(0xFF1A2433),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFF2E4059))
        ) {
            Text(
                text = if (state.isConnected) "v${state.version}" else "offline",
                color = if (state.isConnected) SakueiColors.PrimaryBlue else Color(0xFFF87171),
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        Box {
            Surface(
                color = SakueiColors.SurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SakueiColors.Outline),
                modifier = Modifier.clickable { menuExpanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.activeBundle?.project?.title ?: "Projects",
                        fontSize = 12.sp,
                        color = SakueiColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = SakueiColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                state.projects.forEach { proj ->
                    DropdownMenuItem(
                        text = { Text(proj.title) },
                        onClick = {
                            menuExpanded = false
                            onSelectProject(proj.id)
                        }
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Surface(
            color = SakueiColors.SurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SakueiColors.Outline)
        ) {
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = SakueiColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PreviewCard(state: SakueiUiState, holder: SakueiStateHolder) {
    val shot = state.activeShot
    val totalShots = state.activeBundle?.shots?.size ?: 0
    val totalMs = state.totalDurationMs.coerceAtLeast(1L)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (shot != null) Color(0xFF0A0F18) else Color(0xFF10141C)
        ),
        border = BorderStroke(1.dp, SakueiColors.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (shot != null) {
                AsyncImage(
                    model = holder.shotMediaUrl(shot),
                    contentDescription = shot.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.sakuei_logo),
                    contentDescription = "Sakuei Studio",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(132.dp)
                        .align(Alignment.Center)
                )
            }

            // Shot badge
            Surface(
                color = Color(0xCC0D131D),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF334155)),
                modifier = Modifier
                    .padding(10.dp)
                    .align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SakueiColors.VoEmerald)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (shot != null) "SHOT ${state.selectedShotIndex + 1} / $totalShots · ${shot.title}" else "NO SHOT",
                        fontSize = 11.sp,
                        color = SakueiColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Center Play/Pause circle (only when a shot is loaded)
            if (shot != null) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color(0x990D131D))
                        .border(1.dp, Color(0x88FFFFFF), CircleShape)
                        .clickable { holder.togglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Bottom seek bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color(0xB3090D14))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatTimecode(state.playheadMs), fontSize = 11.sp, color = Color.White, fontFamily = FontFamily.Monospace)
                Slider(
                    value = state.playheadMs.toFloat().coerceIn(0f, totalMs.toFloat()),
                    onValueChange = { holder.seekTo(it.toLong()) },
                    valueRange = 0f..totalMs.toFloat(),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = SakueiColors.PrimaryBlue,
                        activeTrackColor = SakueiColors.PrimaryBlue,
                        inactiveTrackColor = Color(0xFF475569)
                    )
                )
                Text(formatTimecode(totalMs), fontSize = 11.sp, color = SakueiColors.TextSecondary, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun TimelineStripCard(state: SakueiUiState, holder: SakueiStateHolder) {
    val shots = state.activeBundle?.shots ?: emptyList()
    val totalMs = state.totalDurationMs.coerceAtLeast(1L)
    val dpPerSec = 26f * state.timelineZoom

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SakueiColors.Surface),
        border = BorderStroke(1.dp, SakueiColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatTimecode(state.playheadMs)} / ${formatTimecode(totalMs)}",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = SakueiColors.TextPrimary
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Default.ZoomIn,
                    contentDescription = "Zoom",
                    tint = SakueiColors.TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { holder.adjustZoom() }
                )
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Default.PushPin, contentDescription = "Pin", tint = SakueiColors.TextSecondary, modifier = Modifier.size(16.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                val playheadDp = ((state.playheadMs / 1000f) * dpPerSec + 36f).dp
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // VID track
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("VID", fontSize = 10.sp, color = SakueiColors.TextSecondary, modifier = Modifier.width(30.dp))
                        shots.forEachIndexed { idx, shot ->
                            val w = ((shot.durationMs / 1000f) * dpPerSec).coerceAtLeast(62f).dp
                            val selected = idx == state.selectedShotIndex
                            Surface(
                                color = if (selected) Color(0xFF3B7CC4) else SakueiColors.VidClipFill,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, SakueiColors.VidClipBorder),
                                modifier = Modifier
                                    .width(w)
                                    .height(28.dp)
                                    .clickable { holder.selectShot(idx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "VID · ${String.format(Locale.US, "%02d", idx + 1)}",
                                        fontSize = 10.sp,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // VO track
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("VO", fontSize = 10.sp, color = SakueiColors.TextSecondary, modifier = Modifier.width(30.dp))
                        shots.forEachIndexed { idx, shot ->
                            val w = ((shot.durationMs / 1000f) * dpPerSec).coerceAtLeast(62f).dp
                            val hasVo = shot.voiceoverPath.isNotBlank() || shot.voiceoverUrl.isNotBlank()
                            if (hasVo) {
                                Surface(
                                    color = SakueiColors.VoEmerald,
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .width(w)
                                        .height(26.dp)
                                        .clickable { holder.selectShot(idx) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "VO · ${shot.voiceoverVoice.ifBlank { "Agent" }}",
                                            fontSize = 10.sp,
                                            color = Color(0xFF042F1E),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Color(0xFF042F1E), modifier = Modifier.size(13.dp))
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.width(w))
                            }
                        }
                    }
                }

                // Red playhead line
                Box(
                    modifier = Modifier
                        .offset(x = playheadDp)
                        .width(2.dp)
                        .height(62.dp)
                        .background(SakueiColors.PlayheadRed)
                )
            }
        }
    }
}

@Composable
private fun ShotsTabContent(state: SakueiUiState, holder: SakueiStateHolder) {
    val shots = state.activeBundle?.shots ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 86.dp)
    ) {
        item { PreviewCard(state, holder) }
        item { TimelineStripCard(state, holder) }
        itemsIndexed(shots, key = { _, s -> s.id }) { idx, shot ->
            ShotStoryboardCard(
                index = idx,
                shot = shot,
                isSelected = idx == state.selectedShotIndex,
                mediaUrl = holder.shotMediaUrl(shot),
                onSelect = { holder.selectShot(idx) },
                onToggleVidLock = { holder.toggleLock(shot, visual = true) },
                onToggleAudLock = { holder.toggleLock(shot, visual = false) },
                onMoveUp = { holder.moveShot(idx, -1) },
                onMoveDown = { holder.moveShot(idx, 1) },
                onTts = { holder.generateTts(shot) },
                onTakes = { holder.openTakes(shot) },
                onDelete = { holder.deleteShot(shot) }
            )
        }
        item {
            OutlinedButton(
                onClick = { holder.addShot() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SakueiColors.Outline)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Shot")
            }
        }
    }
}

@Composable
private fun ShotStoryboardCard(
    index: Int,
    shot: ShotItem,
    isSelected: Boolean,
    mediaUrl: String,
    onSelect: () -> Unit,
    onToggleVidLock: () -> Unit,
    onToggleAudLock: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onTts: () -> Unit,
    onTakes: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFF1A2434) else SakueiColors.Surface),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) SakueiColors.PrimaryBlue else SakueiColors.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = mediaUrl,
                contentDescription = shot.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(74.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0A0F18))
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${index + 1}. ${shot.title}",
                    color = SakueiColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChipPill(formatSec(shot.durationMs), SakueiColors.SurfaceElevated, SakueiColors.TextSecondary)
                    ChipPill(
                        text = "VID",
                        bg = if (shot.lockVisual != 0) Color(0xFF1F385C) else SakueiColors.SurfaceElevated,
                        fg = if (shot.lockVisual != 0) SakueiColors.PrimaryBlue else SakueiColors.TextSecondary,
                        icon = Icons.Default.Lock,
                        onClick = onToggleVidLock
                    )
                    ChipPill(
                        text = "AUD",
                        bg = if (shot.lockAudio != 0) SakueiColors.VoEmeraldBg else SakueiColors.SurfaceElevated,
                        fg = if (shot.lockAudio != 0) SakueiColors.VoEmerald else SakueiColors.TextSecondary,
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        onClick = onToggleAudLock
                    )
                    ChipPill(shot.transition.replaceFirstChar { it.uppercase() }, SakueiColors.SurfaceElevated, SakueiColors.TextSecondary)
                }
            }
            Icon(Icons.Default.DragIndicator, contentDescription = null, tint = SakueiColors.TextSecondary, modifier = Modifier.size(18.dp))
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More", tint = SakueiColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Generate TTS") }, onClick = { menuOpen = false; onTts() })
                    DropdownMenuItem(text = { Text("View Takes") }, onClick = { menuOpen = false; onTakes() })
                    DropdownMenuItem(text = { Text("Move Up") }, onClick = { menuOpen = false; onMoveUp() })
                    DropdownMenuItem(text = { Text("Move Down") }, onClick = { menuOpen = false; onMoveDown() })
                    DropdownMenuItem(text = { Text("Delete Shot", color = Color(0xFFF87171)) }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun ChipPill(
    text: String,
    bg: Color,
    fg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SakueiColors.Outline),
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(10.dp))
            }
            Text(text, fontSize = 10.sp, color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun PreviewTabContent(state: SakueiUiState, holder: SakueiStateHolder) {
    val shot = state.activeShot
    var narration by remember(shot?.id) { mutableStateOf(shot?.narration ?: "") }
    var caption by remember(shot?.id) { mutableStateOf(shot?.captionText ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PreviewCard(state, holder)
        state.activeBundle?.project?.let { p ->
            Text(
                text = "${p.width}×${p.height} · ${p.fps} FPS · ${formatTimecode(state.totalDurationMs)}",
                fontSize = 12.sp,
                color = SakueiColors.TextSecondary
            )
        }
        if (shot != null) {
            OutlinedTextField(
                value = narration,
                onValueChange = { narration = it },
                label = { Text("Narration") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Caption Overlay") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { holder.updateShotText(shot, narration, caption) },
                    colors = ButtonDefaults.buttonColors(containerColor = SakueiColors.PrimaryBlue)
                ) {
                    Text("Save Shot")
                }
                OutlinedButton(onClick = { holder.generateTts(shot) }) {
                    Text("Synthesize VO")
                }
                OutlinedButton(onClick = { holder.exportFcpxml() }) {
                    Text("FCPXML")
                }
            }
            if (state.proMode) {
                OutlinedButton(onClick = { holder.trimActiveShotSilence() }) {
                    Text("Trim Silence")
                }
                OutlinedButton(onClick = { holder.loadTranscript() }) {
                    Text("Load Transcript")
                }
                if (state.transcript.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SakueiColors.Surface),
                        border = BorderStroke(1.dp, SakueiColors.Outline)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Transcript (tap to mark cut)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            state.transcript.forEach { seg ->
                                val marked = state.markedRemoveShots.contains(seg.shotId)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { holder.toggleRemoveShotInTranscript(seg.shotId) }
                                ) {
                                    Checkbox(checked = marked, onCheckedChange = { holder.toggleRemoveShotInTranscript(seg.shotId) })
                                    Text(
                                        "[${formatTimecode(seg.startMs)}] ${seg.title}: ${seg.text}",
                                        fontSize = 11.sp,
                                        color = if (marked) Color(0xFFF87171) else SakueiColors.TextPrimary
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { holder.applyTranscriptCut(stripFillers = true) }) {
                                    Text("Cut + Strip Fillers", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectorTabContent(
    state: SakueiUiState,
    holder: SakueiStateHolder,
    onOpenModelConfig: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SakueiColors.Surface),
            border = BorderStroke(1.dp, SakueiColors.Outline),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenModelConfig() }
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Model / Harness · Configure", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        "${state.directorConfig.harness} · ${state.directorConfig.modelId} · ${state.directorConfig.modelName}",
                        fontSize = 12.sp,
                        color = SakueiColors.TextSecondary
                    )
                }
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = SakueiColors.TextSecondary)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("direction" to "Direction", "script" to "Script", "storyboard" to "Storyboard").forEach { (id, label) ->
                FilterChip(
                    selected = state.directorMode == id,
                    onClick = { holder.setDirectorMode(id) },
                    label = { Text(label) }
                )
            }
        }

        if (state.availableSkills.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.availableSkills.forEach { sk ->
                    val active = state.selectedSkills.contains(sk.slug)
                    FilterChip(
                        selected = active,
                        onClick = { holder.toggleSkill(sk.slug) },
                        label = { Text("/${sk.slug}", fontSize = 11.sp) }
                    )
                }
            }
        }

        if (state.attachedFiles.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.attachedFiles.forEach { path ->
                    ChipPill(
                        text = path.substringAfterLast('/').substringAfterLast('\\') + " ×",
                        bg = Color(0xFF1E293B),
                        fg = SakueiColors.PrimaryBlue,
                        onClick = { holder.toggleAttachFile(path) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = state.directorPrompt,
            onValueChange = { holder.setDirectorPrompt(it) },
            label = { Text("Ask AI Director to edit script, add clips, or generate VO...") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = state.reviewDiff, onCheckedChange = { holder.setReviewDiff(it) })
            Text("Review diff before applying", fontSize = 12.sp, color = SakueiColors.TextSecondary)
        }

        Button(
            onClick = { holder.runDirector() },
            enabled = !state.directorBusy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = SakueiColors.PrimaryBlueContainer,
                contentColor = SakueiColors.OnPrimaryDark
            ),
            shape = RoundedCornerShape(10.dp)
        ) {
            if (state.directorBusy) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SakueiColors.OnPrimaryDark)
                Spacer(Modifier.width(8.dp))
            }
            Text(if (state.directorBusy) "Directing..." else "Build / Update Video", fontWeight = FontWeight.SemiBold)
        }

        state.lastDirectorResult?.let { res ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SakueiColors.Surface),
                border = BorderStroke(1.dp, SakueiColors.VoEmerald)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChipPill("✓ ${res.usedModel}", SakueiColors.VoEmeraldBg, SakueiColors.VoEmerald)
                    if (res.dryRun && res.proposed.isNotEmpty()) {
                        Text("Review ${res.proposed.size} proposed shot(s):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        res.proposed.forEachIndexed { idx, sc ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { holder.toggleProposalIndex(idx) }
                            ) {
                                Checkbox(
                                    checked = state.selectedProposalIndices.contains(idx),
                                    onCheckedChange = { holder.toggleProposalIndex(idx) }
                                )
                                Column {
                                    Text("${idx + 1}. ${sc.title} (${formatSec(sc.durationMs)} · ${sc.transition})", fontSize = 12.sp)
                                    Text(sc.voiceover, fontSize = 11.sp, color = SakueiColors.TextSecondary, maxLines = 2)
                                }
                            }
                        }
                        Button(onClick = { holder.applyProposedBatch() }) {
                            Text("Apply Selected")
                        }
                    } else {
                        Text(res.summary, fontSize = 13.sp, color = SakueiColors.TextPrimary)
                        Text(
                            "Updated ${res.updatedShots} shot(s), skipped ${res.skippedLocked} locked.",
                            fontSize = 11.sp,
                            color = SakueiColors.TextSecondary
                        )
                        if (state.lastBatchId > 0L) {
                            OutlinedButton(onClick = { holder.undoLastBatch() }) {
                                Text("Undo Last Batch")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesTabContent(
    state: SakueiUiState,
    holder: SakueiStateHolder,
    onPickFile: () -> Unit,
    onToggleRecordVo: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = state.filesSubTab == "project",
                onClick = { holder.setFilesSubTab("project") },
                label = { Text("Project") }
            )
            FilterChip(
                selected = state.filesSubTab == "library",
                onClick = { holder.setFilesSubTab("library") },
                label = { Text("Library") }
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = onToggleRecordVo) {
                Text(if (state.isRecordingVo) "■ Stop" else "● Rec VO", color = Color(0xFFFCA5A5))
            }
        }

        if (state.filesSubTab == "library") {
            OutlinedTextField(
                value = state.libraryQuery,
                onValueChange = { holder.searchLibrary(it) },
                label = { Text("Search past projects...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(state.mediaLibrary) { _, item ->
                    val attached = state.attachedFiles.contains(item.path)
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SakueiColors.Surface),
                        border = BorderStroke(1.dp, if (attached) SakueiColors.PrimaryBlue else SakueiColors.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { holder.toggleAttachFile(item.path) }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFFA78BFA))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.filename, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("${item.projectTitle} · ${item.mediaKind}", fontSize = 11.sp, color = SakueiColors.TextSecondary)
                            }
                            Text(if (attached) "Attached" else "Attach", fontSize = 11.sp, color = SakueiColors.PrimaryBlue)
                        }
                    }
                }
            }
            return@Column
        }

        Button(
            onClick = onPickFile,
            colors = ButtonDefaults.buttonColors(containerColor = SakueiColors.PrimaryBlue, contentColor = SakueiColors.OnPrimaryDark),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add File")
        }

        if (state.uploadedFiles.isEmpty()) {
            Text(
                "No files uploaded in this session. Tap Add File or Rec VO.",
                color = SakueiColors.TextSecondary,
                fontSize = 13.sp
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(state.uploadedFiles) { _, file ->
                    val attached = state.attachedFiles.contains(file.remotePath)
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SakueiColors.Surface),
                        border = BorderStroke(1.dp, if (attached) SakueiColors.PrimaryBlue else SakueiColors.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { holder.toggleAttachFile(file.remotePath) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = SakueiColors.PrimaryBlue)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("${file.mediaKind} · ${file.sizeBytes} B", fontSize = 11.sp, color = SakueiColors.TextSecondary)
                            }
                            Text(
                                if (attached) "Attached" else "Attach",
                                fontSize = 11.sp,
                                color = if (attached) SakueiColors.VoEmerald else SakueiColors.PrimaryBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerAndSettingsDialog(
    state: SakueiUiState,
    onDismiss: () -> Unit,
    onSaveServer: (String) -> Unit,
    onScanLan: () -> Unit,
    onTogglePro: (Boolean) -> Unit,
    onResetSignature: () -> Unit,
    onSaveStudio: (com.atomic22.sakuei.data.StudioSettingsState, com.atomic22.sakuei.data.McpConfig) -> Unit
) {
    var url by remember { mutableStateOf(state.serverUrl) }
    var houseStyle by remember { mutableStateOf(state.studioSettings.houseStyle) }
    var allowCloud by remember { mutableStateOf(state.mcpConfig.allowCloudProviders) }
    var allowDestructive by remember { mutableStateOf(state.mcpConfig.allowDestructive) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SakueiColors.Surface,
        title = { Text("Server & Studio Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Sakuei Server URL") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onScanLan) { Text("Discover LAN") }
                    Button(onClick = { onSaveServer(url) }) { Text("Connect") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pro Mode (Transcript + Trim)", modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Switch(checked = state.proMode, onCheckedChange = onTogglePro)
                }
                OutlinedTextField(value = houseStyle, onValueChange = { houseStyle = it }, label = { Text("House Style") }, minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Allow Cloud Providers", modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Switch(checked = allowCloud, onCheckedChange = { allowCloud = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Allow Destructive MCP", modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Switch(checked = allowDestructive, onCheckedChange = { allowDestructive = it })
                }
                Text("Editing Signature", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                    "${state.editingSignature.approvedCount} approved · ${state.editingSignature.preferredTransition} · ${state.editingSignature.preferredMotion} · ${state.editingSignature.avgDurationMs}ms",
                    fontSize = 11.sp,
                    color = SakueiColors.TextSecondary
                )
                OutlinedButton(onClick = onResetSignature) { Text("Reset Signature") }
                if (state.localModels.isNotEmpty()) {
                    Text("Local Models", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    state.localModels.forEach { m ->
                        Text(
                            "${if (m.available) "✓" else "○"} ${m.name} (${m.kind})",
                            fontSize = 11.sp,
                            color = if (m.available) SakueiColors.VoEmerald else SakueiColors.TextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSaveStudio(
                    state.studioSettings.copy(houseStyle = houseStyle),
                    state.mcpConfig.copy(allowCloudProviders = allowCloud, allowDestructive = allowDestructive)
                )
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ModelConfigDialog(
    config: DirectorRequest,
    discoveredModels: List<String>,
    testStatus: String?,
    onDismiss: () -> Unit,
    onTest: (DirectorRequest) -> Unit,
    onDiscover: (DirectorRequest) -> Unit,
    onSave: (DirectorRequest) -> Unit
) {
    var modelId by remember { mutableStateOf(config.modelId) }
    var endpoint by remember { mutableStateOf(config.modelEndpoint) }
    var modelName by remember { mutableStateOf(config.modelName) }
    var apiKeyEnv by remember { mutableStateOf(config.apiKeyEnv) }
    var autoVoice by remember { mutableStateOf(config.autoVoice) }

    fun current() = config.copy(
        modelId = modelId.trim(),
        modelEndpoint = endpoint.trim(),
        modelName = modelName.trim(),
        apiKeyEnv = apiKeyEnv.trim(),
        autoVoice = autoVoice
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SakueiColors.Surface,
        title = { Text("Model / Harness") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = modelId, onValueChange = { modelId = it }, label = { Text("Provider (h66/ollama/gemini/openrouter)") }, singleLine = true)
                OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("Endpoint URL") }, singleLine = true)
                OutlinedTextField(value = modelName, onValueChange = { modelName = it }, label = { Text("Model Name") }, singleLine = true)
                OutlinedTextField(value = apiKeyEnv, onValueChange = { apiKeyEnv = it }, label = { Text("API Key Env Var") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto Voiceover", modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Switch(checked = autoVoice, onCheckedChange = { autoVoice = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onTest(current()) }) { Text("Test") }
                    OutlinedButton(onClick = { onDiscover(current()) }) { Text("List Models") }
                }
                if (!testStatus.isNullOrBlank()) {
                    Text(testStatus, fontSize = 11.sp, color = SakueiColors.PrimaryBlue)
                }
                if (discoveredModels.isNotEmpty()) {
                    Text("Tap a model:", fontSize = 11.sp, color = SakueiColors.TextSecondary)
                    discoveredModels.take(6).forEach { m ->
                        Text(
                            text = m,
                            fontSize = 11.sp,
                            color = SakueiColors.VoEmerald,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { modelName = m }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(current()) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatTimecode(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

private fun formatSec(ms: Long): String =
    String.format(Locale.US, "%04.1fs", (ms / 1000f).coerceAtLeast(0f))
