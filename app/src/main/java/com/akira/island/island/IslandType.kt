package com.akira.island.island

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.akira.island.data.IslandFont
import com.akira.island.data.IslandSettings
import com.akira.island.ui.Inter
import java.io.File

/**
 * Шрифт и толщина текста острова из «Оформления → Шрифт»: Inter (по умолчанию), шрифт системы или свой файл.
 * Значения — состояние Compose: сменили шрифт в настройках — остров перерисовывается сам.
 */
object IslandType {
    var family: FontFamily by mutableStateOf(Inter)
        private set

    /** На сколько ступеней (по 100) толще или тоньше весь текст острова */
    var shift: Int by mutableIntStateOf(0)
        private set

    var actionAccent: Color? by mutableStateOf(null)
        private set

    private var key: String? = null

    /** Применить настройки. Зовут служба острова и экран настроек при каждой их смене — повтор ничего не делает. */
    fun apply(context: Context, s: IslandSettings) {
        val k = "${s.islandFont}|${s.customFontFile}"
        if (k != key) {
            key = k
            family = when (s.islandFont) {
                IslandFont.INTER -> Inter
                // Шрифт системы — тот, что выбран в настройках телефона (у многих оболочек — свой)
                IslandFont.SYSTEM -> FontFamily.Default
                IslandFont.CUSTOM -> customFamily(context, s.customFontFile) ?: Inter
            }
        }
        shift = s.fontWeightShift.coerceIn(-1, 2)
        actionAccent = if (s.actionColorEnabled) Color(s.actionColor) else null
    }

    /** Папка своих шрифтов: в личной папке приложения, выбранный файл после копирования не нужен. */
    fun fontsDir(context: Context) = File(context.filesDir, "fonts")

    /** Читается ли файл как шрифт: проверяем при выборе, чтобы не сломать остров. */
    fun isFont(file: File): Boolean = runCatching { Typeface.createFromFile(file) != null }.getOrDefault(false)

    private fun customFamily(context: Context, name: String): FontFamily? {
        if (name.isEmpty()) return null
        val f = File(fontsDir(context), name)
        if (!f.isFile || !isFont(f)) return null
        return runCatching { FontFamily(Font(f)) }.getOrNull()
    }
}

/** Толщина с поправкой из настроек: «Жирнее» делает обычный текст средним, средний — полужирным и т. д. */
val FontWeight.island: FontWeight
    get() {
        val shift = IslandType.shift
        return if (shift == 0) this else FontWeight((weight + shift * 100).coerceIn(100, 900))
    }

private fun TextStyle.islandText(family: FontFamily): TextStyle =
    copy(fontFamily = family, fontWeight = (fontWeight ?: FontWeight.Normal).island)

/** Стили Material 3 для острова: выбранный шрифт и толщина. */
private fun islandTypography(family: FontFamily): Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.islandText(family),
        displayMedium = t.displayMedium.islandText(family),
        displaySmall = t.displaySmall.islandText(family),
        headlineLarge = t.headlineLarge.islandText(family),
        headlineMedium = t.headlineMedium.islandText(family),
        headlineSmall = t.headlineSmall.islandText(family),
        titleLarge = t.titleLarge.islandText(family),
        titleMedium = t.titleMedium.islandText(family),
        titleSmall = t.titleSmall.islandText(family),
        bodyLarge = t.bodyLarge.islandText(family),
        bodyMedium = t.bodyMedium.islandText(family),
        bodySmall = t.bodySmall.islandText(family),
        labelLarge = t.labelLarge.islandText(family),
        labelMedium = t.labelMedium.islandText(family),
        labelSmall = t.labelSmall.islandText(family),
    )
}

/** Тема острова: тёмная, с его шрифтом. Ей обёрнуты окно острова и пример острова в настройках. */
@Composable
fun IslandTheme(content: @Composable () -> Unit) {
    val family = IslandType.family
    val shift = IslandType.shift
    val typography = remember(family, shift) { islandTypography(family) }
    MaterialTheme(colorScheme = darkColorScheme(), typography = typography, content = content)
}

/**
 * Размер текста и значков из «Оформления» ([percent], 100 — как задумано). Меняется плотность, а не места:
 * ширина, которую дали снаружи, остаётся той же, внутри всё рисуется крупнее или мельче.
 */
@Composable
fun Scaled(percent: Int, content: @Composable () -> Unit) {
    if (percent == 100) {
        content()
        return
    }
    val d = LocalDensity.current
    val k = percent.coerceIn(70, 130) / 100f
    CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale), content = content)
}

/**
 * Остров «У камеры» в альбомной ориентации: всё внутри раскладывается как в портрете (ширина — вдоль края
 * с камерой) и поворачивается на [degrees] (−90 — камера слева, 90 — справа). Касания и границы для окна
 * касаний Compose пересчитывает с поворотом сам.
 */
