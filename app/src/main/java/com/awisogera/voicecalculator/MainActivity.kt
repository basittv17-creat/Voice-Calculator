package com.awasigogera.voicecalculator

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.awasigogera.voicecalculator.export.BillExports
import com.awasigogera.voicecalculator.export.BillPrintAdapter
import com.awasigogera.voicecalculator.export.ExportFormat
import com.awasigogera.voicecalculator.ui.BillViewModel
import com.awasigogera.voicecalculator.ui.CalculatorUi
import com.awasigogera.voicecalculator.ui.Notice
import com.awasigogera.voicecalculator.ui.PendingExport
import com.awasigogera.voicecalculator.ui.notice
import com.awasigogera.voicecalculator.ui.pick
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model: BillViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as VoiceCalculatorApp
                BillViewModel(app.bills, app.speech)
            }
        }
    }
    private val microphone = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
            model.microphoneResult(it)
        } else model.cancelVoice()
    }
    private val destination = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val export = model.pendingExport
        model.pendingExport = null
        if (result.resultCode != Activity.RESULT_OK || export == null) return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        runExport {
            BillExports.save(applicationContext, uri, export.document, export.format)
            model.notice = Notice.EXPORTED
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            CalculatorUi(
                model = model,
                onMicrophone = {
                    val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    model.voiceAction(granted) { microphone.launch(Manifest.permission.RECORD_AUDIO) }
                },
                onExport = ::chooseDestination,
                onShare = ::share,
                onPrint = ::print
            )
        }
    }

    override fun onPause() {
        model.stopMicrophone()
        super.onPause()
    }

    private fun chooseDestination(format: ExportFormat) {
        if (model.pendingExport != null || model.exportBusy) return
        val document = model.document() ?: return
        model.pendingExport = PendingExport(document, format)
        try {
            destination.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = format.mime
                putExtra(Intent.EXTRA_TITLE, "${document.fileName}.${format.extension}")
            })
        } catch (_: Exception) {
            model.pendingExport = null
            model.notice = Notice.IO_ERROR
        }
    }

    private fun share(format: ExportFormat) {
        val document = model.document() ?: return
        runExport {
            val intent = BillExports.share(applicationContext, document, format)
            startActivity(Intent.createChooser(intent, document.language.pick("بل شیئر کریں", "बिल साझा करें")))
        }
    }

    private fun print() {
        val document = model.document() ?: return
        try {
            val service = getSystemService(Context.PRINT_SERVICE) as PrintManager
            val adapter = BillPrintAdapter(document, document.language.notice(Notice.IO_ERROR))
            service.print(document.fileName, adapter,
                PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
        } catch (_: Exception) {
            model.notice = Notice.IO_ERROR
        }
    }

    private fun runExport(action: suspend () -> Unit) {
        if (model.exportBusy) return
        model.exportBusy = true
        lifecycleScope.launch {
            try {
                action()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                model.notice = Notice.IO_ERROR
            } finally {
                model.exportBusy = false
            }
        }
    }
}
