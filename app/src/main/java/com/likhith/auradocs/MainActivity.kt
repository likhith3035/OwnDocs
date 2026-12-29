package com.likhith.auradocs

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.data.ExportResult
import com.likhith.auradocs.data.VaultRepository
import com.likhith.auradocs.docx.WordDocument
import com.likhith.auradocs.docx.WordTemplates
import com.likhith.auradocs.engine.MlKitScannerEngine
import com.likhith.auradocs.ui.AuraDocsViewModel
import com.likhith.auradocs.ui.ThemePreference
import com.likhith.auradocs.ui.components.AuraFloatingDock
import com.likhith.auradocs.ui.components.AuraHairlineCard
import com.likhith.auradocs.ui.components.LocalAppResources
import com.likhith.auradocs.ui.components.ProcessingOverlay
import com.likhith.auradocs.ui.components.WHATSAPP_GREEN
import com.likhith.auradocs.ui.components.WhatsAppDirectDialog
import com.likhith.auradocs.ui.components.WhatsAppIcon
import com.likhith.auradocs.ui.components.appText
import com.likhith.auradocs.ui.components.rememberLocalizedResources
import com.likhith.auradocs.pipeline.ExtractedFieldType
import com.likhith.auradocs.pipeline.SmartFieldExtractor
import com.likhith.auradocs.ui.screens.AnnotateScreen
import com.likhith.auradocs.ui.screens.CameraXStudioScreen
import com.likhith.auradocs.ui.screens.DirectPdfSignerScreen
import com.likhith.auradocs.ui.screens.PassportStudioScreen
import com.likhith.auradocs.ui.screens.PdfPagePickerScreen
import com.likhith.auradocs.ui.screens.PdfPickerPurpose
import com.likhith.auradocs.ui.screens.CompressionLabScreen
import com.likhith.auradocs.ui.screens.ConvertHubScreen
import com.likhith.auradocs.ui.screens.CropLoupeScreen
import com.likhith.auradocs.ui.screens.DocumentEditorScreen
import com.likhith.auradocs.ui.screens.HomeDashboardScreen
import com.likhith.auradocs.ui.screens.PageReorderScreen
import com.likhith.auradocs.ui.screens.RedactScreen
import com.likhith.auradocs.ui.screens.SettingsScreen
import com.likhith.auradocs.ui.screens.SignatureOverlayScreen
import com.likhith.auradocs.ui.screens.TextStampScreen
import com.likhith.auradocs.ui.screens.ToolsScreen
import com.likhith.auradocs.ui.screens.VaultScreen
import com.likhith.auradocs.ui.screens.WatermarkScreen
import com.likhith.auradocs.ui.screens.WordEditorScreen
import com.likhith.auradocs.ui.theme.AuraDocsTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private data class IncomingShare(
    val imageUris: List<Uri> = emptyList(),
    val pdfUri: Uri? = null,
    val docxUri: Uri? = null,
    val textUri: Uri? = null,
    val textKind: String = "txt",
)

class MainActivity : AppCompatActivity() {
    private val pendingShare = MutableStateFlow<IncomingShare?>(null)
    private val pendingShortcut = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            extractShare(intent)?.let { pendingShare.value = it }
            intent?.action?.takeIf { it.startsWith("owndocs.shortcut.") }?.let { pendingShortcut.value = it }
        }
        setContent {
            val vm: AuraDocsViewModel = viewModel()
            val state by vm.state.collectAsStateWithLifecycle()
            val share by pendingShare.collectAsStateWithLifecycle()
            val shortcut by pendingShortcut.collectAsStateWithLifecycle()

            LaunchedEffect(share) {
                val incoming = share ?: return@LaunchedEffect
                when {
                    incoming.imageUris.isNotEmpty() -> vm.handleSharedImages(incoming.imageUris)
                    incoming.pdfUri != null -> vm.setSharedPdfUri(incoming.pdfUri)
                    incoming.docxUri != null -> vm.importDocxToStudio(incoming.docxUri)
                    incoming.textUri != null -> vm.importTextFileToWord(incoming.textUri, incoming.textKind)
                }
                pendingShare.value = null
            }

            LaunchedEffect(shortcut) {
                val act = shortcut ?: return@LaunchedEffect
                when (act) {
                    "owndocs.shortcut.PASSPORT" -> vm.openPassportStudio(null)
                    "owndocs.shortcut.COMPRESS" -> vm.openCompressionLab(true)
                    "owndocs.shortcut.SCAN" -> vm.openCameraStudio(true, DocMode.CERTIFICATE)
                    "owndocs.shortcut.WHATSAPP" -> vm.selectTab(3)
                }
                pendingShortcut.value = null
            }

            val dark = when (state.themeMode) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
            }
            val localizedRes = rememberLocalizedResources(state.appLanguage)
            AuraDocsTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalAppResources provides localizedRes) {
                    AuraDocsRoot(vm, this)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractShare(intent)?.let { pendingShare.value = it }
        intent.action?.takeIf { it.startsWith("owndocs.shortcut.") }?.let { pendingShortcut.value = it }
    }

    private fun extractShare(intent: Intent?): IncomingShare? {
        if (intent == null) return null
        val type = intent.type ?: return null
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = intent.getParcelableUriExtra(Intent.EXTRA_STREAM) ?: return null
                when {
                    type.startsWith("image/") -> IncomingShare(imageUris = listOf(uri))
                    type == "application/pdf" -> IncomingShare(pdfUri = uri)
                    type.contains("wordprocessingml") -> IncomingShare(docxUri = uri)
                    type.contains("csv") -> IncomingShare(textUri = uri, textKind = "csv")
                    type.startsWith("text/") -> IncomingShare(textUri = uri, textKind = "txt")
                    else -> null
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                if (!type.startsWith("image/")) return null
                val uris = intent.getParcelableUriArrayListExtra(Intent.EXTRA_STREAM)
                if (uris.isEmpty()) null else IncomingShare(imageUris = uris)
            }
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    private fun Intent.getParcelableUriExtra(key: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(key, Uri::class.java)
        } else {
            getParcelableExtra(key)
        }
    }

    @Suppress("DEPRECATION")
    private fun Intent.getParcelableUriArrayListExtra(key: String): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableArrayListExtra(key, Uri::class.java).orEmpty()
        } else {
            getParcelableArrayListExtra<Uri>(key).orEmpty()
        }
    }
}

