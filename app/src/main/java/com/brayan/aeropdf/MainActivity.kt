package com.brayan.aeropdf

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.brayan.aeropdf.ui.components.AeroBackground
import com.brayan.aeropdf.ui.components.AeroToast
import com.brayan.aeropdf.ui.components.BusyOverlay
import com.brayan.aeropdf.ui.components.ConfirmDialog
import com.brayan.aeropdf.ui.screens.HomeScreen
import com.brayan.aeropdf.ui.screens.PagesScreen
import com.brayan.aeropdf.ui.screens.ViewerScreen
import com.brayan.aeropdf.ui.theme.AeroTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val vm: PdfViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            AeroTheme {
                AeroApp(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            else -> null
        }
        if (uri != null) vm.open(uri)
    }
}

@Composable
fun AeroApp(vm: PdfViewModel) {
    var confirmExit by remember { mutableStateOf(false) }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.open(uri)
    }
    val mergeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.mergeWith(uri)
    }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) vm.saveTo(uri)
    }
    val shareLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    LaunchedEffect(vm.message) {
        if (vm.message != null) {
            delay(2800)
            vm.message = null
        }
    }

    BackHandler(enabled = vm.screen != Screen.HOME) {
        when (vm.screen) {
            Screen.PAGES -> {
                vm.screen = Screen.VIEWER
            }
            Screen.VIEWER -> {
                if (vm.dirty) {
                    confirmExit = true
                } else {
                    vm.closeDocument()
                }
            }
            Screen.HOME -> {}
        }
    }

    AeroBackground {
        when (vm.screen) {
            Screen.HOME -> HomeScreen(
                recents = vm.recents,
                onOpenPicker = { openLauncher.launch(arrayOf("application/pdf")) },
                onOpenRecent = { vm.open(it.uri.toUri()) },
                onRemoveRecent = { vm.removeRecent(it) }
            )
            Screen.VIEWER -> ViewerScreen(
                vm = vm,
                onBack = {
                    if (vm.dirty) {
                        confirmExit = true
                    } else {
                        vm.closeDocument()
                    }
                },
                onSave = { saveLauncher.launch(vm.suggestedName()) },
                onShare = { vm.share { shareLauncher.launch(it) } }
            )
            Screen.PAGES -> PagesScreen(
                vm = vm,
                onBack = { vm.screen = Screen.VIEWER },
                onMerge = { mergeLauncher.launch(arrayOf("application/pdf")) }
            )
        }

        Box(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 150.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            AeroToast(vm.message)
        }

        BusyOverlay(vm.busy)
    }

    if (confirmExit) {
        ConfirmDialog(
            title = "Cambios sin guardar",
            text = "Tienes cambios que no has guardado. ¿Salir de todos modos?",
            confirmText = "Salir",
            onConfirm = {
                confirmExit = false
                vm.closeDocument()
            },
            onDismiss = { confirmExit = false },
            dismissText = "Seguir editando"
        )
    }
}
