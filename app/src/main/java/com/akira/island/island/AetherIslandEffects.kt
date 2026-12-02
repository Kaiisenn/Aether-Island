package com.akira.island.island

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.forEachGesture
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.aetherIslandEnhance(reduceEffects: Boolean): Modifier = composed {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(context) { AetherProStore.ensureLoaded(context) }

    val theme = AetherProStore.currentTheme()
    val rimEnabled = AetherProStore.liquidRimEnabled.value && !reduceEffects
    val jellyEnabled = AetherProStore.jellyTouchEnabled.value && !reduceEffects
    val auraLevel = if (reduceEffects) 0 else AetherProStore.ambientAuraLevel.value
    val pressScale = remember { Animatable(1f) }

    val inf = rememberInfiniteTransition()
    val orbitAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
    )
    val pulseAlpha by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    )

    this.pointerInput(jellyEnabled) {
        if (!jellyEnabled) return@pointerInput
        forEachGesture {
            awaitPointerEventScope {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                scope.launch { pressScale.animateTo(0.94f, tween(85, easing = FastOutSlowInEasing)) }
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    if (ev.changes.none { it.pressed }) break
                }
                scope.launch { pressScale.animateTo(1.0f, spring(dampingRatio = 0.50f, stiffness = 460f)) }
            }
        }
    }.graphicsLayer {
        scaleX = pressScale.value
        scaleY = pressScale.value
    }.drawWithContent {
        if (auraLevel > 0) {
            val baseA = if (auraLevel == 2) 0.30f else 0.16f
            val r = (size.width * 0.56f).coerceAtLeast(36.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(listOf(theme.glow.copy(baseA * pulseAlpha), theme.primary.copy(baseA * 0.45f * pulseAlpha), Color.Transparent), Offset(size.width * 0.5f, size.height * 0.5f), r),
                radius = r,
                center = Offset(size.width * 0.5f, size.height * 0.5f),
            )
        }
        drawContent()
        if (rimEnabled && size.width > 12f && size.height > 12f) {
            val cx = size.width * 0.5f; val cy = size.height * 0.5f
            val dx = cos(orbitAngle) * cx; val dy = sin(orbitAngle) * cy
            drawRoundRect(
                brush = Brush.linearGradient(listOf(theme.primary.copy(0.65f * pulseAlpha), Color.White.copy(0.24f), theme.secondary.copy(0.55f * pulseAlpha), Color.Transparent), Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy)),
                cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                style = Stroke(width = 1.15.dp.toPx()),
            )
        }
    }
}