@Composable
private fun AuraDocsRoot(vm: AuraDocsViewModel, hostActivity: FragmentActivity) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var appendMode by remember { mutableStateOf(false) }

    // Shared PDF action dialog states
    var sharedPdfAction by remember { mutableStateOf<String?>(null) }
    var sharedPdfPassword by remember { mutableStateOf("") }
    var sharedPdfPrintOnly by remember { mutableStateOf(true) }
    var sharedPdfRange by remember { mutableStateOf("1-2") }
    var sharedPdfTargetKb by remember { mutableStateOf("500") }
    var showExitDialog by remember { mutableStateOf(false) }
    var showWhatsAppChatDialog by remember { mutableStateOf(false) }
    var pendingWhatsAppExport by remember { mutableStateOf<ExportResult?>(null) }
    var pendingWhatsAppActiveDoc by remember { mutableStateOf(false) }
    var pendingWhatsAppWordDoc by remember { mutableStateOf<WordDocument?>(null) }
    var showWordTemplateDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(state.statusMessage, state.busy) {
        if (state.busy) return@LaunchedEffect
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearStatus()
    }

    // Biometric Vault Lock gate on open
    if (state.vaultLockEnabled && !state.isVaultUnlocked) {
        LaunchedEffect(Unit) {
            vm.lockManager.authenticate(
                activity = hostActivity,
                onSuccess = { vm.setVaultUnlocked(true) },
                onError = {},
            )
        }
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(32.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Text(appText(R.string.vault_locked_title), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Authenticate to view your private documents.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    shape = RoundedCornerShape(50),
                    onClick = {
                        vm.lockManager.authenticate(
                            activity = hostActivity,
                            onSuccess = { vm.setVaultUnlocked(true) },
                            onError = { err -> scope.launch { snackbarHostState.showSnackbar(err) } },
                        )
                    },
                ) {
                    Text("Unlock", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    // Gallery fallback picker (always works offline even without Google Play Services!)
    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
    ) { uris ->
        if (uris.isNotEmpty()) {
            if (appendMode) vm.appendPagesToActiveDoc(uris, preCroppedByMlKit = false)
            else vm.ingestNewDocument(uris, state.scanMode, preCroppedByMlKit = false)
        }
    }

    // Primary Hybrid Engine: ML Kit Document Scanner
    val mlKitLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val uris = scanResult?.pages?.mapNotNull { it.imageUri }.orEmpty()
            if (uris.isNotEmpty()) {
                if (appendMode) vm.appendPagesToActiveDoc(uris, preCroppedByMlKit = true)
                else vm.ingestNewDocument(uris, state.scanMode, preCroppedByMlKit = true)
            }
        }
    }

    fun launchHybridScan(mode: DocMode, appending: Boolean) {
        appendMode = appending
        vm.setScanMode(mode)
        MlKitScannerEngine.buildStartIntent(
            activity = hostActivity,
            mode = mode,
            onReady = { sender -> mlKitLauncher.launch(IntentSenderRequest.Builder(sender).build()) },
            onUnavailable = {
                vm.openCameraStudio(true, mode)
            },
        )
    }

    val activeDoc = state.activeDocument
    val activeWordDoc = state.activeWordDocument
    val croppingPage = activeDoc?.pages?.firstOrNull { it.id == state.croppingPageId }
    val signingPage = activeDoc?.pages?.firstOrNull { it.id == state.signingPageId }
    val redactingPage = activeDoc?.pages?.firstOrNull { it.id == state.redactingPageId }
    val watermarkingPage = activeDoc?.pages?.firstOrNull { it.id == state.watermarkingPageId }
    val textStampingPage = activeDoc?.pages?.firstOrNull { it.id == state.textStampingPageId }
    val annotatingPage = activeDoc?.pages?.firstOrNull { it.id == state.annotatingPageId }
    val hasFullscreenOverlay =
        activeDoc != null || activeWordDoc != null || state.compressionLabOpen || state.convertHubOpen ||
            state.cameraStudioOpen ||
        state.passportStudioOpen ||
        state.pdfPickerUri != null ||
        state.directSignPdfUri != null ||
            croppingPage != null || signingPage != null ||
            redactingPage != null || watermarkingPage != null || textStampingPage != null || annotatingPage != null || state.reorderSheetOpen

    // Never drop straight to mobile Home — navigate back cleanly and ask Yes/No at root.
    BackHandler {
        when {
            showExitDialog -> showExitDialog = false
            showWordTemplateDialog -> showWordTemplateDialog = false
            showWhatsAppChatDialog -> showWhatsAppChatDialog = false
            pendingWhatsAppExport != null -> pendingWhatsAppExport = null
            pendingWhatsAppActiveDoc -> pendingWhatsAppActiveDoc = false
            pendingWhatsAppWordDoc != null -> pendingWhatsAppWordDoc = null
            state.sharedPdfUri != null -> {
                if (sharedPdfAction != null) sharedPdfAction = null
                else vm.setSharedPdfUri(null)
            }
            state.ocrSheetText != null -> vm.clearOcrSheet()
            state.lastExport != null -> vm.clearExport()
            croppingPage != null -> vm.openCropForPage(null)
            signingPage != null -> vm.openSignForPage(null)
            redactingPage != null -> vm.openRedactForPage(null)
            watermarkingPage != null -> vm.openWatermarkForPage(null)
            textStampingPage != null -> vm.openTextStampForPage(null)
            annotatingPage != null -> vm.openAnnotateForPage(null)
            state.reorderSheetOpen -> vm.setReorderSheetOpen(false)
            activeWordDoc != null -> vm.openWordDocument(null)
            state.compressionLabOpen -> vm.openCompressionLab(false)
            state.convertHubOpen -> vm.openConvertHub(false)
            state.cameraStudioOpen -> vm.openCameraStudio(false)
        state.passportStudioOpen -> vm.closePassportStudio()
        state.pdfPickerUri != null -> vm.closePdfPicker()
        state.directSignPdfUri != null -> vm.closeDirectSign()
            activeDoc != null -> vm.closeDocument()
            state.selectedTab != 0 -> vm.selectTab(0)
            else -> showExitDialog = true
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(appText(R.string.exit_title), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (state.busy) {
                        "A task is still finishing. Are you sure you want to exit OwnDocs now?"
                    } else {
                        appText(R.string.exit_message)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(50),
                    onClick = {
                        showExitDialog = false
                        hostActivity.finish()
                    },
                ) {
                    Text(appText(R.string.exit_yes), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    onClick = { showExitDialog = false },
                ) {
                    Text(appText(R.string.exit_no))
                }
            },
        )
    }

    // Direct "Share -> AuraDocs" handler for PDFs from WhatsApp / Files / Gmail
    state.sharedPdfUri?.let { pdfUri ->
        when (sharedPdfAction) {
            "LOCK" -> AlertDialog(
                onDismissRequest = { sharedPdfAction = null },
                title = { Text("Lock Shared PDF (AES-256)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sharedPdfPassword,
                            onValueChange = { sharedPdfPassword = it },
                            label = { Text("Password (min 4 chars)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Print-only (block copy/edit)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = sharedPdfPrintOnly, onCheckedChange = { sharedPdfPrintOnly = it })
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.lockExternalPdf(pdfUri, sharedPdfPassword, sharedPdfPrintOnly)
                        sharedPdfAction = null; sharedPdfPassword = ""; vm.setSharedPdfUri(null)
                    }) { Text("Lock PDF") }
                },
                dismissButton = { TextButton(onClick = { sharedPdfAction = null }) { Text("Back") } },
            )
            "UNLOCK" -> AlertDialog(
                onDismissRequest = { sharedPdfAction = null },
                title = { Text("Unlock Shared PDF") },
                text = {
                    OutlinedTextField(
                        value = sharedPdfPassword,
                        onValueChange = { sharedPdfPassword = it },
                        label = { Text("Current PDF password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.unlockExternalPdf(pdfUri, sharedPdfPassword)
                        sharedPdfAction = null; sharedPdfPassword = ""; vm.setSharedPdfUri(null)
                    }) { Text("Unlock") }
                },
                dismissButton = { TextButton(onClick = { sharedPdfAction = null }) { Text("Back") } },
            )
            "SPLIT" -> AlertDialog(
                onDismissRequest = { sharedPdfAction = null },
                title = { Text("Extract Pages") },
                text = {
                    OutlinedTextField(
                        value = sharedPdfRange,
                        onValueChange = { sharedPdfRange = it },
                        label = { Text("Pages (e.g. 1-3, 5)") },
                        singleLine = true,
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.extractPagesFromPdf(pdfUri, sharedPdfRange)
                        sharedPdfAction = null; vm.setSharedPdfUri(null)
                    }) { Text("Extract") }
                },
                dismissButton = { TextButton(onClick = { sharedPdfAction = null }) { Text("Back") } },
            )
            "COMPRESS" -> AlertDialog(
                onDismissRequest = { sharedPdfAction = null },
                title = { Text("Compress Shared PDF") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pick a target size limit (100% offline):", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(300, 500, 1000, 2000).forEach { kb ->
                                com.likhith.auradocs.ui.components.AuraModePill(
                                    label = if (kb >= 1000) "${kb / 1000}MB" else "${kb}KB",
                                    selected = sharedPdfTargetKb == kb.toString(),
                                    onClick = { sharedPdfTargetKb = kb.toString() },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = sharedPdfTargetKb,
                            onValueChange = { sharedPdfTargetKb = it.filter(Char::isDigit).take(5) },
                            label = { Text("Target max KB") },
                            singleLine = true,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val kb = sharedPdfTargetKb.toIntOrNull()?.coerceIn(50, 20000) ?: 500
                        vm.compressExternalPdf(pdfUri, kb)
                        sharedPdfAction = null; vm.setSharedPdfUri(null)
                    }) { Text("Compress") }
                },
                dismissButton = { TextButton(onClick = { sharedPdfAction = null }) { Text("Back") } },
            )
            else -> AlertDialog(
                onDismissRequest = { vm.setSharedPdfUri(null) },
                title = { Text("Shared PDF Received", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("What would you like to do offline?", style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = { sharedPdfTargetKb = "500"; sharedPdfAction = "COMPRESS" },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Compress PDF (Target KB)") }
                        OutlinedButton(
                            onClick = { vm.convertPdfToWordAndOpen(pdfUri, true); vm.setSharedPdfUri(null) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Convert PDF → Word Studio") }
                        OutlinedButton(
                            onClick = { sharedPdfPassword = ""; sharedPdfAction = "LOCK" },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Lock PDF (AES-256)") }
                        OutlinedButton(
                            onClick = { sharedPdfPassword = ""; sharedPdfAction = "UNLOCK" },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Unlock PDF") }
                        OutlinedButton(
                            onClick = { sharedPdfAction = "SPLIT" },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Split / Extract Pages") }
                        OutlinedButton(
                            onClick = { vm.convertPdfToImages(pdfUri); vm.setSharedPdfUri(null) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("PDF to Images") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { vm.setSharedPdfUri(null) }) { Text("Close") }
                },
            )
        }
    }

    // Extracted OCR text dialog with Smart Field chips (1-tap Copy Phone / Email / PAN / IFSC / UPI / WhatsApp!)
    state.ocrSheetText?.let { text ->
        val smartFields = remember(text) { SmartFieldExtractor.extractAll(text) }
        AlertDialog(
            onDismissRequest = vm::clearOcrSheet,
            title = { Text("Extracted Text (${state.ocrScript.label})", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (smartFields.isNotEmpty()) {
                        Text("DETECTED FIELDS (TAP TO COPY)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        smartFields.forEach { field ->
                            AuraHairlineCard(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText(field.type.label, field.value))
                                    scope.launch { snackbarHostState.showSnackbar("Copied ${field.type.label}: ${field.value}") }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(field.type.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(field.value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (field.type == ExtractedFieldType.PHONE) {
                                        androidx.compose.material3.IconButton(
                                            onClick = {
                                                vm.clearOcrSheet()
                                                vm.openWhatsAppDirectChat(field.value, "")
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            WhatsAppIcon(size = 18.dp, tint = WHATSAPP_GREEN)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SelectionContainer {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("OwnDocs OCR", text))
                    vm.clearOcrSheet()
                    scope.launch { snackbarHostState.showSnackbar("Copied extracted text.") }
                }) { Text("Copy") }
            },
            dismissButton = {
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(send, "Share Extracted Text"))
                    vm.clearOcrSheet()
                }) { Text("Share") }
            },
        )
    }

    // Direct WhatsApp chat dialog (enter unsaved number -> open WhatsApp chat!)
    if (showWhatsAppChatDialog) {
        WhatsAppDirectDialog(
            title = "WhatsApp Direct Chat",
            subtitle = "Enter any number (e.g. print shop / office) to chat without saving it to Contacts.",
            showMessageField = true,
            sendButtonLabel = "Open Chat",
            onDismiss = { showWhatsAppChatDialog = false },
            onSendToNumber = { phone, msg ->
                showWhatsAppChatDialog = false
                vm.openWhatsAppDirectChat(phone, msg)
            },
        )
    }

    // Send exported file directly to unsaved WhatsApp number OR pick a chat
    pendingWhatsAppExport?.let { exp ->
        WhatsAppDirectDialog(
            title = "Send via WhatsApp",
            subtitle = "Send ${exp.fileName} (${VaultRepository.formatBytes(exp.sizeBytes)}) directly without saving the number.",
            showMessageField = false,
            allowSendWithoutNumber = true,
            sendButtonLabel = "Send File",
            onDismiss = { pendingWhatsAppExport = null },
            onSendToNumber = { phone, _ ->
                pendingWhatsAppExport = null
                vm.sendExportToWhatsApp(exp, rawPhone = phone)
            },
            onSendToAnyChat = {
                pendingWhatsAppExport = null
                vm.sendExportToWhatsApp(exp, rawPhone = null)
            },
        )
    }

    // New Word Document Template Picker
    if (showWordTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showWordTemplateDialog = false },
            title = { Text("New Word Document", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WordTemplates.ALL.forEach { tpl ->
                        AuraHairlineCard(onClick = {
                            showWordTemplateDialog = false
                            vm.createWordFromTemplate(tpl)
                        }) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                                Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showWordTemplateDialog = false }) { Text("Close") } },
        )
    }

    pendingWhatsAppWordDoc?.let { wd ->
        WhatsAppDirectDialog(
            title = "Send Word PDF on WhatsApp",
            subtitle = "Send \"${wd.title}\" as PDF straight to any unsaved WhatsApp number.",
            showMessageField = false,
            allowSendWithoutNumber = true,
            sendButtonLabel = "Send PDF",
            onDismiss = { pendingWhatsAppWordDoc = null },
            onSendToNumber = { phone, _ ->
                pendingWhatsAppWordDoc = null
                vm.quickShareWordDoc(wd, viaWhatsApp = true, rawPhone = phone)
            },
            onSendToAnyChat = {
                pendingWhatsAppWordDoc = null
                vm.quickShareWordDoc(wd, viaWhatsApp = true, rawPhone = null)
            },
        )
    }

    // Send active doc PDF straight to unsaved WhatsApp number OR pick a chat
    if (pendingWhatsAppActiveDoc) {
        WhatsAppDirectDialog(
            title = "Send PDF on WhatsApp",
            subtitle = "Send \"${activeDoc?.title ?: "Document"}\" straight to any unsaved WhatsApp number.",
            showMessageField = false,
            allowSendWithoutNumber = true,
            sendButtonLabel = "Send PDF",
            onDismiss = { pendingWhatsAppActiveDoc = false },
            onSendToNumber = { phone, _ ->
                pendingWhatsAppActiveDoc = false
                vm.quickShareActiveDoc(viaWhatsApp = true, rawPhone = phone)
            },
            onSendToAnyChat = {
                pendingWhatsAppActiveDoc = false
                vm.quickShareActiveDoc(viaWhatsApp = true, rawPhone = null)
            },
        )
    }

    // Upgraded Export Ready dialog: 1-tap WhatsApp icon, 1-tap Share icon, and Save
    state.lastExport?.let { exp ->
        AlertDialog(
            onDismissRequest = vm::clearExport,
            title = { Text("Export Ready", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val extra = buildString {
                        append("${exp.fileName}\nSize: ${VaultRepository.formatBytes(exp.sizeBytes)}")
                        exp.dimensions?.let { append("\nResolution: $it") }
                        exp.qualityUsed?.let { append("\nQuality: $it%") }
                    }
                    Text(extra, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val target = exp
                                vm.clearExport()
                                pendingWhatsAppExport = target
                            },
                            shape = RoundedCornerShape(50),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = WHATSAPP_GREEN,
                                contentColor = androidx.compose.ui.graphics.Color.Black,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            WhatsAppIcon(size = 17.dp, tint = androidx.compose.ui.graphics.Color.Black)
                            Spacer(Modifier.size(5.dp))
                            Text("WhatsApp", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { vm.shareExport(exp); vm.clearExport() },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("Share", maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.saveExportToDownloads(exp); vm.clearExport() }) { Text("Save to Phone") }
            },
            dismissButton = {
                TextButton(onClick = vm::clearExport) { Text("Done") }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            val routeKey = when {
                activeWordDoc != null -> "word-${activeWordDoc.id}"
                state.compressionLabOpen -> "compress-lab"
                state.convertHubOpen -> "convert-hub"
                state.cameraStudioOpen -> "camera-studio"
            state.passportStudioOpen -> "passport-studio"
            state.pdfPickerUri != null -> "pdf-picker"
            state.directSignPdfUri != null -> "direct-sign"
                croppingPage != null -> "crop-${croppingPage.id}"
                signingPage != null -> "sign-${signingPage.id}"
                redactingPage != null -> "redact-${redactingPage.id}"
                watermarkingPage != null -> "wm-${watermarkingPage.id}"
                textStampingPage != null -> "txt-${textStampingPage.id}"
                annotatingPage != null -> "annot-${annotatingPage.id}"
                state.reorderSheetOpen && activeDoc != null -> "reorder-${activeDoc.id}"
                activeDoc != null -> "doc-${activeDoc.id}"
                else -> "tab-${state.selectedTab}"
            }
            AnimatedContent(
                targetState = routeKey,
                transitionSpec = {
                    fadeIn(tween(110)).togetherWith(fadeOut(tween(90)))
                },
                label = "auraRoute",
            ) { _ ->
                when {
                    activeWordDoc != null -> {
                        WordEditorScreen(
                            doc = activeWordDoc,
                            savedSignatures = state.savedSignatures,
                            onBack = { vm.openWordDocument(null) },
                            onSaveDoc = vm::saveWordDocument,
                            onTogglePin = { vm.togglePinWordDocument(activeWordDoc.id) },
                            onDeleteDoc = { vm.deleteWordDocument(activeWordDoc) },
                            onExport = vm::exportWordDocument,
                            onQuickWhatsApp = { pendingWhatsAppWordDoc = it },
                            onQuickShare = { vm.quickShareWordDoc(it, viaWhatsApp = false) },
                            onPrint = { vm.printWordDoc(hostActivity, it) },
                            onImportImageToDoc = vm::importMediaToWord,
                            onInsertSignatureToDoc = vm::copySignatureToWord,
                        )
                    }
                    state.compressionLabOpen -> {
                        CompressionLabScreen(
                            lastSummary = state.lastCompressionSummary,
                            onBack = { vm.openCompressionLab(false) },
                            onCompressPdf = vm::runCompressionPdf,
                            onCompressImages = vm::runCompressionImages,
                            onShareSummary = { sum ->
                                vm.sendExportToWhatsApp(
                                    ExportResult(sum.outFile.name, sum.outFile.absolutePath, sum.mimeType, sum.compressedBytes),
                                )
                            },
                        )
                    }
                    state.convertHubOpen -> {
                        ConvertHubScreen(
                            onBack = { vm.openConvertHub(false) },
                            onPdfToWord = vm::convertPdfToWordAndOpen,
                            onPdfToImages = vm::convertPdfToImagesPro,
                            onPdfToTextFormat = vm::convertPdfToTextFile,
                            onDocxImportToStudio = { uri -> vm.importDocxToStudio(uri, alsoExportPdf = false) },
                            onDocxToPdf = { uri -> vm.importDocxToStudio(uri, alsoExportPdf = true) },
                            onImagesToWord = vm::convertImagesToWord,
                            onTextFileToWord = vm::importTextFileToWord,
                            onOpenPdfPicker = vm::openPdfPicker,
                        )
                    }
                    state.pdfPickerUri != null -> {
                        val pickerUri = state.pdfPickerUri!!
                        PdfPagePickerScreen(
                            pdfUri = pickerUri,
                            purpose = state.pdfPickerPurpose,
                            onClose = vm::closePdfPicker,
                            onConfirmToImages = vm::confirmPickerToImages,
                            onConfirmExtractPdf = vm::confirmPickerExtractPdf,
                            onConfirmToWord = vm::confirmPickerToWord,
                            onConfirmSignPage = { pageIdx0 -> vm.openDirectSign(pickerUri, pageIdx0) },
                        )
                    }
                    state.directSignPdfUri != null -> {
                        DirectPdfSignerScreen(
                            pdfUri = state.directSignPdfUri!!,
                            pageIndex0Based = state.directSignPageIndex,
                            savedSignatures = state.savedSignatures,
                            onClose = vm::closeDirectSign,
                            onCreateSignature = {
                                vm.closeDirectSign()
                                vm.selectTab(3)
                            },
                            onApplySign = vm::applyDirectPdfSign,
                        )
                    }
                    state.passportStudioOpen -> {
                        PassportStudioScreen(
                            initialSourcePath = state.passportSourcePath,
                            onClose = vm::closePassportStudio,
                            onExportSheetPdf = vm::exportPassportSheetPdf,
                            onExportSheetJpg = vm::exportPassportSheetJpg,
                            onExportSingleKb = vm::exportPassportSingleExactKb,
                            onShareWhatsApp = vm::sharePassportWhatsApp,
                        )
                    }
                    state.cameraStudioOpen -> {
                        CameraXStudioScreen(
                            initialMode = state.scanMode,
                            onCancel = { vm.openCameraStudio(false) },
                            onCaptured = { uris ->
                                vm.openCameraStudio(false)
                                if (appendMode && activeDoc != null) vm.appendPagesToActiveDoc(uris, preCroppedByMlKit = false)
                                else vm.ingestNewDocument(uris, state.scanMode, preCroppedByMlKit = false)
                            },
                        )
                    }
                    croppingPage != null -> {
                        CropLoupeScreen(
                            page = croppingPage,
                            onCancel = { vm.openCropForPage(null) },
                            onApply = { quad -> vm.applyManualCrop(croppingPage.id, quad) },
                        )
                    }
                    signingPage != null -> {
                        SignatureOverlayScreen(
                            page = signingPage,
                            savedSignatures = state.savedSignatures,
                            onCancel = { vm.openSignForPage(null) },
                            onCreateSignature = {
                                vm.openSignForPage(null)
                                vm.selectTab(3)
                            },
                            onApplyStamps = { stamps -> vm.applyStampsToPage(signingPage.id, stamps) },
                        )
                    }
                    redactingPage != null -> {
                        RedactScreen(
                            page = redactingPage,
                            onCancel = { vm.openRedactForPage(null) },
                            onApply = { boxes -> vm.applyRedactionsToPage(redactingPage.id, boxes) },
                        )
                    }
                    watermarkingPage != null -> {
                        WatermarkScreen(
                            page = watermarkingPage,
                            onCancel = { vm.openWatermarkForPage(null) },
                            onApply = { config -> vm.applyWatermarkToPage(watermarkingPage.id, config) },
                        )
                    }
                    textStampingPage != null -> {
                        TextStampScreen(
                            page = textStampingPage,
                            onCancel = { vm.openTextStampForPage(null) },
                            onApply = { stamps -> vm.applyTextStampsToPage(textStampingPage.id, stamps) },
                        )
                    }
                    annotatingPage != null -> {
                        AnnotateScreen(
                            page = annotatingPage,
                            onCancel = { vm.openAnnotateForPage(null) },
                            onClearOverlay = { vm.clearMarkupOverlayOnPage(annotatingPage.id) },
                            onApply = { bmp -> vm.applyMarkupOverlayToPage(annotatingPage.id, bmp) },
                        )
                    }
                    state.reorderSheetOpen && activeDoc != null -> {
                        PageReorderScreen(
                            doc = activeDoc,
                            otherDocs = state.documents.filter { it.id != activeDoc.id },
                            onClose = { vm.setReorderSheetOpen(false) },
                            onMovePage = vm::reorderPage,
                            onDuplicatePage = vm::duplicatePageAt,
                            onCopyPageToDoc = vm::copyPageToDocument,
                            onDeletePage = vm::removePageAt,
                        )
                    }
                    activeDoc != null -> {
                        DocumentEditorScreen(
                            doc = activeDoc,
                            selectedPageIndex = state.activePageIndex,
                            onBack = vm::closeDocument,
                            onSelectPage = vm::selectPage,
                            onRename = vm::renameActiveDocument,
                            onModeChange = vm::setActiveDocumentMode,
                            onFolderChange = vm::setActiveDocumentFolder,
                            onExpiryChange = { ms ->
                                if (ms != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                }
                                vm.setActiveDocumentExpiry(ms)
                            },
                            onTogglePin = vm::togglePinActiveDocument,
                            onQuickShare = { vm.quickShareActiveDoc(viaWhatsApp = false) },
                            onQuickWhatsApp = { pendingWhatsAppActiveDoc = true },
                            onPrintDoc = { vm.printActiveDocument(hostActivity) },
                            onToggleLock = vm::toggleActiveDocumentLock,
                            onFilterSelect = vm::applyFilterToActivePage,
                            onAdjustmentsApply = vm::applyAdjustmentsToActivePage,
                            onRotate = vm::rotateActivePage,
                            onOpenCrop = { vm.openCropForPage(it.id) },
                            onOpenSign = { vm.openSignForPage(it.id) },
                            onOpenTextStamp = { vm.openTextStampForPage(it.id) },
                            onOpenAnnotate = { vm.openAnnotateForPage(it.id) },
                            onSplitBookSpread = vm::splitActiveBookPage,
                            onOpenRedact = { vm.openRedactForPage(it.id) },
                            onOpenWatermark = { vm.openWatermarkForPage(it.id) },
                            onOpenReorder = { vm.setReorderSheetOpen(true) },
                            onRunOcr = vm::runOcrOnActivePage,
                            onExportSearchablePdf = vm::exportActiveAsSearchablePdf,
                            onExportPassportSheet = {
                                val src = activeDoc.pages.getOrNull(state.activePageIndex)?.processedPath
                                vm.openPassportStudio(src)
                            },
                            onExportComboPack = vm::exportExamComboPack,
                            onMovePage = vm::moveActivePage,
                            onReorderPage = vm::reorderPage,
                            onRemovePage = vm::removeActivePage,
                            onAddPagesScan = { launchHybridScan(activeDoc.mode, appending = true) },
                            onAddPagesGallery = {
                                appendMode = true
                                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onExportPdf = { maxKb, idSheet, save -> vm.exportActiveAsPdf(maxKb, idSheet, save) },
                            onExportImage = { preset, customKb, save -> vm.exportActivePageAsImage(preset, customKb, save) },
                            onDeleteDoc = { vm.deleteDocument(activeDoc) },
                        )
                    }
                    state.selectedTab == 3 -> {
                        ToolsScreen(
                            savedSignatures = state.savedSignatures,
                            onStartScan = { mode -> launchHybridScan(mode, appending = false) },
                            onImportGallery = { mode ->
                                appendMode = false
                                vm.setScanMode(mode)
                                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onMergePdfs = vm::mergeExternalPdfs,
                            onExtractPdf = vm::extractPagesFromPdf,
                            onCompressPdf = vm::compressExternalPdf,
                            onLockPdf = vm::lockExternalPdf,
                            onUnlockPdf = vm::unlockExternalPdf,
                            onPdfToImages = vm::convertPdfToImages,
                            onSaveSignature = vm::saveSignatureFromBitmap,
                            onExtractSignaturePhoto = vm::extractSignatureFromPhoto,
                            onOpenWhatsAppDirect = { showWhatsAppChatDialog = true },
                            onOpenNewWordDoc = { showWordTemplateDialog = true },
                            onOpenCompressionLab = { vm.openCompressionLab(true) },
                            onOpenConvertHub = { vm.openConvertHub(true) },
                            onOpenCameraStudio = { vm.openCameraStudio(true, DocMode.ID_CARD) },
                            onOpenPassportStudio = { vm.openPassportStudio(null) },
                            onOpenPdfPicker = vm::openPdfPicker,
                            onExportNUpPdf = vm::exportNUpPdf,
                            onConvertDarkSlidesToWhite = vm::convertDarkSlidesToWhite,
                            onStampPdfFooter = vm::stampPdfFooter,
                            appLanguage = state.appLanguage,
                        )
                    }
                    state.selectedTab == 4 -> {
                        SettingsScreen(
                            themeMode = state.themeMode,
                            appLanguage = state.appLanguage,
                            onLanguageChange = vm::setAppLanguage,
                            documentCount = state.documents.size,
                            vaultSizeBytes = state.vaultSizeBytes,
                            cacheSizeBytes = state.cacheSizeBytes,
                            defaultCountryCode = state.defaultCountryCode,
                            vaultLockEnabled = state.vaultLockEnabled,
                            canUseBiometrics = vm.lockManager.canAuthenticate(hostActivity),
                            onThemeChange = vm::setThemeMode,
                            onClearCache = vm::clearExportCache,
                            onCountryCodeChange = vm::setDefaultCountryCode,
                            onExportBackup = vm::exportEncryptedVaultBackup,
                            onRestoreBackup = vm::restoreEncryptedVaultBackup,
                            onToggleVaultLock = { desired ->
                                if (desired) {
                                    vm.lockManager.authenticate(
                                        activity = hostActivity,
                                        title = "Enable Vault Lock",
                                        subtitle = "Confirm fingerprint, face, or device lock",
                                        onSuccess = { vm.setVaultLockEnabled(true) },
                                        onError = { err -> scope.launch { snackbarHostState.showSnackbar(err) } },
                                    )
                                } else {
                                    vm.setVaultLockEnabled(false)
                                }
                            },
                        )
                    }
                    state.selectedTab == 1 -> {
                        VaultScreen(
                            state = state,
                            onScanModeChange = vm::setScanMode,
                            onVaultFilterChange = vm::setVaultFilter,
                            onFolderChange = vm::setActiveFolder,
                            onSearchChange = vm::setSearchQuery,
                            onToggleGridMode = vm::toggleVaultGridMode,
                            onStartSmartScan = { mode -> launchHybridScan(mode, appending = false) },
                            onImportGallery = { mode ->
                                appendMode = false
                                vm.setScanMode(mode)
                                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onOpenTools = { vm.selectTab(3) },
                            onOpenWhatsAppDirect = { showWhatsAppChatDialog = true },
                            onOpenNewWordDoc = { showWordTemplateDialog = true },
                            onOpenCompressionLab = { vm.openCompressionLab(true) },
                            onOpenConvertHub = { vm.openConvertHub(true) },
                            onOpenWordDocument = { w -> vm.openWordDocument(w.id) },
                            onDeleteWordDocument = vm::deleteWordDocument,
                            onOpenDocument = { doc ->
                                if (doc.locked) {
                                    vm.lockManager.authenticate(
                                        activity = hostActivity,
                                        title = "Unlock ${doc.title}",
                                        subtitle = "Verify to open this protected document",
                                        onSuccess = { vm.openDocument(doc.id) },
                                        onError = { err -> scope.launch { snackbarHostState.showSnackbar(err) } },
                                    )
                                } else {
                                    vm.openDocument(doc.id)
                                }
                            },
                            onDeleteDocument = vm::deleteDocument,
                            onBatchMerge = vm::mergeVaultDocuments,
                            onBatchZip = vm::exportVaultDocumentsZip,
                            onBatchDelete = vm::deleteVaultDocuments,
                        )
                    }
                    else -> {
                        HomeDashboardScreen(
                            state = state,
                            onStartSmartScan = { mode -> launchHybridScan(mode, appending = false) },
                            onOpenWhatsAppDirect = { showWhatsAppChatDialog = true },
                            onOpenNewWordDoc = { showWordTemplateDialog = true },
                            onOpenConvertHub = { vm.openConvertHub(true) },
                            onOpenCompressionLab = { vm.openCompressionLab(true) },
                            onOpenIdCardStudio = { launchHybridScan(DocMode.ID_CARD, appending = false) },
                            onOpenTools = { vm.selectTab(3) },
                            onOpenVault = { vm.selectTab(1) },
                            onOpenScanDoc = { doc ->
                                if (doc.locked) {
                                    vm.lockManager.authenticate(
                                        activity = hostActivity,
                                        title = "Unlock ${doc.title}",
                                        subtitle = "Verify to open this protected document",
                                        onSuccess = { vm.openDocument(doc.id) },
                                        onError = { err -> scope.launch { snackbarHostState.showSnackbar(err) } },
                                    )
                                } else {
                                    vm.openDocument(doc.id)
                                }
                            },
                            onOpenWordDoc = { w -> vm.openWordDocument(w.id) },
                            onTogglePinScan = { d -> vm.togglePinDocument(d.id) },
                            onTogglePinWord = { w -> vm.togglePinWordDocument(w.id) },
                            onDeleteScan = vm::deleteDocument,
                            onDeleteWord = vm::deleteWordDocument,
                            onSearchChange = vm::setSearchQuery,
                        )
                    }
                }
            }

            if (!hasFullscreenOverlay) {
                AuraFloatingDock(
                    selectedTab = state.selectedTab,
                    items = listOf(
                        Triple(0, appText(R.string.nav_home), Icons.Rounded.Home),
                        Triple(1, appText(R.string.nav_vault), Icons.Rounded.Folder),
                        Triple(2, appText(R.string.nav_scan), Icons.Rounded.DocumentScanner),
                        Triple(3, appText(R.string.nav_tools), Icons.Rounded.Build),
                        Triple(4, appText(R.string.nav_settings), Icons.Rounded.Settings),
                    ),
                    onSelect = { idx ->
                        if (idx == 2) launchHybridScan(state.scanMode, appending = false)
                        else vm.selectTab(idx)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            if (state.busy) {
                ProcessingOverlay(message = state.statusMessage)
            }
        }
    }
}