@Composable
fun Rotated(degrees: Int, s: IslandSettings = IslandSettings(), expanded: Boolean = false, content: @Composable () -> Unit) {
    if (degrees == 0) { content(); return }
    val conf = LocalConfiguration.current
    val portrait = remember(conf) { Configuration(conf).apply { val w = screenWidthDp; screenWidthDp = screenHeightDp; screenHeightDp = w; orientation = Configuration.ORIENTATION_PORTRAIT } }
    if (!s.landscapeSwingExpand) {
        CompositionLocalProvider(LocalConfiguration provides portrait) {
            Layout(content) { ms, cs ->
                val along = cs.maxHeight; val inward = cs.maxWidth
                val ps = ms.map { it.measure(Constraints.fixed(along, inward)) }
                layout(cs.maxWidth, cs.maxHeight) { ps.forEach { p -> if (degrees < 0) p.placeWithLayer(0, along) { rotationZ = -90f; transformOrigin = TransformOrigin(0f, 0f) } else p.placeWithLayer(inward, 0) { rotationZ = 90f; transformOrigin = TransformOrigin(0f, 0f) } } }
            }
        }; return
    }
    val den = LocalDensity.current
    val spd = (s.landscapeSwingSpeedPercent / 100f).coerceIn(0.45f, 2f)
    val bnc = (s.landscapeSwingBouncePercent / 100f).coerceIn(0f, 1f)
    val prog by animateFloatAsState(if (expanded) 1f else 0f, spring((0.95f - 0.45f * bnc).coerceIn(0.45f, 0.96f), (285f * spd).coerceIn(110f, 650f)), label = "land_swing")
    var cW by remember { mutableFloatStateOf(0f) }
    var cH by remember { mutableFloatStateOf(0f) }
    val pad = with(den) { 24.dp.toPx() }; val topOff = with(den) { s.topOffset.dp.toPx() }; val offX = with(den) { s.offsetX.dp.toPx() }
    val gapX = with(den) { s.landscapeCardOffsetX.dp.toPx() }; val topM = with(den) { 14.dp.toPx() }; val arcH = with(den) { 14.dp.toPx() }
    val pLen = if (cW > 10f) cW else with(den) { 126.dp.toPx() }
    val pThk = if (cH > 10f) cH else with(den) { s.height.dp.toPx() }
    CompositionLocalProvider(LocalConfiguration provides portrait) {
        Box(Modifier) {
            if (s.landscapeAnchorPill && prog > 0.01f) {
                val al = (prog * 4f).coerceIn(0f, 1f)
                Layout({ Box(Modifier.size(with(den) { pThk.toDp() }, with(den) { pLen.toDp() }).clip(CircleShape).background(Color.Black.copy(alpha = al))) }) { ms, cs ->
                    val sw = cs.maxWidth.toFloat(); val sh = cs.maxHeight.toFloat()
                    val ax = if (degrees < 0) topOff + pThk / 2f else sw - topOff - pThk / 2f
                    val ay = if (degrees < 0) sh / 2f - offX else sh / 2f + offX
                    val p = ms.first().measure(Constraints())
                    layout(cs.maxWidth, cs.maxHeight) { p.place((ax - p.width / 2f).roundToInt(), (ay - p.height / 2f).roundToInt()) }
                }
            }
            Layout(content) { ms, cs ->
                val sw = cs.maxWidth.toFloat(); val sh = cs.maxHeight.toFloat()
                val ps = ms.map { it.measure(Constraints(maxWidth = minOf(cs.maxWidth, cs.maxHeight), maxHeight = cs.maxHeight)) }
                ps.firstOrNull()?.let { m -> if (!expanded && prog < 0.05f) { val wc = (m.width - 2f * pad).coerceAtLeast(36f); val hc = (m.height - 2f * pad).coerceAtLeast(24f); if (wc > 0f && hc > 0f) { cW = wc; cH = hc } } }
                val thk = if (cH > 10f) cH else pThk
                val ax = if (degrees < 0) topOff + thk / 2f else sw - topOff - thk / 2f
                val ay = if (degrees < 0) sh / 2f - offX else sh / 2f + offX
                val sRot = if (degrees < 0) -90f else 90f; val arc = sin(prog * PI).toFloat()
                layout(cs.maxWidth, cs.maxHeight) {
                    ps.forEach { p ->
                        val cw = (p.width - 2f * pad).coerceAtLeast(40f); val ch = (p.height - 2f * pad).coerceAtLeast(32f)
                        val tx = (if (degrees < 0) topOff + thk + gapX + cw / 2f else sw - topOff - thk - gapX - cw / 2f).coerceIn(p.width / 2f, (sw - p.width / 2f).coerceAtLeast(p.width / 2f))
                        val ty = (topM + ch / 2f).coerceIn(p.height / 2f, (sh - p.height / 2f).coerceAtLeast(p.height / 2f))
                        val cx = ax + (tx - ax) * prog; val cy = ay + (ty - ay) * prog - arc * arcH; val sc = 1f + arc * 0.03f
                        p.placeWithLayer((cx - p.width / 2f).roundToInt(), (cy - p.height / 2f).roundToInt()) { rotationZ = sRot * (1f - prog); scaleX = sc; scaleY = sc; transformOrigin = TransformOrigin.Center }
                    }
                }
            }
        }
    }
}
