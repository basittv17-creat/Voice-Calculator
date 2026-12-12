package com.awasigogera.voicecalculator

import android.app.Application
import androidx.room.Room
import com.awasigogera.voicecalculator.data.BillingDatabase
import com.awasigogera.voicecalculator.data.BillingRepository
import com.awasigogera.voicecalculator.voice.SpeechRecognitionRepository
import com.awasigogera.voicecalculator.voice.localEngine

class VoiceCalculatorApp : Application() {
    val bills by lazy {
        BillingRepository(Room.databaseBuilder(this, BillingDatabase::class.java, "bills.db").addMigrations(com.awasigogera.voicecalculator.data.MIGRATION_1_2).build())
    }
    val speech by lazy { SpeechRecognitionRepository(localEngine(assets)) }
}
