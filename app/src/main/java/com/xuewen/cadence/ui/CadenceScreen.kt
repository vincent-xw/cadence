package com.xuewen.cadence.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xuewen.cadence.MainViewModel
import com.xuewen.cadence.R
import com.xuewen.cadence.audio.ClickSound
import com.xuewen.cadence.data.CadenceSettings
import com.xuewen.cadence.media.NowPlaying
import com.xuewen.cadence.media.CadenceNotificationListener
import com.xuewen.cadence.service.CadenceRuntime
import com.xuewen.cadence.ui.theme.CadenceColors
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadenceScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val running by CadenceRuntime.running.collectAsStateWithLifecycle()
    val elapsed by CadenceRuntime.elapsedSec.collectAsStateWithLifecycle()
    val steps by CadenceRuntime.steps.collectAsStateWithLifecycle()
    val beatPulse by CadenceRuntime.beatPulse.collectAsStateWithLifecycle()
    val reminderFlash by CadenceRuntime.reminderFlash.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlaying.collectAsStateWithLifecycle()
    val mediaAuthorized by viewModel.mediaAuthorized.collectAsStateWithLifecycle()
    val systemVolume by viewModel.systemVolume.collectAsStateWithLifecycle()
    val maxVolume by viewModel.maxVolume.collectAsStateWithLifecycle()

    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val view = LocalView.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshMedia()
    }

    LaunchedEffect(reminderFlash) {
        if (reminderFlash > 0) {
            snackbarHostState.showSnackbar("已提醒 · $reminderFlash 分钟")
        }
    }

    SideEffect {
        view.keepScreenOn = running && settings.keepAwake
    }

    Box(Modifier.fillMaxSize().background(CadenceColors.Background)) {
        Image(
            painter = painterResource(R.drawable.runner_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x3307131B),
                        0.30f to Color(0xAA07131B),
                        0.62f to Color(0xEE07131B),
                        1f to CadenceColors.Background,
                    )
                )
        )

        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Header(onSettings = { showSettings = true })
                Spacer(Modifier.height(2.dp))
                CadenceDialArea(bpm = settings.bpm, running = running, beatPulse = beatPulse)
                Spacer(Modifier.height(2.dp))
                PresetRow(settings.bpm) { viewModel.setBpm(it) }
                Spacer(Modifier.height(2.dp))
                Row(
                    Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("120", color = CadenceColors.TextMuted, fontSize = 12.sp)
                    GradientSlider(
                        value = settings.bpm.toFloat(),
                        valueRange = CadenceSettings.BPM_RANGE.start.toFloat()..CadenceSettings.BPM_RANGE.endInclusive.toFloat(),
                        onValueChangeFinished = { viewModel.setBpm(it.roundToInt()) },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    Text("220", color = CadenceColors.TextMuted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(
                        icon = Icons.Rounded.Timer,
                        value = formatDuration(elapsed),
                        label = "时长",
                        live = running,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        icon = Icons.Rounded.DirectionsRun,
                        value = formatSteps(steps),
                        label = "步数",
                        live = running,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                MusicCard(
                    nowPlaying = nowPlaying,
                    authorized = mediaAuthorized,
                    systemVolume = systemVolume,
                    maxVolume = maxVolume,
                    onAuthorize = { openNotificationAccess(context) },
                    onTogglePlay = viewModel::togglePlayPause,
                    onPrevious = viewModel::skipPrevious,
                    onNext = viewModel::skipNext,
                    onVolumeChange = viewModel::setSystemVolume,
                )
                Spacer(Modifier.height(12.dp))
                ReminderCard(
                    selected = settings.reminders,
                    onToggle = viewModel::toggleReminder,
                )
                Spacer(Modifier.height(24.dp))
            }

            BottomActionBar(
                running = running,
                onClick = { if (running) viewModel.stopRun() else viewModel.startRun() },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 122.dp),
        ) { data ->
            Box(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(CadenceColors.SurfaceRaised)
                    .border(1.dp, CadenceColors.Border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(data.visuals.message, color = CadenceColors.TextPrimary, fontSize = 13.sp)
            }
        }
    }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = sheetState,
            containerColor = Color.Transparent,
            scrimColor = Color(0xB3071019),
            dragHandle = null,
        ) {
            SettingsSheet(
                settings = settings,
                onBpmChange = viewModel::setBpm,
                onSoundChange = viewModel::setSound,
                onBeatVolumeChange = viewModel::setBeatVolume,
                onAccentChange = viewModel::setAccent,
                onVibrationChange = viewModel::setVibration,
                onKeepAwakeChange = viewModel::setKeepAwake,
            )
        }
    }
}

