package com.awasigogera.voicecalculator.voice

import android.content.res.AssetManager

@Suppress("UNUSED_PARAMETER")
fun localEngine(assets: AssetManager): SpeechRecognitionEngine = UnavailableSpeechEngine