@Composable
fun AetherHudOverlay(reduceEffects: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LaunchedEffect(context) { AetherProStore.ensureLoaded(context) }
    val theme = AetherProStore.currentTheme()
    var showUnlockPill by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_USER_PRESENT && AetherProStore.unlockBadgeEnabled.value) showUnlockPill = true
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_USER_PRESENT))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    val previewSeq = AetherProStore.unlockPingSeq.value
    LaunchedEffect(previewSeq) { if (previewSeq > 0) showUnlockPill = true }
    LaunchedEffect(showUnlockPill) { if (showUnlockPill) { delay(2600L); showUnlockPill = false } }

    LaunchedEffect(AetherProStore.timerRunning.value) {
        while (AetherProStore.timerRunning.value) {
            delay(1000L)
            val rem = AetherProStore.timerRemainingSec.value
            if (rem > 1) AetherProStore.timerRemainingSec.value = rem - 1 else { AetherProStore.timerRemainingSec.value = 0; AetherProStore.timerRunning.value = false }
        }
    }
    LaunchedEffect(AetherProStore.stopwatchRunning.value) {
        while (AetherProStore.stopwatchRunning.value) { delay(100L); AetherProStore.stopwatchMs.value += 100L }
    }

    val unlockAnim = remember { Animatable(0f) }
    LaunchedEffect(showUnlockPill, reduceEffects) {
        if (showUnlockPill) unlockAnim.animateTo(1f, if (reduceEffects) tween(140) else spring(0.72f, 340f))
        else unlockAnim.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
    }
    val dockVisible = AetherProStore.dockVisible.value
    val dockAnim = remember { Animatable(0f) }
    LaunchedEffect(dockVisible, reduceEffects) {
        if (dockVisible) dockAnim.animateTo(1f, if (reduceEffects) tween(140) else spring(0.76f, 320f))
        else dockAnim.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val up = unlockAnim.value
        if (up > 0.01f) {
            val pct = remember(up > 0.05f) { readBatteryPct(context) }
            Row(
                modifier = Modifier.graphicsLayer { val sc = 0.65f + 0.35f * up; scaleX = sc; scaleY = sc; alpha = up.coerceIn(0f, 1f) }
                    .clip(CircleShape).background(Color(0xFF050507))
                    .border(1.dp, Brush.horizontalGradient(listOf(theme.primary.copy(0.7f), theme.secondary.copy(0.5f))), CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showUnlockPill = false }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(theme.primary))
                Spacer(Modifier.width(7.dp))
                BasicText(AetherProStore.currentBadgeTag(), style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp))
                Spacer(Modifier.width(8.dp))
                BasicText("$pct%", style = TextStyle(color = theme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"))
            }
            Spacer(Modifier.height(6.dp))
        }

        val dpVal = dockAnim.value
        if (dpVal > 0.01f) {
            val tab = AetherProStore.activeToolTab.value
            Column(
                modifier = Modifier.graphicsLayer { val sc = 0.72f + 0.28f * dpVal; scaleX = sc; scaleY = sc; alpha = dpVal.coerceIn(0f, 1f) }
                    .width(268.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF050507))
                    .border(1.dp, Brush.linearGradient(listOf(theme.primary.copy(0.55f), Color.White.copy(0.14f), theme.secondary.copy(0.45f))), RoundedCornerShape(22.dp))
                    .padding(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("Focus", "Timer", "Stats").forEachIndexed { idx, lbl ->
                            val sel = tab == idx
                            Box(Modifier.clip(CircleShape).background(if (sel) theme.primary else Color(0xFF12151E))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { AetherProStore.activeToolTab.value = idx }
                                .padding(horizontal = 9.dp, vertical = 4.dp)) {
                                BasicText(lbl, style = TextStyle(color = if (sel) Color(0xFF050507) else Color(0xFFCBD5E1), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                    Box(Modifier.clip(CircleShape).background(Color(0xFF1A1D26))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { AetherProStore.dockVisible.value = false }
                        .padding(horizontal = 8.dp, vertical = 3.dp)) {
                        BasicText("X", style = TextStyle(color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    }
                }
                Spacer(Modifier.height(10.dp))
                when (tab) {
                    0 -> {
                        val rem = AetherProStore.timerRemainingSec.value; val run = AetherProStore.timerRunning.value
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            BasicText("%02d:%02d".format(rem / 60, rem % 60), style = TextStyle(color = if (rem == 0) Color(0xFF00E676) else Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockMiniBtn(if (run) "Pause" else "Start", theme.primary, Color(0xFF050507)) {
                                    if (rem == 0) AetherProStore.timerRemainingSec.value = AetherProStore.timerDurationSec.value
                                    AetherProStore.timerRunning.value = !run
                                }
                                DockMiniBtn("Reset", Color(0xFF161A24), Color.White) { AetherProStore.timerRunning.value = false; AetherProStore.timerRemainingSec.value = AetherProStore.timerDurationSec.value }
                            }
                        }
                    }
                    1 -> {
                        val ms = AetherProStore.stopwatchMs.value; val s = ms / 1000L; val run = AetherProStore.stopwatchRunning.value
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            BasicText("%02d:%02d.%d".format(s / 60L, s % 60L, (ms % 1000L) / 100L), style = TextStyle(color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockMiniBtn(if (run) "Pause" else "Start", theme.secondary, Color(0xFF050507)) { AetherProStore.stopwatchRunning.value = !run }
                                DockMiniBtn("Reset", Color(0xFF161A24), Color.White) { AetherProStore.stopwatchRunning.value = false; AetherProStore.stopwatchMs.value = 0L }
                            }
                        }
                    }
                    else -> {
                        val tempC = remember(tab) { readBatteryTempC(context) }; val freeMb = remember(tab) { readFreeRamMb(context) }; val torch = AetherProStore.torchOn.value
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                BasicText("Suhu ${tempC}C | RAM ${freeMb}MB", style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"))
                                Spacer(Modifier.height(2.dp))
                                BasicText("Live Telemetry Hardware", style = TextStyle(color = Color(0xFF94A3B8), fontSize = 10.sp))
                            }
                            DockMiniBtn(if (torch) "Senter ON" else "Senter", if (torch) Color(0xFFFBBF24) else Color(0xFF161A24), if (torch) Color(0xFF050507) else Color.White) {
                                val next = !torch
                                if (toggleDeviceTorch(context, next)) AetherProStore.torchOn.value = next
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockMiniBtn(text: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).background(bg).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp)) {
        BasicText(text, style = TextStyle(color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold))
    }
}

private fun readBatteryPct(c: Context): Int = runCatching {
    val i = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    ((i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 80) ?: 80) * 100f / (i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)).toInt().coerceIn(0, 100)
}.getOrDefault(80)

private fun readBatteryTempC(c: Context): String = runCatching {
    "%.1f".format((c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 330) ?: 330) / 10f)
}.getOrDefault("33.0")

private fun readFreeRamMb(c: Context): Long = runCatching {
    val am = c.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val info = ActivityManager.MemoryInfo(); am?.getMemoryInfo(info); info.availMem / (1024L * 1024L)
}.getOrDefault(0L)

private fun toggleDeviceTorch(c: Context, on: Boolean): Boolean = runCatching {
    val cm = c.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
    val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return false
    cm.setTorchMode(id, on); true
}.getOrDefault(false)
