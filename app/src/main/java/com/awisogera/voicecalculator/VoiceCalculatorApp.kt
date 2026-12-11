package com.awisogera.voicecalculator

import android.app.Application
import androidx.room.Room
import com.awisogera.voicecalculator.data.BillingDatabase
import com.awisogera.voicecalculator.data.BillingRepository
import com.awisogera.voicecalculator.voice.SpeechRecognitionRepository
import com.awisogera.voicecalculator.voice.UnavailableSpeechEngine

class VoiceCalculatorApp : Application() {
    val bills by lazy {
        BillingRepository(Room.databaseBuilder(this, BillingDatabase::class.java, "bills.db").build())
    }
    val speech by lazy { SpeechRecognitionRepository(UnavailableSpeechEngine) }
}
