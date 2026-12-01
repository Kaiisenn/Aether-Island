package com.akira.island.shizuku
import android.content.*
import android.content.pm.PackageManager
import android.os.IBinder
import com.akira.island.data.*
import com.akira.island.service.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import rikka.shizuku.Shizuku

object ShizukuTurboManager {
    private val _statusLog = MutableStateFlow("Siap menghubungkan ke Shizuku...")
    val statusLog = _statusLog.asStateFlow()
    fun isShizukuRunning() = runCatching { Shizuku.pingBinder() && !Shizuku.isPreV11() }.getOrDefault(false)
    fun isShizukuReady() = runCatching { isShizukuRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
    fun requestShizukuPermission(code: Int = 5050) = runCatching {
        if (isShizukuRunning() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) { Shizuku.requestPermission(code); _statusLog.value = "Klik Izinkan di popup Shizuku." }
        else if (!isShizukuRunning()) _statusLog.value = "Buka aplikasi Shizuku dulu."
    }
    fun applyTecnoPova5ProPreset() {
        SettingsRepo.update { copy(enabled=true,liquidGlass=true,backdropBlur=true,glassOpacity=74,glassBlurStrength=65,fxRate=FxRate.MAX,fxBlur=true,fxEqualizer=true,fxGlow=true,expandStyle=ExpandStyle.LIQUID_JELLY,liquidExpand=true,elasticity=Elasticity.MEDIUM,width=112,height=33,offsetX=0,offsetY=10,cameraGap=32,activeWidth=44,activeExtra=6,notch=false) }
        _statusLog.value = "Preset Liquid Glass 120Hz aktif."
    }
    suspend fun injectPrivilegedFixes(context: Context, animScale: Float = 1f, hideClock: Boolean = false): Boolean {
        if (!isShizukuReady()) { requestShizukuPermission(); return false }
        _statusLog.value = "Inject bypass HiOS via Shizuku..."
        val args = Shizuku.UserServiceArgs(ComponentName(context, ShizukuSystemService::class.java)).tag("tecno-island-bridge-v1").version(1).daemon(false).debuggable(false).processNameSuffix("shizuku_bridge")
        val def = CompletableDeferred<IShizukuSystemBridge?>()
        val conn = object : ServiceConnection {
            override fun onServiceConnected(n: ComponentName?, s: IBinder?) { def.complete(IShizukuSystemBridge.Stub.asInterface(s)) }
            override fun onServiceDisconnected(n: ComponentName?) { if (!def.isCompleted) def.complete(null) }
        }
        return try {
            Shizuku.bindUserService(args, conn)
            val b = withTimeoutOrNull(4500L) { def.await() } ?: run { _statusLog.value = "Gagal bind Shizuku."; return false }
            val ok = b.applyTecnoHiOsOptimizations(context.packageName, ComponentName(context, IslandService::class.java).flattenToString(), ComponentName(context, NotifListener::class.java).flattenToString())
            b.setSystemAnimationScale(animScale); b.setStatusBarIconHide(hideClock)
            val d = b.runDiagnosticCheck(context.packageName); _statusLog.value = if (ok) "Sukses! $d" else "Gagal shell."; ok
        } catch (t: Throwable) { _statusLog.value = "Error: ${t.message}"; false } finally { runCatching { Shizuku.unbindUserService(args, conn, true) } }
    }
}
