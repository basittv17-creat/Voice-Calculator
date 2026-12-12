package com.awasigogera.voicecalculator

import android.os.Build
import android.os.Process
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.Batch
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Real pinned model inference from approved public test PCM; bypasses hardware mic by design. */
@RunWith(AndroidJUnit4::class)
class OfflineSpeechFixtureTest {
    @Test fun bothModelsRecognizeReviewedGroceryAudio() {
        val inst = InstrumentationRegistry.getInstrumentation()
        assertTrue("ARM64 runtime required", "arm64-v8a" in Build.SUPPORTED_ABIS && Process.is64Bit())
        val fixtures = inst.context.assets
        val appAssets = inst.targetContext.assets
        val cases = JSONArray(fixtures.open("speech-fixtures/cases.json").bufferedReader().use { it.readText() })
        for (lang in listOf("ur", "hi")) {
            val folder = "models/" + lang
            val model = OfflineModelConfig(moonshine = OfflineMoonshineModelConfig(
                preprocessor = "$folder/preprocess.onnx", encoder = "$folder/encode.onnx",
                uncachedDecoder = "$folder/uncached_decode.onnx", cachedDecoder = "$folder/cached_decode.onnx"),
                tokens = "$folder/tokens.txt", numThreads = 2)
            val recognizer = OfflineRecognizer(assetManager = appAssets, config = OfflineRecognizerConfig(modelConfig = model))
            try {
                var count = 0
                for (i in 0 until cases.length()) {
                    val case = cases.getJSONObject(i)
                    if (case.getString("language") != lang) continue
                    count++
                    val filename = case.getString("file")
                    val bytes = fixtures.open("speech-fixtures/" + filename).use { it.readBytes() }
                    val samples = pcm(bytes)
                    val stream = recognizer.createStream()
                    val text = try {
                        stream.acceptWaveform(samples, 16000)
                        recognizer.decode(stream)
                        recognizer.getResult(stream).text.trim()
                    } finally {
                        stream.release()
                        samples.fill(0f)
                        bytes.fill(0)
                    }
                    Log.i("VoiceFixture", filename + " => " + text)
                    val rows = Batch.parse(text)
                    val expected = case.getJSONArray("rows")
                    assertEquals(filename + ": row count", expected.length(), rows.size)
                    val items = rows.mapIndexed { index, row ->
                        val e = expected.getJSONObject(index)
                        // A bare/ambiguous price is not silently accepted in this explicit fixture gate.
                        val item = requireNotNull(row.item(Currency.PKR)) { filename + ": ambiguous or invalid row: " + row.raw }
                        val names = e.getJSONArray("names")
                        assertTrue(filename + ": item name " + item.name,
                            (0 until names.length()).any { names.getString(it).equals(item.name, ignoreCase = true) })
                        assertEquals(0, item.quantity.compareTo(e.getString("quantity").toBigDecimal()))
                        assertEquals(UnitType.valueOf(e.getString("unit")), item.unit)
                        assertEquals(PriceMode.valueOf(e.getString("mode")), item.mode)
                        assertEquals(0, item.price.compareTo(e.getString("price").toBigDecimal()))
                        assertEquals(0, item.lineTotal(Currency.PKR).compareTo(e.getString("lineTotal").toBigDecimal()))
                        item
                    }
                    assertEquals(filename, 0, subtotal(Draft(items = items)).compareTo(case.getString("expectedTotal").toBigDecimal()))
                }
                assertTrue("At least four actual recordings per language", count >= 4)
            } finally {
                recognizer.release()
            }
        }
    }

    private fun pcm(bytes: ByteArray): FloatArray {
        // Fixture contract: canonical 44-byte PCM WAV, no metadata chunks.
        require(bytes.size >= 44 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF")
        require(String(bytes, 8, 4, Charsets.US_ASCII) == "WAVE")
        require(String(bytes, 12, 4, Charsets.US_ASCII) == "fmt ")
        require(String(bytes, 36, 4, Charsets.US_ASCII) == "data")
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(b.getInt(16) == 16 && b.getShort(20).toInt() == 1 && b.getShort(22).toInt() == 1)
        require(b.getInt(24) == 16000 && b.getShort(34).toInt() == 16)
        val size = b.getInt(40)
        require(size == bytes.size - 44 && size % 2 == 0 && size / 2 in 1600..240000)
        return FloatArray(size / 2) { b.getShort(44 + it * 2) / 32768f }
    }
}
