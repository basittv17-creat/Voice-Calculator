package com.awasigogera.voicecalculator

import android.os.Process
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Native initialization and inference smoke only. Silence supplies no recognition accuracy evidence. */
@RunWith(AndroidJUnit4::class)
class NativeSpeechSmokeTest {
    @Test fun urduNativeInitializationAndDecode() = decodeSilence("ur")
    @Test fun hindiNativeInitializationAndDecode() = decodeSilence("hi")

    private fun decodeSilence(language: String) {
        assertTrue("This native smoke expects a 64-bit process", Process.is64Bit())
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val folder = "models/$language"
        val model = OfflineModelConfig(
            moonshine = OfflineMoonshineModelConfig(
                preprocessor = "$folder/preprocess.onnx",
                encoder = "$folder/encode.onnx",
                uncachedDecoder = "$folder/uncached_decode.onnx",
                cachedDecoder = "$folder/cached_decode.onnx"
            ),
            tokens = "$folder/tokens.txt",
            numThreads = 2
        )
        val recognizer = OfflineRecognizer(assetManager = assets, config = OfflineRecognizerConfig(modelConfig = model))
        try {
            val stream = recognizer.createStream()
            try {
                stream.acceptWaveform(FloatArray(16000), 16000)
                recognizer.decode(stream)
                recognizer.getResult(stream)
            } finally {
                stream.release()
            }
        } finally {
            recognizer.release()
        }
    }
}
