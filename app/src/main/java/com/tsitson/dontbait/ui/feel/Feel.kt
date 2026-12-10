package com.tsitson.dontbait.ui.feel

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.tsitson.dontbait.R
import com.tsitson.dontbait.data.Prefs

/**
 * Отклик на действия: звук и вибрация всегда звучат вместе.
 * Исследования «сочного» дизайна показывают, что именно синхронный отклик делает действие весомым.
 */
class Feel(context: Context, private val prefs: Prefs) {

    enum class Cue { STAMP, POP, SEND, FLAG, GOOD, BAD, LEVEL_UP, PRINTER, TICK }

    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()

    private val sounds: Map<Cue, Int> = mapOf(
        Cue.STAMP to pool.load(context, R.raw.stamp, 1),
        Cue.POP to pool.load(context, R.raw.pop, 1),
        Cue.SEND to pool.load(context, R.raw.send, 1),
        Cue.FLAG to pool.load(context, R.raw.flag, 1),
        Cue.GOOD to pool.load(context, R.raw.good, 1),
        Cue.BAD to pool.load(context, R.raw.bad, 1),
        Cue.LEVEL_UP to pool.load(context, R.raw.levelup, 1),
        Cue.PRINTER to pool.load(context, R.raw.printer, 1),
    )

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(VibratorManager::class.java))?.defaultVibrator
        else @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)

    fun play(cue: Cue) {
        if (prefs.sound) sounds[cue]?.let { pool.play(it, volumeOf(cue), volumeOf(cue), 1, 0, 1f) }
        if (prefs.haptics) vibrate(cue)
    }

    private fun volumeOf(cue: Cue) = when (cue) {
        Cue.STAMP, Cue.LEVEL_UP -> 1f
        Cue.POP, Cue.FLAG, Cue.SEND, Cue.TICK -> 0.55f
        else -> 0.8f
    }

    private fun vibrate(cue: Cue) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = composed(v, cue) ?: when (cue) {
            Cue.STAMP -> VibrationEffect.createWaveform(longArrayOf(0, 35, 25, 70), intArrayOf(0, 255, 0, 140), -1)
            Cue.BAD -> VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40), intArrayOf(0, 200, 0, 200), -1)
            Cue.GOOD, Cue.LEVEL_UP -> VibrationEffect.createWaveform(longArrayOf(0, 18, 70, 28), intArrayOf(0, 120, 0, 200), -1)
            Cue.POP, Cue.TICK, Cue.FLAG, Cue.SEND -> VibrationEffect.createOneShot(12, 90)
            Cue.PRINTER -> VibrationEffect.createWaveform(longArrayOf(0, 15, 45, 15, 45, 15, 45, 15), intArrayOf(0, 60, 0, 60, 0, 60, 0, 60), -1)
        }
        v.vibrate(effect)
    }

    /** На телефонах с хорошим вибромотором используем готовые «примитивы»: они ощущаются чище. */
    private fun composed(v: Vibrator, cue: Cue): VibrationEffect? {
        if (Build.VERSION.SDK_INT < 30) return null
        val needed = when (cue) {
            Cue.STAMP -> intArrayOf(VibrationEffect.Composition.PRIMITIVE_THUD, VibrationEffect.Composition.PRIMITIVE_CLICK)
            Cue.BAD -> intArrayOf(VibrationEffect.Composition.PRIMITIVE_THUD)
            Cue.GOOD, Cue.LEVEL_UP -> intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
            else -> intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK)
        }
        if (!v.areAllPrimitivesSupported(*needed)) return null
        val comp = VibrationEffect.startComposition()
        when (cue) {
            Cue.STAMP -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f, 40)
            Cue.BAD -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.7f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.7f, 70)
            Cue.GOOD -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.5f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.6f, 40)
            Cue.LEVEL_UP -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.8f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 60)
            Cue.PRINTER -> repeat(4) { comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f, 50) }
            else -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.6f)
        }
        return comp.compose()
    }
}

val LocalFeel = staticCompositionLocalOf<Feel?> { null }
