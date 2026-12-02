package com.akira.island.island

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color

enum class AetherTheme(val title: String, val primary: Color, val secondary: Color, val glow: Color) {
    LIQUID_CYAN("Liquid Cyan", Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFF0EA5E9)),
    EMERALD_NEON("Emerald Neon", Color(0xFF00E676), Color(0xFF69F0AE), Color(0xFF00C853)),
    SUNSET_GOLD("Sunset Gold", Color(0xFFFBBF24), Color(0xFFF97316), Color(0xFFF59E0B)),
    CRIMSON_ROG("Crimson Pulse", Color(0xFFFF1744), Color(0xFFFF5252), Color(0xFFD50000)),
    PLATINUM_GLASS("Platinum", Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFFCBD5E1)),
    RGB_PRISM("RGB Prism", Color(0xFF38BDF8), Color(0xFFE879F9), Color(0xFF34D399)),
}

object AetherProStore {
    val badgeTags = listOf("KAIISENN", "GAMING", "FOCUS", "TURBO", "5F")
    val initialized = mutableStateOf(false)
    val liquidRimEnabled = mutableStateOf(true)
    val jellyTouchEnabled = mutableStateOf(true)
    val ambientAuraLevel = mutableStateOf(1)
    val themeIndex = mutableStateOf(0)
    val dockVisible = mutableStateOf(false)
    val activeToolTab = mutableStateOf(0)
    val timerDurationSec = mutableStateOf(25 * 60)
    val timerRemainingSec = mutableStateOf(25 * 60)
    val timerRunning = mutableStateOf(false)
    val stopwatchMs = mutableStateOf(0L)
    val stopwatchRunning = mutableStateOf(false)
    val torchOn = mutableStateOf(false)
    val unlockBadgeEnabled = mutableStateOf(true)
    val badgeTagIndex = mutableStateOf(0)
    val unlockPingSeq = mutableStateOf(0)
    private var prefs: SharedPreferences? = null

    fun ensureLoaded(context: Context) {
        if (initialized.value) return
        val sp = context.applicationContext.getSharedPreferences("aether_pro_prefs", Context.MODE_PRIVATE)
        prefs = sp
        liquidRimEnabled.value = sp.getBoolean("liquid_rim", true)
        jellyTouchEnabled.value = sp.getBoolean("jelly_touch", true)
        ambientAuraLevel.value = sp.getInt("ambient_aura", 1).coerceIn(0, 2)
        themeIndex.value = sp.getInt("theme_idx", 0).coerceIn(0, AetherTheme.values().lastIndex)
        unlockBadgeEnabled.value = sp.getBoolean("unlock_badge", true)
        badgeTagIndex.value = sp.getInt("badge_tag_idx", 0).coerceIn(0, badgeTags.lastIndex)
        val presetMin = sp.getInt("timer_min", 25).coerceIn(1, 90)
        timerDurationSec.value = presetMin * 60
        timerRemainingSec.value = presetMin * 60
        initialized.value = true
    }

    fun currentTheme(): AetherTheme = AetherTheme.values()[themeIndex.value.coerceIn(0, AetherTheme.values().lastIndex)]
    fun currentBadgeTag(): String = badgeTags[badgeTagIndex.value.coerceIn(0, badgeTags.lastIndex)]
    fun setLiquidRim(v: Boolean) { liquidRimEnabled.value = v; prefs?.edit()?.putBoolean("liquid_rim", v)?.apply() }
    fun setJellyTouch(v: Boolean) { jellyTouchEnabled.value = v; prefs?.edit()?.putBoolean("jelly_touch", v)?.apply() }
    fun cycleAmbientAura() { val n = (ambientAuraLevel.value + 1) % 3; ambientAuraLevel.value = n; prefs?.edit()?.putInt("ambient_aura", n)?.apply() }
    fun setTheme(i: Int) { val s = i.coerceIn(0, AetherTheme.values().lastIndex); themeIndex.value = s; prefs?.edit()?.putInt("theme_idx", s)?.apply() }
    fun setUnlockBadge(v: Boolean) { unlockBadgeEnabled.value = v; prefs?.edit()?.putBoolean("unlock_badge", v)?.apply() }
    fun cycleBadgeTag() { val n = (badgeTagIndex.value + 1) % badgeTags.size; badgeTagIndex.value = n; prefs?.edit()?.putInt("badge_tag_idx", n)?.apply() }
    fun setTimerPresetMinutes(m: Int) { val s = m.coerceIn(1, 90); timerRunning.value = false; timerDurationSec.value = s * 60; timerRemainingSec.value = s * 60; prefs?.edit()?.putInt("timer_min", s)?.apply() }
    fun toggleDock() { dockVisible.value = !dockVisible.value }
    fun triggerUnlockPreview() { unlockPingSeq.value += 1 }
}