@Composable
private fun Header(onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(CadenceColors.AccentCyan))
                Spacer(Modifier.width(8.dp))
                Text(
                    "CADENCE",
                    color = CadenceColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                )
            }
            Text(
                "跑步节拍助手",
                color = CadenceColors.TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x3310232D))
                .border(1.dp, CadenceColors.Border.copy(alpha = 0.8f), CircleShape)
                .clickable(onClick = onSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = CadenceColors.TextSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun CadenceDialArea(bpm: Int, running: Boolean, beatPulse: Int) {
    val pulse = remember { Animatable(1f) }
    val interval = (60_000 / bpm).coerceAtLeast(240)
    LaunchedEffect(beatPulse, running) {
        if (running) {
            pulse.snapTo(0f)
            pulse.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (interval * 0.82f).toInt().coerceAtLeast(150),
                    easing = LinearEasing,
                ),
            )
        } else {
            pulse.snapTo(1f)
        }
    }

    Box(
        Modifier.fillMaxWidth().height(242.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(266.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(CadenceColors.AccentCyan.copy(alpha = 0.14f), Color.Transparent),
                    )
                )
        )
        Image(
            painter = painterResource(R.drawable.dial_ticks),
            contentDescription = null,
            modifier = Modifier.size(220.dp),
        )
        androidx.compose.foundation.Canvas(Modifier.size(220.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 2f - 12.dp.toPx()
            if (running) {
                for (index in 0..2) {
                    val phase = (pulse.value + index / 3f) % 1f
                    drawCircle(
                        color = CadenceColors.AccentCyan.copy(alpha = (1f - phase) * 0.26f),
                        radius = baseRadius * (1f + 0.16f * phase),
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()),
                    )
                }
            } else {
                drawCircle(
                    color = CadenceColors.AccentCyan.copy(alpha = 0.12f),
                    radius = baseRadius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = bpm.toString(),
                fontSize = 88.sp,
                fontWeight = FontWeight.Bold,
                color = CadenceColors.TextPrimary,
                letterSpacing = (-2).sp,
                style = TextStyle(
                    lineHeight = 92.sp,
                    shadow = Shadow(
                        color = CadenceColors.AccentCyan.copy(alpha = 0.22f),
                        blurRadius = 24f,
                    )
                ),
                modifier = Modifier.graphicsLayer {
                    val scale = 1f + 0.025f * (1f - pulse.value)
                    scaleX = scale
                    scaleY = scale
                },
            )
            Text(
                "STEPS / MIN",
                color = CadenceColors.TextSecondary,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                "— 步频 · 目标 —",
                color = CadenceColors.TextMuted,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun PresetRow(currentBpm: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(140, 160, 180).forEach { value ->
            val selected = value == currentBpm
            val shape = RoundedCornerShape(50)
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .shadow(
                        elevation = if (selected) 16.dp else 0.dp,
                        shape = shape,
                        ambientColor = CadenceColors.AccentCyan.copy(alpha = 0.24f),
                        spotColor = CadenceColors.AccentCyan.copy(alpha = 0.24f),
                    )
                    .clip(shape)
                    .background(if (selected) PrimaryBrush else SolidCardBrush)
                    .border(
                        1.dp,
                        if (selected) Color.Transparent else CadenceColors.Border.copy(alpha = 0.9f),
                        shape,
                    )
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    value.toString(),
                    color = if (selected) CadenceColors.TextOnAccent else CadenceColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    live: Boolean,
    modifier: Modifier = Modifier,
) {
    CadenceCard(
        modifier = modifier.height(88.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 13.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = CadenceColors.AccentCyan, modifier = Modifier.size(25.dp))
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(CadenceColors.Border.copy(alpha = 0.75f))
            )
            Spacer(Modifier.width(11.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        value,
                        color = CadenceColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (live) {
                        Spacer(Modifier.width(5.dp))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(CadenceColors.Success))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "实时",
                            color = CadenceColors.Success,
                            fontSize = 8.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Text(label, color = CadenceColors.TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun MusicCard(
    nowPlaying: NowPlaying?,
    authorized: Boolean,
    systemVolume: Int,
    maxVolume: Int,
    onAuthorize: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Int) -> Unit,
) {
    CadenceCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
        if (!authorized) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFE4434A), Color(0xFFF06A5E)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text("连接网易云", color = CadenceColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "授权后读取当前播放信息并控制歌曲",
                        color = CadenceColors.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(13.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .shadow(18.dp, RoundedCornerShape(17.dp), ambientColor = CadenceColors.AccentCyan.copy(alpha = 0.22f), spotColor = CadenceColors.AccentCyan.copy(alpha = 0.22f))
                    .clip(RoundedCornerShape(17.dp))
                    .background(PrimaryBrush)
                    .clickable(onClick = onAuthorize),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = CadenceColors.TextOnAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("立即授权", color = CadenceColors.TextOnAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = CadenceColors.TextMuted, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    "将跳转至系统“通知使用权限”页面进行授权",
                    color = CadenceColors.TextMuted,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                )
            }
            return@CadenceCard
        }

        val title = nowPlaying?.title?.takeIf { it.isNotBlank() }
        val artist = nowPlaying?.artist?.takeIf { it.isNotBlank() }
        val appPrefix = when (nowPlaying?.packageName) {
            "com.netease.cloudmusic" -> "网易云"
            null -> null
            else -> nowPlaying.appLabel
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            AlbumArt()
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (appPrefix != null) "$appPrefix · ${title ?: "未知歌曲"}" else "等待播放",
                    color = CadenceColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist ?: "在网易云里播放一首歌",
                    color = CadenceColors.TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (nowPlaying != null) {
                Text(
                    text = if (nowPlaying.isPlaying) "播放中" else "已暂停",
                    color = if (nowPlaying.isPlaying) CadenceColors.Success else CadenceColors.TextMuted,
                    fontSize = 10.sp,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.Center) {
            EqualizerBars(
                playing = nowPlaying?.isPlaying == true,
                modifier = Modifier.fillMaxWidth().height(30.dp).padding(horizontal = 48.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TransportButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "上一首",
                    enabled = nowPlaying?.canSkipPrevious == true,
                    onClick = onPrevious,
                )
                Spacer(Modifier.width(22.dp))
                PlayPauseButton(
                    playing = nowPlaying?.isPlaying == true,
                    enabled = nowPlaying?.canPlayPause == true,
                    onClick = onTogglePlay,
                )
                Spacer(Modifier.width(22.dp))
                TransportButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "下一首",
                    enabled = nowPlaying?.canSkipNext == true,
                    onClick = onNext,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.VolumeDown, contentDescription = null, tint = CadenceColors.TextSecondary, modifier = Modifier.size(18.dp))
            GradientSlider(
                value = systemVolume.toFloat(),
                valueRange = 0f..maxVolume.toFloat().coerceAtLeast(1f),
                onValueChangeFinished = { onVolumeChange(it.roundToInt()) },
                showBubble = false,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = CadenceColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun TransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (enabled) CadenceColors.TextPrimary else CadenceColors.TextMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun PlayPauseButton(playing: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .shadow(
                10.dp,
                CircleShape,
                ambientColor = CadenceColors.AccentCyan.copy(alpha = 0.26f),
                spotColor = CadenceColors.AccentCyan.copy(alpha = 0.26f),
            )
            .clip(CircleShape)
            .background(Color(0x441B333F))
            .border(1.dp, CadenceColors.AccentCyan.copy(alpha = if (enabled) 0.65f else 0.25f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "暂停" else "播放",
            tint = if (enabled) CadenceColors.TextPrimary else CadenceColors.TextMuted.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ReminderCard(selected: Set<Int>, onToggle: (Int) -> Unit) {
    CadenceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = CadenceColors.AccentLime,
                modifier = Modifier.size(25.dp),
            )
            Spacer(Modifier.width(9.dp))
            Text("间隔提醒", color = CadenceColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(
                if (selected.isEmpty()) "未设置" else selected.sorted().joinToString("/") + " 分",
                color = CadenceColors.TextSecondary,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(13.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CadenceSettings.REMINDER_OPTIONS.forEach { minute ->
                ReminderChip(
                    minute = minute,
                    selected = selected.contains(minute),
                    onClick = { onToggle(minute) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BottomActionBar(running: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.28f to CadenceColors.Background.copy(alpha = 0.92f),
                    1f to CadenceColors.Background,
                )
            )
            .padding(top = 10.dp)
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 8.dp)
    ) {
        Column {
            PrimaryActionButton(running = running, onClick = onClick)
            Spacer(Modifier.height(6.dp))
            Text(
                "节拍叠加播放，不会暂停音乐",
                color = CadenceColors.TextMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsSheet(
    settings: CadenceSettings,
    onBpmChange: (Int) -> Unit,
    onSoundChange: (ClickSound) -> Unit,
    onBeatVolumeChange: (Float) -> Unit,
    onAccentChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onKeepAwakeChange: (Boolean) -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SheetBrush)
            .border(1.dp, CadenceColors.Border.copy(alpha = 0.5f), shape)
            .navigationBarsPadding()
            .padding(bottom = 18.dp)
    ) {
        Box(
            Modifier
                .padding(top = 10.dp)
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(CadenceColors.BorderStrong)
        )
        Text(
            "设置",
            color = CadenceColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        )
        Spacer(Modifier.height(15.dp))
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CadenceColors.Surface.copy(alpha = 0.42f))
                .border(1.dp, CadenceColors.Border.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            SettingRow(Icons.Rounded.Speed, "步频微调") {
                BpmStepper(
                    bpm = settings.bpm,
                    onDecrease = { onBpmChange(settings.bpm - 1) },
                    onIncrease = { onBpmChange(settings.bpm + 1) },
                )
            }
            SettingDivider()
            SettingRow(Icons.Rounded.MusicNote, "节拍音") {
                SoundSegmented(settings.sound, onSoundChange)
            }
            SettingDivider()
            SettingRow(Icons.Rounded.VolumeUp, "节拍音量") {
                GradientSlider(
                    value = settings.beatVolume,
                    valueRange = 0f..1f,
                    onValueChangeFinished = onBeatVolumeChange,
                    showBubble = false,
                    modifier = Modifier.width(166.dp),
                )
            }
            SettingDivider()
            SettingRow(Icons.Rounded.GraphicEq, "重拍强调") {
                CadenceSwitch(settings.accent, onAccentChange)
            }
            SettingDivider()
            SettingRow(Icons.Rounded.Vibration, "震动") {
                CadenceSwitch(settings.vibration, onVibrationChange)
            }
            SettingDivider()
            SettingRow(Icons.Rounded.LightMode, "屏幕常亮") {
                CadenceSwitch(settings.keepAwake, onKeepAwakeChange)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Cadence 0.1 · 为夜跑而做",
            color = CadenceColors.TextMuted,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    trailing: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = CadenceColors.AccentCyan, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = CadenceColors.TextPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun SettingDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 49.dp)
            .height(1.dp)
            .background(CadenceColors.Border.copy(alpha = 0.45f))
    )
}

@Composable
private fun BpmStepper(bpm: Int, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .height(44.dp)
            .clip(shape)
            .border(1.dp, CadenceColors.Border, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(40.dp).fillMaxHeight().clickable(onClick = onDecrease), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Remove, contentDescription = "减小步频", tint = CadenceColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
        Box(Modifier.width(56.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Text(bpm.toString(), color = CadenceColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.width(40.dp).fillMaxHeight().clickable(onClick = onIncrease), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, contentDescription = "增大步频", tint = CadenceColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SoundSegmented(sound: ClickSound, onChange: (ClickSound) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .width(166.dp)
            .height(40.dp)
            .clip(shape)
            .border(1.dp, CadenceColors.Border, shape)
    ) {
        ClickSound.entries.forEach { item ->
            val selected = item == sound
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(if (selected) shape else RoundedCornerShape(0.dp))
                    .background(if (selected) PrimaryBrush else TransparentBrush)
                    .clickable { onChange(item) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    item.label,
                    color = if (selected) CadenceColors.TextOnAccent else CadenceColors.TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun CadenceSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = CadenceColors.AccentCyan,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = CadenceColors.Track,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

private val SolidCardBrush = Brush.linearGradient(
    listOf(CadenceColors.Surface.copy(alpha = 0.58f), CadenceColors.Surface.copy(alpha = 0.58f))
)

private val TransparentBrush = Brush.linearGradient(
    listOf(Color.Transparent, Color.Transparent)
)

private fun formatDuration(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

private fun formatSteps(steps: Long): String =
    NumberFormat.getIntegerInstance(Locale.CHINA).format(steps)

private fun openNotificationAccess(context: Context) {
    val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
        putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(context, CadenceNotificationListener::class.java).flattenToString()
        )
    }
    try {
        context.startActivity(detail)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}
