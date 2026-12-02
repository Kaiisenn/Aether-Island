package com.akira.island.island

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AetherStudioSection() {
    val ctx = LocalContext.current
    LaunchedEffect(ctx) { AetherProStore.ensureLoaded(ctx) }
    val th = AetherProStore.currentTheme()
    val rim = AetherProStore.liquidRimEnabled.value
    val jelly = AetherProStore.jellyTouchEnabled.value
    val aura = AetherProStore.ambientAuraLevel.value
    val unlockOn = AetherProStore.unlockBadgeEnabled.value
    val dockOpen = AetherProStore.dockVisible.value
    val curMin = (AetherProStore.timerDurationSec.value / 60).coerceAtLeast(1)

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF07080C))
            .border(1.dp, Brush.linearGradient(listOf(th.primary.copy(0.45f), Color.White.copy(0.12f), th.secondary.copy(0.35f))), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(th.primary))
                Spacer(Modifier.width(8.dp))
                BasicText("AETHER STUDIO PRO", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp))
            }
            Box(Modifier.clip(CircleShape).background(th.primary.copy(0.16f)).border(1.dp, th.primary.copy(0.45f), CircleShape).padding(horizontal = 9.dp, vertical = 3.dp)) {
                BasicText("120 FPS GLASS", style = TextStyle(color = th.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioPillBtn(if (dockOpen) "Tutup Quick Dock" else "Buka Quick Dock", th.primary, dockOpen, Modifier.weight(1f)) { AetherProStore.toggleDock() }
            StudioPillBtn("Tes Unlock Badge", th.secondary, false, Modifier.weight(1f)) { AetherProStore.triggerUnlockPreview() }
        }
        Spacer(Modifier.height(14.dp))
        BasicText("Tema Liquid Glass Rim", style = TextStyle(color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Medium))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AetherTheme.values().forEachIndexed { idx, item ->
                val sel = idx == AetherProStore.themeIndex.value
                Row(
                    modifier = Modifier.clip(CircleShape).background(if (sel) item.primary.copy(0.20f) else Color(0xFF10131A))
                        .border(1.dp, if (sel) item.primary else Color.White.copy(0.10f), CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { AetherProStore.setTheme(idx) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(item.primary))
                    Spacer(Modifier.width(6.dp))
                    BasicText(item.title, style = TextStyle(color = if (sel) Color.White else Color(0xFFCBD5E1), fontSize = 11.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        StudioRow("Liquid Glass Specular Rim", "Kilau tepi kaca dinamis di kapsul island", if (rim) "AKTIF" else "MATI", rim, th.primary) { AetherProStore.setLiquidRim(!rim) }
        Spacer(Modifier.height(8.dp))
        StudioRow("Jelly Touch Bounce & Haptic", "Membal elastis 120Hz saat kapsul disentuh", if (jelly) "AKTIF" else "MATI", jelly, th.primary) { AetherProStore.setJellyTouch(!jelly) }
        Spacer(Modifier.height(8.dp))
        StudioRow("Ambient Edge Glow Aura", "Pendaran cahaya lembut di belakang kapsul", when (aura) { 1 -> "HALUS"; 2 -> "TERANG"; else -> "MATI" }, aura > 0, th.secondary) { AetherProStore.cycleAmbientAura() }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0D1017)).border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { AetherProStore.setUnlockBadge(!unlockOn) }) {
                BasicText("Unlock Welcome Monogram", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(2.dp))
                BasicText("Ketuk tag untuk ganti label", style = TextStyle(color = Color(0xFF94A3B8), fontSize = 10.sp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(CircleShape).background(th.primary.copy(0.16f)).border(1.dp, th.primary.copy(0.45f), CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { AetherProStore.cycleBadgeTag() }.padding(horizontal = 9.dp, vertical = 5.dp)) {
                    BasicText(AetherProStore.currentBadgeTag(), style = TextStyle(color = th.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                }
                Spacer(Modifier.width(6.dp))
                Box(Modifier.clip(CircleShape).background(if (unlockOn) th.primary else Color(0xFF1E293B))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { AetherProStore.setUnlockBadge(!unlockOn) }.padding(horizontal = 9.dp, vertical = 5.dp)) {
                    BasicText(if (unlockOn) "ON" else "OFF", style = TextStyle(color = if (unlockOn) Color(0xFF050507) else Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText("Preset Focus Timer", style = TextStyle(color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Medium))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(5, 15, 25, 45).forEach { mins ->
                    val sel = curMin == mins
                    Box(Modifier.clip(CircleShape).background(if (sel) th.primary else Color(0xFF10131A)).border(1.dp, if (sel) th.primary else Color.White.copy(0.10f), CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { AetherProStore.setTimerPresetMinutes(mins) }.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        BasicText("${mins}m", style = TextStyle(color = if (sel) Color(0xFF050507) else Color(0xFFCBD5E1), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPillBtn(label: String, accent: Color, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(if (active) accent.copy(0.24f) else Color(0xFF111520))
            .border(1.dp, accent.copy(if (active) 0.75f else 0.35f), RoundedCornerShape(14.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).padding(vertical = 10.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)) }
}

@Composable
private fun StudioRow(title: String, sub: String, valTxt: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0D1017)).border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(14.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.height(2.dp))
            BasicText(sub, style = TextStyle(color = Color(0xFF94A3B8), fontSize = 10.sp))
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.clip(CircleShape).background(if (active) accent else Color(0xFF1E293B)).padding(horizontal = 10.dp, vertical = 5.dp)) {
            BasicText(valTxt, style = TextStyle(color = if (active) Color(0xFF050507) else Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold))
        }
    }
}
