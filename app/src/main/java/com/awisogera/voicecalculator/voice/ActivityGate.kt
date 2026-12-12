package com.awasigogera.voicecalculator.voice

import kotlin.math.sqrt

/** 20 ms mono PCM16. Reject DC and rapid hiss. Activity is not recognition. */
internal class ActivityGate {
    var floor = 22.0
        private set
    var peak = 0
        private set
    var rms = 0.0
        private set
    var active = false
        private set
    private var attack = 0
    private var release = 0
    fun feed(samples: ShortArray, end: Int): Boolean {
        var sum = 0.0
        var power = 0.0
        var crossings = 0
        for (i in end-320 until end) {
            val x = samples[i].toInt()
            peak = maxOf(peak, kotlin.math.abs(x))
            sum += x
            power += x*x
            if (i > end-320 && (x < 0) != (samples[i-1] < 0)) crossings++
        }
        rms = sqrt(maxOf(0.0, power/320 - sum*sum/102400))
        val hit = crossings in 1..126 && rms > maxOf(32.0, floor * if (active) 1.55 else 2.3)
        if (!hit) floor += (rms.coerceIn(12.0, 600.0)-floor)*0.055
        attack = if (hit) attack+1 else 0
        release = if (hit) 0 else release+1
        if (attack >= 4) active = true
        if (release >= 18) active = false
        return hit && active
    }
}
