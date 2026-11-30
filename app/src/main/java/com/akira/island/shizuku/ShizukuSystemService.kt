package com.akira.island.shizuku
import android.content.Context
import android.os.Binder
import android.os.Process
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

@Keep
class ShizukuSystemService(context: Context) : IShizukuSystemBridge.Stub() {
    private val uid = context.applicationInfo.uid
    private fun auth() { val c = Binder.getCallingUid(); check(c == uid || c == 2000 || c == 0) }
    private fun sh(vararg a: String): Pair<Int, String> {
        val p = ProcessBuilder(*a).redirectErrorStream(true).start()
        if (!p.waitFor(4, TimeUnit.SECONDS)) { p.destroyForcibly(); return -1 to "TIMEOUT" }
        return p.exitValue() to p.inputStream.bufferedReader().use { it.readText().trim() }
    }
    override fun applyTecnoHiOsOptimizations(pkg: String, a11y: String, notif: String): Boolean {
        auth(); if (Process.myUid() != 2000 && Process.myUid() != 0) return false
        listOf("ACCESS_RESTRICTED_SETTINGS","SYSTEM_ALERT_WINDOW","RUN_IN_BACKGROUND","RUN_ANY_IN_BACKGROUND","START_FOREGROUND","WRITE_SETTINGS").forEach { sh("cmd","appops","set",pkg,it,"allow") }
        sh("cmd","deviceidle","whitelist","+$pkg"); sh("cmd","notification","allow_listener",notif)
        val (_, cur) = sh("settings","get","secure","enabled_accessibility_services")
        val set = cur.takeIf { it.isNotBlank() && it != "null" }?.split(':')?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
        if (set.add(a11y)) sh("settings","put","secure","enabled_accessibility_services",set.joinToString(":"))
        sh("settings","put","secure","accessibility_enabled","1"); setSystemAnimationScale(1f); return true
    }
    override fun setSystemAnimationScale(scale: Float): Boolean {
        auth(); val s = scale.coerceIn(0.5f, 1.5f).toString()
        return listOf("window_animation_scale","transition_animation_scale","animator_duration_scale").all { sh("settings","put","global",it,s).first == 0 }
    }
    override fun setStatusBarIconHide(hide: Boolean): Boolean {
        auth(); return sh("settings","put","secure","icon_blacklist",if (hide) "clock" else "null").first == 0
    }
    override fun runDiagnosticCheck(pkg: String): String {
        auth(); val (_, a) = sh("settings","get","secure","enabled_accessibility_services"); val (_, m) = sh("settings","get","global","animator_duration_scale"); val (_, d) = sh("cmd","deviceidle","whitelist")
        return "A11Y=${a.contains(pkg)} | ANIM=$m | DOZE=${d.lines().any { it.contains(pkg) }}"
    }
    override fun destroy() { auth(); exitProcess(0) }
}
