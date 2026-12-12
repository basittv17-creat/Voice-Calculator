package com.awasigogera.voicecalculator

import com.awasigogera.voicecalculator.voice.ActivityGate
import org.junit.Assert.*
import org.junit.Test

class ActivityGateTest {
    @Test fun silenceDcAndHiss() {
        for (frame in listOf(ShortArray(320), ShortArray(320){ 700 }, ShortArray(320){ if(it%2==0) 500 else -500 })) {
            val gate = ActivityGate()
            repeat(100) { assertFalse(gate.feed(frame,320)) }
            assertFalse(gate.active)
        }
    }
    @Test fun quietAndNormalToneAttackAndRelease() {
        for (amp in listOf(95,2400)) {
            val gate = ActivityGate()
            val frame = ShortArray(320){ (amp*kotlin.math.sin(it*0.09)).toInt().toShort() }
            repeat(3) { assertFalse(gate.feed(frame,320)) }
            assertTrue(gate.feed(frame,320))
            repeat(18) { gate.feed(ShortArray(320),320) }
            assertFalse(gate.active)
        }
    }
}
