package com.likhith.auradocs.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.likhith.auradocs.data.AuraDocument
import com.likhith.auradocs.data.CropQuad
import com.likhith.auradocs.data.DocMode
import com.likhith.auradocs.data.ExportResult
import com.likhith.auradocs.data.FilterPreset
import com.likhith.auradocs.data.ImageAdjustments
import com.likhith.auradocs.data.RedactBox
import com.likhith.auradocs.data.SignatureStamp
import com.likhith.auradocs.data.TextStamp
import com.likhith.auradocs.data.VaultRepository
import com.likhith.auradocs.data.WatermarkConfig
import com.likhith.auradocs.docx.DocxCodec
import com.likhith.auradocs.docx.DocxToPdfRenderer
import com.likhith.auradocs.docx.WordDocument
import com.likhith.auradocs.docx.WordRepository
import com.likhith.auradocs.docx.WordTemplate
import com.likhith.auradocs.pipeline.ComboPackBuilder
import com.likhith.auradocs.pipeline.CompressionEngine
import com.likhith.auradocs.pipeline.CompressionSummary
import com.likhith.auradocs.pipeline.ConversionEngine
import com.likhith.auradocs.pipeline.ExactKbCompressor
import com.likhith.auradocs.pipeline.ExamComboPack
import com.likhith.auradocs.pipeline.ImageFilters
import com.likhith.auradocs.pipeline.OcrEngine
import com.likhith.auradocs.pipeline.OcrScript
import com.likhith.auradocs.pipeline.OutputImageFormat
import com.likhith.auradocs.pipeline.PassportBackgroundEngine
import com.likhith.auradocs.pipeline.PassportPhotoSize
import com.likhith.auradocs.pipeline.PassportSheetPlan
import com.likhith.auradocs.pipeline.PdfCompressionLevel
import com.likhith.auradocs.pipeline.PdfUtilitiesEngine
import com.likhith.auradocs.pipeline.SmartSearchEngine
import com.likhith.auradocs.ui.screens.PdfPickerPurpose
import com.likhith.auradocs.pipeline.PdfEngine
import com.likhith.auradocs.pipeline.PortalPreset
import com.likhith.auradocs.pipeline.SignatureExtractor
import com.likhith.auradocs.security.ExpiryReminderScheduler
import com.likhith.auradocs.security.VaultBackupManager
import com.likhith.auradocs.security.VaultLockManager
import com.likhith.auradocs.ui.screens.WordExportFormat
import com.likhith.auradocs.util.PrintHelper
import com.likhith.auradocs.util.WhatsAppHelper
import android.app.Activity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AuraDocsUiState(
    val documents: List<AuraDocument> = emptyList(),
    val wordDocuments: List<WordDocument> = emptyList(),
    val selectedTab: Int = 0,
    val vaultFilter: DocMode? = null,
    val activeFolder: String? = null,
    val searchQuery: String = "",
    val activeDocumentId: String? = null,
    val activeWordDocId: String? = null,
    val compressionLabOpen: Boolean = false,
    val convertHubOpen: Boolean = false,
    val cameraStudioOpen: Boolean = false,
    val passportStudioOpen: Boolean = false,
    val passportSourcePath: String? = null,
    val pdfPickerUri: Uri? = null,
    val pdfPickerPurpose: PdfPickerPurpose = PdfPickerPurpose.TO_IMAGES,
    val directSignPdfUri: Uri? = null,
    val directSignPageIndex: Int = 0,
    val lastCompressionSummary: CompressionSummary? = null,
    val activePageIndex: Int = 0,
    val croppingPageId: String? = null,
    val signingPageId: String? = null,
    val redactingPageId: String? = null,
    val watermarkingPageId: String? = null,
    val textStampingPageId: String? = null,
    val annotatingPageId: String? = null,
    val reorderSheetOpen: Boolean = false,
    val vaultGridMode: Boolean = true,
    val sharedPdfUri: Uri? = null,
    val scanMode: DocMode = DocMode.CERTIFICATE,
    val busy: Boolean = false,
    val statusMessage: String? = null,
    val lastExport: ExportResult? = null,
    val savedSignatures: List<File> = emptyList(),
    val themeMode: ThemePreference = ThemePreference.SYSTEM,
    val vaultLockEnabled: Boolean = false,
    val isVaultUnlocked: Boolean = true,
    val ocrSheetText: String? = null,
    val ocrScript: OcrScript = OcrScript.ENGLISH,
    val vaultSizeBytes: Long = 0L,
    val cacheSizeBytes: Long = 0L,
    val defaultCountryCode: String = "91",
    val appLanguage: String = "system",
) {
    val activeDocument: AuraDocument?
        get() = documents.firstOrNull { it.id == activeDocumentId }

    val activeWordDocument: WordDocument?
        get() = wordDocuments.firstOrNull { it.id == activeWordDocId }

    val filteredWordDocuments: List<WordDocument>
        get() {
            val folderFiltered = wordDocuments.filter { activeFolder == null || it.folder == activeFolder }
            return if (searchQuery.isBlank()) {
                folderFiltered.sortedWith(compareByDescending<WordDocument> { it.pinned }.thenByDescending { it.updatedAtMs })
            } else {
                SmartSearchEngine.searchWordDocuments(folderFiltered, searchQuery).map { it.item }
            }
        }

    val availableFolders: List<String>
        get() = documents.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()

    val filteredDocuments: List<AuraDocument>
        get() {
            val base = documents.filter { doc ->
                (vaultFilter == null || doc.mode == vaultFilter) &&
                    (activeFolder == null || doc.folder == activeFolder)
            }
            return if (searchQuery.isBlank()) {
                base.sortedWith(compareByDescending<AuraDocument> { it.pinned }.thenByDescending { it.updatedAtMs })
            } else {
                SmartSearchEngine.searchDocuments(base, searchQuery).map { it.item }
            }
        }
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("OLED Dark"),
    LIGHT("Light"),
}

class AuraDocsViewModel(application: Application) : AndroidViewModel(application) {
    val repository = VaultRepository(application)
    val wordRepository = WordRepository(application)
    val lockManager = VaultLockManager(application)

    private val _state = MutableStateFlow(
        AuraDocsUiState(
            vaultLockEnabled = lockManager.isVaultLockEnabled(),
            isVaultUnlocked = !lockManager.isVaultLockEnabled(),
        ),
    )
    val state: StateFlow<AuraDocsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val docs = repository.loadDocuments()
            val wDocs = wordRepository.loadWordDocuments()
            val sigs = withContext(Dispatchers.IO) { repository.listSignatures() }
            val vBytes = withContext(Dispatchers.IO) { repository.getVaultSizeBytes() }
            val cBytes = withContext(Dispatchers.IO) { repository.getExportCacheSizeBytes() }
            val cc = WhatsAppHelper.getDefaultCountryCode(application)
        val lang = lockManager.getAppLanguage()
            _state.update {
                it.copy(
                    documents = docs,
                    wordDocuments = wDocs,
                    savedSignatures = sigs,
                    vaultSizeBytes = vBytes,
                    cacheSizeBytes = cBytes,
                    defaultCountryCode = cc,
                appLanguage = lang,
                )
            }
        }
    }

    fun openCompressionLab(open: Boolean) = _state.update { it.copy(compressionLabOpen = open, convertHubOpen = false, cameraStudioOpen = false) }
    fun openConvertHub(open: Boolean) = _state.update { it.copy(convertHubOpen = open, compressionLabOpen = false, cameraStudioOpen = false) }
    fun openCameraStudio(open: Boolean, mode: DocMode = _state.value.scanMode) = _state.update {
        it.copy(cameraStudioOpen = open, scanMode = mode, compressionLabOpen = false, convertHubOpen = false)
    }
    fun openWordDocument(id: String?) = _state.update { it.copy(activeWordDocId = id, activeDocumentId = null, compressionLabOpen = false, convertHubOpen = false) }

    fun createWordFromTemplate(template: WordTemplate) {
        viewModelScope.launch {
            val doc = template.createDoc()
            val next = listOf(doc) + _state.value.wordDocuments
            wordRepository.saveWordDocuments(next)
            _state.update { it.copy(wordDocuments = next, activeWordDocId = doc.id, selectedTab = 0, compressionLabOpen = false, convertHubOpen = false) }
        }
    }

    fun saveWordDocument(updated: WordDocument) {
        val next = _state.value.wordDocuments
            .map { if (it.id == updated.id) updated else it }
            .sortedWith(compareByDescending<WordDocument> { it.pinned }.thenByDescending { it.updatedAtMs })
        _state.update { it.copy(wordDocuments = next) }
        viewModelScope.launch { wordRepository.saveWordDocuments(next) }
    }

    fun togglePinWordDocument(id: String) {
        val doc = _state.value.wordDocuments.firstOrNull { it.id == id } ?: return
        saveWordDocument(doc.copy(pinned = !doc.pinned, updatedAtMs = System.currentTimeMillis()))
        _state.update { it.copy(statusMessage = if (!doc.pinned) "Pinned Word doc." else "Unpinned.") }
    }

    fun deleteWordDocument(doc: WordDocument) {
        viewModelScope.launch {
            val next = _state.value.wordDocuments.filterNot { it.id == doc.id }
            wordRepository.saveWordDocuments(next)
            _state.update {
                it.copy(
                    wordDocuments = next,
                    activeWordDocId = if (it.activeWordDocId == doc.id) null else it.activeWordDocId,
                    statusMessage = "Deleted Word document.",
                )
            }
        }
    }

    fun importMediaToWord(uri: Uri, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                wordRepository.importMediaFromUri(uri).absolutePath
            }.onSuccess(onSaved).onFailure { err ->
                _state.update { it.copy(statusMessage = "Image insert failed: ${err.message}") }
            }
        }
    }

    fun copySignatureToWord(file: File, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { wordRepository.copySignatureIntoMedia(file).absolutePath }
                .onSuccess(onSaved)
        }
    }

    fun exportWordDocument(doc: WordDocument, format: WordExportFormat) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Exporting ${format.label}...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "document" }
                val outFile = repository.createExportFile("${safeName}.${format.ext}")
                when (format) {
                    WordExportFormat.DOCX -> ConversionEngine.exportWordToDocx(doc, outFile)
                    WordExportFormat.PDF -> ConversionEngine.exportWordToPdf(doc, outFile)
                    WordExportFormat.MARKDOWN -> outFile.writeText(DocxCodec.toMarkdown(doc))
                    WordExportFormat.HTML -> outFile.writeText(DocxCodec.toHtml(doc))
                    WordExportFormat.TXT -> outFile.writeText(DocxCodec.toPlainText(doc))
                }
                repository.saveToPublicStorage(outFile, format.mime)
                refreshStorageStats()
                val res = ExportResult(outFile.name, outFile.absolutePath, format.mime, outFile.length())
                _state.update { it.copy(busy = false, lastExport = res, statusMessage = "Exported ${outFile.name} (${VaultRepository.formatBytes(res.sizeBytes)})") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Export failed: ${err.message}") }
            }
        }
    }

    fun quickShareWordDoc(doc: WordDocument, viaWhatsApp: Boolean, rawPhone: String? = null) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Preparing Word PDF...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "document" }
                val outFile = repository.createExportFile("${safeName}.pdf")
                ConversionEngine.exportWordToPdf(doc, outFile)
                _state.update { it.copy(busy = false) }
                if (viaWhatsApp) {
                    WhatsAppHelper.sendFileToWhatsApp(getApplication(), outFile, "application/pdf", rawPhone, defaultCountryCode = _state.value.defaultCountryCode)
                } else {
                    repository.shareFile(outFile, "application/pdf")
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Share failed: ${err.message}") }
            }
        }
    }

    fun printWordDoc(activity: Activity, doc: WordDocument) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Preparing print sheet...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "document" }
                val outFile = repository.createExportFile("${safeName}_print.pdf")
                ConversionEngine.exportWordToPdf(doc, outFile)
                _state.update { it.copy(busy = false) }
                PrintHelper.printPdfFile(activity, outFile, doc.title)
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Print failed: ${err.message}") }
            }
        }
    }

    fun runCompressionPdf(uri: Uri, level: PdfCompressionLevel, targetMaxKb: Int?, grayscale: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Compressing PDF (${level.label})...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_${level.name.lowercase()}_${System.currentTimeMillis()}.pdf")
                val sum = CompressionEngine.compressPdfWithOptions(getApplication(), uri, level, targetMaxKb, grayscale, outFile)
                repository.saveToPublicStorage(outFile, sum.mimeType)
                refreshStorageStats()
                _state.update {
                    it.copy(
                        busy = false,
                        lastCompressionSummary = sum,
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, sum.mimeType, outFile.length()),
                        statusMessage = "Saved ${sum.savedPercent}% → ${VaultRepository.formatBytes(sum.compressedBytes)}",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Compress failed: ${err.message}") }
            }
        }
    }

    fun runCompressionImages(
        uris: List<Uri>,
        format: OutputImageFormat,
        quality: Int,
        maxDim: Int?,
        targetMaxKb: Int?,
        grayscale: Boolean,
        bundleZip: Boolean,
        exactWidthPx: Int? = null,
        exactHeightPx: Int? = null,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Compressing ${uris.size} image(s)...") }
            runCatching {
                val sum = if (bundleZip || uris.size > 1) {
                    val outZip = repository.createExportFile("OwnDocs_Compressed_${System.currentTimeMillis()}.zip")
                    CompressionEngine.batchCompressImagesToZip(getApplication(), uris, format, quality, maxDim, targetMaxKb, grayscale, outZip, exactWidthPx, exactHeightPx)
                } else {
                    val outFile = repository.createExportFile("OwnDocs_Compressed_${System.currentTimeMillis()}.${format.extension}")
                    CompressionEngine.compressImageUri(getApplication(), uris.first(), format, quality, maxDim, targetMaxKb, grayscale, outFile, exactWidthPx, exactHeightPx)
                }
                repository.saveToPublicStorage(sum.outFile, sum.mimeType)
                refreshStorageStats()
                _state.update {
                    it.copy(
                        busy = false,
                        lastCompressionSummary = sum,
                        lastExport = ExportResult(sum.outFile.name, sum.outFile.absolutePath, sum.mimeType, sum.compressedBytes),
                        statusMessage = "Saved ${sum.savedPercent}% → ${VaultRepository.formatBytes(sum.compressedBytes)}",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Image compress failed: ${err.message}") }
            }
        }
    }

    fun convertPdfToWordAndOpen(uri: Uri, useOcrIfScanned: Boolean = true) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Converting PDF → editable Word (.docx)...") }
            runCatching {
                val doc = ConversionEngine.pdfToWordDocument(getApplication(), uri, "Converted PDF", useOcrIfScanned)
                val next = listOf(doc) + _state.value.wordDocuments
                wordRepository.saveWordDocuments(next)
                _state.update {
                    it.copy(
                        busy = false,
                        wordDocuments = next,
                        activeWordDocId = doc.id,
                        convertHubOpen = false,
                        statusMessage = "Opened in Word Studio (${doc.wordCount()} words).",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "PDF → Word failed: ${err.message}") }
            }
        }
    }

    fun convertPdfToImagesPro(uri: Uri, format: OutputImageFormat, dpiScale: Float, rangeSpec: String, stitchLong: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Rendering PDF → ${format.label}...") }
            runCatching {
                val outDir = File(getApplication<Application>().cacheDir, "exports/p2img_${System.currentTimeMillis()}")
                val files = ConversionEngine.pdfToImagesFormatted(getApplication(), uri, format, dpiScale, rangeSpec, stitchLong, outDir)
                files.forEach { repository.saveToPublicStorage(it, format.mimeType) }
                refreshStorageStats()
                val first = files.firstOrNull()
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = first?.let { f -> ExportResult(f.name, f.absolutePath, format.mimeType, f.length()) },
                        statusMessage = "Saved ${files.size} ${format.label} file(s) to Pictures/OwnDocs.",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "PDF → Image failed: ${err.message}") }
            }
        }
    }

    fun convertPdfToTextFile(uri: Uri, ext: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Extracting PDF → .$ext...") }
            runCatching {
                val doc = ConversionEngine.pdfToWordDocument(getApplication(), uri, "PDF_Export", useOcrIfScanned = true)
                val outFile = repository.createExportFile("OwnDocs_PDF_${System.currentTimeMillis()}.$ext")
                val mime = when (ext) {
                    "md" -> { outFile.writeText(DocxCodec.toMarkdown(doc)); "text/markdown" }
                    "html" -> { outFile.writeText(DocxCodec.toHtml(doc)); "text/html" }
                    else -> { outFile.writeText(DocxCodec.toPlainText(doc)); "text/plain" }
                }
                repository.saveToPublicStorage(outFile, mime)
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, mime, outFile.length()),
                        statusMessage = "Exported ${outFile.name}",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Convert failed: ${err.message}") }
            }
        }
    }

    fun importDocxToStudio(uri: Uri, alsoExportPdf: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Opening Word (.docx)...") }
            runCatching {
                val doc = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        DocxCodec.readDocx(input, "Word Document", wordRepository.mediaDir)
                    } ?: error("Could not read .docx file")
                }
                if (alsoExportPdf) {
                    val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "word_pdf" }
                    val outFile = repository.createExportFile("${safeName}.pdf")
                    ConversionEngine.exportWordToPdf(doc, outFile)
                    repository.saveToPublicStorage(outFile, "application/pdf")
                    _state.update {
                        it.copy(
                            busy = false,
                            lastExport = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length()),
                            statusMessage = "Converted Word → PDF (${VaultRepository.formatBytes(outFile.length())})",
                        )
                    }
                } else {
                    val next = listOf(doc) + _state.value.wordDocuments
                    wordRepository.saveWordDocuments(next)
                    _state.update {
                        it.copy(
                            busy = false,
                            wordDocuments = next,
                            activeWordDocId = doc.id,
                            convertHubOpen = false,
                            statusMessage = "Opened \"${doc.title}\" in Word Studio.",
                        )
                    }
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "DOCX error: ${err.message}") }
            }
        }
    }

    fun convertImagesToWord(uris: List<Uri>) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Building Word report from ${uris.size} image(s)...") }
            runCatching {
                val files = uris.map { wordRepository.importMediaFromUri(it) }
                val doc = ConversionEngine.imagesToWordDocument("Photo Report", files)
                val next = listOf(doc) + _state.value.wordDocuments
                wordRepository.saveWordDocuments(next)
                _state.update {
                    it.copy(
                        busy = false,
                        wordDocuments = next,
                        activeWordDocId = doc.id,
                        convertHubOpen = false,
                        statusMessage = "Created Word report with ${files.size} image(s).",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Images → Word failed: ${err.message}") }
            }
        }
    }

    fun importTextFileToWord(uri: Uri, kind: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Importing .$kind → Word Studio...") }
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                        ?: error("Could not read file")
                }
                val doc = when (kind) {
                    "md" -> DocxCodec.fromMarkdown("Imported Markdown", raw)
                    "csv" -> DocxCodec.fromCsv("CSV Table", raw)
                    else -> DocxCodec.fromPlainText("Imported Notes", raw)
                }
                val next = listOf(doc) + _state.value.wordDocuments
                wordRepository.saveWordDocuments(next)
                _state.update {
                    it.copy(
                        busy = false,
                        wordDocuments = next,
                        activeWordDocId = doc.id,
                        convertHubOpen = false,
                        statusMessage = "Opened in Word Studio.",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Import failed: ${err.message}") }
            }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val vBytes = withContext(Dispatchers.IO) { repository.getVaultSizeBytes() }
            val cBytes = withContext(Dispatchers.IO) { repository.getExportCacheSizeBytes() }
            _state.update { it.copy(vaultSizeBytes = vBytes, cacheSizeBytes = cBytes) }
        }
    }

    fun clearExportCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { repository.clearExportCache() }
            refreshStorageStats()
            _state.update { it.copy(statusMessage = "Cleared ${VaultRepository.formatBytes(freed)} cache.") }
        }
    }

    fun setDefaultCountryCode(code: String) {
        WhatsAppHelper.setDefaultCountryCode(getApplication(), code)
        val clean = WhatsAppHelper.getDefaultCountryCode(getApplication())
        _state.update { it.copy(defaultCountryCode = clean, statusMessage = "Default country code set to +$clean.") }
    }

    fun togglePinActiveDocument() {
        val doc = _state.value.activeDocument ?: return
        togglePinDocument(doc.id)
    }

    fun togglePinDocument(docId: String) {
        val doc = _state.value.documents.firstOrNull { it.id == docId } ?: return
        val nextPin = !doc.pinned
        viewModelScope.launch {
            updateDocument(doc.copy(pinned = nextPin, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(statusMessage = if (nextPin) "Pinned to top." else "Unpinned.") }
        }
    }

    fun openWhatsAppDirectChat(rawPhone: String, message: String) {
        val res = WhatsAppHelper.openDirectChat(getApplication(), rawPhone, message, _state.value.defaultCountryCode)
        res.onSuccess { num ->
            _state.update { it.copy(statusMessage = "Opening WhatsApp chat for ${WhatsAppHelper.formatPhoneDisplay(num)}") }
        }.onFailure { err ->
            _state.update { it.copy(statusMessage = err.message ?: "Could not open WhatsApp.") }
        }
    }

    fun sendExportToWhatsApp(result: ExportResult, rawPhone: String? = null) {
        val res = WhatsAppHelper.sendFileToWhatsApp(
            context = getApplication(),
            file = File(result.path),
            mimeType = result.mimeType,
            rawPhone = rawPhone,
            defaultCountryCode = _state.value.defaultCountryCode,
        )
        res.onFailure { err ->
            _state.update { it.copy(statusMessage = err.message ?: "Could not send to WhatsApp.") }
        }
    }

    /** One-tap quick export + Share (or WhatsApp direct to unsaved number) for the active document. */
    fun quickShareActiveDoc(viaWhatsApp: Boolean, rawPhone: String? = null) {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Preparing PDF...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
                val outFile = repository.createExportFile("${safeName}.pdf")
                PdfEngine.exportPagesToPdf(doc.pages, outFile)
                updateDocument(doc.copy(lastExportedSizeBytes = outFile.length(), updatedAtMs = System.currentTimeMillis()))
                refreshStorageStats()
                _state.update { it.copy(busy = false) }
                if (viaWhatsApp) {
                    WhatsAppHelper.sendFileToWhatsApp(
                        context = getApplication(),
                        file = outFile,
                        mimeType = "application/pdf",
                        rawPhone = rawPhone,
                        defaultCountryCode = _state.value.defaultCountryCode,
                    ).onFailure { err ->
                        _state.update { it.copy(statusMessage = err.message ?: "WhatsApp failed.") }
                    }
                } else {
                    repository.shareFile(outFile, "application/pdf")
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Share failed: ${err.message}") }
            }
        }
    }

    fun printActiveDocument(activity: Activity) {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Preparing print sheet...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
                val outFile = repository.createExportFile("${safeName}_print.pdf")
                if (doc.mode == DocMode.ID_CARD && doc.pages.isNotEmpty()) {
                    PdfEngine.exportIdCardA4Pdf(doc.pages.first(), doc.pages.getOrNull(1), outFile)
                } else {
                    PdfEngine.exportPagesToPdf(doc.pages, outFile)
                }
                _state.update { it.copy(busy = false) }
                PrintHelper.printPdfFile(activity, outFile, doc.title)
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Print failed: ${err.message}") }
            }
        }
    }

    fun selectTab(index: Int) = _state.update {
        it.copy(
            selectedTab = index,
            activeDocumentId = null,
            activeWordDocId = null,
            compressionLabOpen = false,
            convertHubOpen = false,
            croppingPageId = null,
            signingPageId = null,
            redactingPageId = null,
            watermarkingPageId = null,
            textStampingPageId = null,
            reorderSheetOpen = false,
        )
    }
    fun setScanMode(mode: DocMode) = _state.update { it.copy(scanMode = mode) }
    fun setVaultFilter(mode: DocMode?) = _state.update { it.copy(vaultFilter = mode) }
    fun setActiveFolder(folder: String?) = _state.update { it.copy(activeFolder = folder) }
    fun setSearchQuery(q: String) = _state.update { it.copy(searchQuery = q) }
    fun setThemeMode(mode: ThemePreference) = _state.update { it.copy(themeMode = mode) }

    fun setAppLanguage(tag: String) {
        val clean = when (tag) {
            "te", "en" -> tag
            else -> "system"
        }
        lockManager.setAppLanguage(clean)
        _state.update { it.copy(appLanguage = clean) }
    }
    fun toggleVaultGridMode() = _state.update { it.copy(vaultGridMode = !it.vaultGridMode) }
    fun setSharedPdfUri(uri: Uri?) = _state.update { it.copy(sharedPdfUri = uri) }
    fun clearStatus() = _state.update { it.copy(statusMessage = null) }
    fun clearExport() = _state.update { it.copy(lastExport = null) }
    fun clearOcrSheet() = _state.update { it.copy(ocrSheetText = null) }
    fun setVaultUnlocked(unlocked: Boolean) = _state.update { it.copy(isVaultUnlocked = unlocked) }

    fun setVaultLockEnabled(enabled: Boolean) {
        lockManager.setVaultLockEnabled(enabled)
        _state.update { it.copy(vaultLockEnabled = enabled, isVaultUnlocked = true, statusMessage = if (enabled) "Biometric Vault Lock enabled." else "Vault Lock turned off.") }
    }

    fun openDocument(docId: String, initialPage: Int = 0) {
        _state.update {
            it.copy(
                activeDocumentId = docId,
                activePageIndex = initialPage,
                croppingPageId = null,
                signingPageId = null,
                redactingPageId = null,
                watermarkingPageId = null,
                textStampingPageId = null,
                reorderSheetOpen = false,
            )
        }
    }

    fun closeDocument() = _state.update {
        it.copy(
            activeDocumentId = null,
            activePageIndex = 0,
            croppingPageId = null,
            signingPageId = null,
            redactingPageId = null,
            watermarkingPageId = null,
            textStampingPageId = null,
            reorderSheetOpen = false,
        )
    }
    fun selectPage(index: Int) = _state.update { it.copy(activePageIndex = index) }
    fun openCropForPage(pageId: String?) = _state.update {
        it.copy(croppingPageId = pageId, signingPageId = null, redactingPageId = null, watermarkingPageId = null, textStampingPageId = null)
    }
    fun openSignForPage(pageId: String?) = _state.update {
        it.copy(signingPageId = pageId, croppingPageId = null, redactingPageId = null, watermarkingPageId = null, textStampingPageId = null)
    }
    fun openRedactForPage(pageId: String?) = _state.update {
        it.copy(redactingPageId = pageId, croppingPageId = null, signingPageId = null, watermarkingPageId = null, textStampingPageId = null)
    }
    fun openWatermarkForPage(pageId: String?) = _state.update {
        it.copy(watermarkingPageId = pageId, croppingPageId = null, signingPageId = null, redactingPageId = null, textStampingPageId = null)
    }
    fun openTextStampForPage(pageId: String?) = _state.update {
        it.copy(textStampingPageId = pageId, croppingPageId = null, signingPageId = null, redactingPageId = null, watermarkingPageId = null, annotatingPageId = null)
    }
    fun openAnnotateForPage(pageId: String?) = _state.update {
        it.copy(annotatingPageId = pageId, croppingPageId = null, signingPageId = null, redactingPageId = null, watermarkingPageId = null, textStampingPageId = null)
    }
    fun setReorderSheetOpen(open: Boolean) = _state.update { it.copy(reorderSheetOpen = open) }

    fun handleSharedImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val mode = if (uris.size > 1) DocMode.MULTI_PAGE else DocMode.CERTIFICATE
        _state.update { it.copy(selectedTab = 0, scanMode = mode) }
        ingestNewDocument(uris, mode, preCroppedByMlKit = false)
    }

    fun ingestNewDocument(uris: List<Uri>, mode: DocMode, preCroppedByMlKit: Boolean) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Processing ${uris.size} page(s)...") }
            runCatching {
                val defaultFilter = when (mode) {
                    DocMode.PORTAL_MEDIA -> FilterPreset.ORIGINAL
                    else -> FilterPreset.CERTIFICATE_COLOR
                }
                val pages = uris.mapIndexed { idx, uri ->
                    val label = when {
                        mode == DocMode.ID_CARD && idx == 0 -> "Front"
                        mode == DocMode.ID_CARD && idx == 1 -> "Back"
                        else -> "Page ${idx + 1}"
                    }
                    repository.ingestPageFromUri(uri, defaultFilter, label, preCroppedByMlKit)
                }
                val now = System.currentTimeMillis()
                val stamp = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(now))
                val prefix = when (mode) {
                    DocMode.CERTIFICATE -> "Certificate"
                    DocMode.ID_CARD -> "ID Card"
                    DocMode.MULTI_PAGE -> "Packet"
                    DocMode.PORTAL_MEDIA -> "Portal File"
                }
                val doc = AuraDocument(
                    id = UUID.randomUUID().toString(),
                    title = "$prefix · $stamp",
                    mode = mode,
                    pages = pages,
                    createdAtMs = now,
                    updatedAtMs = now,
                )
                val next = listOf(doc) + _state.value.documents
                repository.saveDocuments(next)
                val blurryCount = pages.count { it.blurWarning }
                _state.update {
                    it.copy(
                        documents = next,
                        activeDocumentId = doc.id,
                        activePageIndex = 0,
                        busy = false,
                        statusMessage = if (blurryCount > 0) "Saved. $blurryCount page(s) look slightly blurry — review crop." else null,
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Scan error: ${err.message}") }
            }
        }
    }

    /** Appends another side or additional pages directly onto an existing document. */
    fun appendPagesToActiveDoc(uris: List<Uri>, preCroppedByMlKit: Boolean) {
        val doc = _state.value.activeDocument ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Adding ${uris.size} page(s)...") }
            runCatching {
                val startIdx = doc.pages.size
                val added = uris.mapIndexed { i, uri ->
                    val label = if (doc.mode == DocMode.ID_CARD && startIdx + i == 1) "Back" else "Page ${startIdx + i + 1}"
                    repository.ingestPageFromUri(uri, doc.pages.lastOrNull()?.filter ?: FilterPreset.CERTIFICATE_COLOR, label, preCroppedByMlKit)
                }
                val updatedDoc = doc.copy(pages = doc.pages + added, updatedAtMs = System.currentTimeMillis())
                updateDocument(updatedDoc)
                _state.update { it.copy(activePageIndex = startIdx, busy = false, statusMessage = "Added ${added.size} page(s)") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Add page failed: ${err.message}") }
            }
        }
    }

    fun renameActiveDocument(newTitle: String) {
        val doc = _state.value.activeDocument ?: return
        val clean = newTitle.trim().ifBlank { return }
        viewModelScope.launch {
            updateDocument(doc.copy(title = clean, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun setActiveDocumentMode(newMode: DocMode) {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            updateDocument(doc.copy(mode = newMode, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun setActiveDocumentFolder(folder: String) {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            updateDocument(doc.copy(folder = folder.trim(), updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(statusMessage = if (folder.isBlank()) "Removed from folder." else "Moved to $folder") }
        }
    }

    fun toggleActiveDocumentLock() {
        val doc = _state.value.activeDocument ?: return
        val nextLocked = !doc.locked
        viewModelScope.launch {
            updateDocument(doc.copy(locked = nextLocked, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(statusMessage = if (nextLocked) "Document marked Locked." else "Document unlocked.") }
        }
    }

    fun applyStampsToPage(pageId: String, stamps: List<SignatureStamp>) {
        val doc = _state.value.activeDocument ?: return
        val idx = doc.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, signingPageId = null) }
            val updatedPage = repository.rerenderPage(doc.pages[idx], newStamps = stamps)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update {
                it.copy(
                    busy = false,
                    statusMessage = if (stamps.isEmpty()) "Signature removed." else "Signature stamped (non-destructive).",
                )
            }
        }
    }

    fun applyRedactionsToPage(pageId: String, boxes: List<RedactBox>) {
        val doc = _state.value.activeDocument ?: return
        val idx = doc.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, redactingPageId = null) }
            val updatedPage = repository.rerenderPage(doc.pages[idx], newRedactions = boxes)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update {
                it.copy(
                    busy = false,
                    statusMessage = if (boxes.isEmpty()) "Redactions cleared." else "${boxes.size} region(s) blacked out permanently on export.",
                )
            }
        }
    }

    fun applyWatermarkToPage(pageId: String, config: WatermarkConfig?) {
        val doc = _state.value.activeDocument ?: return
        val idx = doc.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, watermarkingPageId = null) }
            val updatedPage = repository.rerenderPage(doc.pages[idx], newWatermark = config)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update {
                it.copy(
                    busy = false,
                    statusMessage = if (config == null) "Watermark removed." else "Anti-misuse watermark applied.",
                )
            }
        }
    }

    fun applyTextStampsToPage(pageId: String, stamps: List<TextStamp>) {
        val doc = _state.value.activeDocument ?: return
        val idx = doc.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, textStampingPageId = null) }
            val updatedPage = repository.rerenderPage(doc.pages[idx], newTextStamps = stamps)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update {
                it.copy(
                    busy = false,
                    statusMessage = if (stamps.isEmpty()) "Text stamps cleared." else "Saved ${stamps.size} text stamp(s).",
                )
            }
        }
    }

    fun applyMarkupOverlayToPage(pageId: String, overlayBitmap: Bitmap) {
        val doc = _state.value.activeDocument ?: return
        val idx = doc.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, annotatingPageId = null) }
            val path = repository.saveMarkupOverlay(pageId, overlayBitmap)
            overlayBitmap.recycle()
            val updatedPage = repository.rerenderPage(doc.pages[idx], newMarkupOverlayPath = path)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(busy = false, statusMessage = "Annotation saved (non-destructive).") }
        }
    }

    fun clearMarkupOverlayOnPage(pageId: String) {
        val doc = _state.value.activeDocument ?: return
        val idx = doc.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, annotatingPageId = null) }
            val updatedPage = repository.rerenderPage(doc.pages[idx], newMarkupOverlayPath = null)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(busy = false, statusMessage = "Markup cleared.") }
        }
    }

    fun splitActiveBookPage() {
        val doc = _state.value.activeDocument ?: return
        val idx = _state.value.activePageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0))
        val page = doc.pages.getOrNull(idx) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Splitting 2-page book spread...") }
            runCatching {
                val (leftPage, rightPage) = repository.splitBookSpread(page)
                val newPages = doc.pages.toMutableList().apply {
                    removeAt(idx)
                    add(idx, rightPage)
                    add(idx, leftPage)
                }
                updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
                _state.update { it.copy(busy = false, activePageIndex = idx, statusMessage = "Split into Left & Right pages!") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Split failed: ${err.message}") }
            }
        }
    }

    fun applyAdjustmentsToActivePage(adjustments: ImageAdjustments) {
        val doc = _state.value.activeDocument ?: return
        val idx = _state.value.activePageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0))
        val page = doc.pages.getOrNull(idx) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val updatedPage = repository.rerenderPage(page, newAdjustments = adjustments)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update {
                it.copy(
                    busy = false,
                    statusMessage = if (adjustments.isNeutral()) "Exposure reset." else "Adjustments applied.",
                )
            }
        }
    }

    fun setActiveDocumentExpiry(expiryMs: Long?) {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            val updated = doc.copy(expiryDateMs = expiryMs, updatedAtMs = System.currentTimeMillis())
            updateDocument(updated)
            ExpiryReminderScheduler.schedule(getApplication(), updated)
            _state.update {
                it.copy(
                    statusMessage = if (expiryMs == null) "Expiry reminder removed." else "Offline expiry reminder scheduled (30d before).",
                )
            }
        }
    }

    fun reorderPage(fromIndex: Int, toIndex: Int) {
        val doc = _state.value.activeDocument ?: return
        if (fromIndex !in doc.pages.indices || toIndex !in doc.pages.indices || fromIndex == toIndex) return
        val list = doc.pages.toMutableList()
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        viewModelScope.launch {
            updateDocument(doc.copy(pages = list, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(activePageIndex = toIndex) }
        }
    }

    fun duplicatePageAt(index: Int) {
        val doc = _state.value.activeDocument ?: return
        val src = doc.pages.getOrNull(index) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val cloned = repository.clonePageFiles(src, "${src.label} Copy".trim())
            val list = doc.pages.toMutableList().apply { add(index + 1, cloned) }
            updateDocument(doc.copy(pages = list, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(busy = false, activePageIndex = index + 1, statusMessage = "Page duplicated.") }
        }
    }

    fun copyPageToDocument(pageId: String, targetDocId: String) {
        val srcDoc = _state.value.activeDocument ?: return
        val srcPage = srcDoc.pages.firstOrNull { it.id == pageId } ?: return
        val targetDoc = _state.value.documents.firstOrNull { it.id == targetDocId } ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val cloned = repository.clonePageFiles(srcPage, "Page ${targetDoc.pages.size + 1}")
            val updatedTarget = targetDoc.copy(pages = targetDoc.pages + cloned, updatedAtMs = System.currentTimeMillis())
            updateDocument(updatedTarget)
            _state.update { it.copy(busy = false, statusMessage = "Copied page to \"${targetDoc.title}\".") }
        }
    }

    fun removePageAt(index: Int) {
        val doc = _state.value.activeDocument ?: return
        if (doc.pages.size <= 1 || index !in doc.pages.indices) return
        val newPages = doc.pages.toMutableList().apply { removeAt(index) }
        viewModelScope.launch {
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(activePageIndex = it.activePageIndex.coerceAtMost(newPages.lastIndex)) }
        }
    }

    fun exportExamComboPack(pack: ExamComboPack) {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Building ${pack.title}...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(26)
                val outZip = repository.createExportFile("${safeName}_${pack.id}.zip")
                val sigFile = _state.value.savedSignatures.firstOrNull()
                ComboPackBuilder.buildComboZip(
                    doc = doc,
                    pack = pack,
                    signatureFile = sigFile,
                    outZip = outZip,
                    tempDir = File(getApplication<Application>().cacheDir, "exports"),
                )
                repository.saveToPublicStorage(outZip, "application/zip")
                val res = ExportResult(outZip.name, outZip.absolutePath, "application/zip", outZip.length())
                val note = if (sigFile == null) " (No saved signature yet — draw one in Toolkit to include it)" else ""
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = res,
                        statusMessage = "${pack.title} ready · ${VaultRepository.formatBytes(res.sizeBytes)}$note",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Combo pack failed: ${err.message}") }
            }
        }
    }

    fun compressExternalPdf(uri: Uri, targetMaxKb: Int) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Compressing PDF to ≤ $targetMaxKb KB...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Compressed_${targetMaxKb}KB_${System.currentTimeMillis()}.pdf")
                PdfEngine.compressExternalPdf(getApplication(), uri, targetMaxKb.coerceIn(50, 20000), outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length())
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = res,
                        statusMessage = "Compressed PDF → ${VaultRepository.formatBytes(res.sizeBytes)}",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Compress failed: ${err.message}") }
            }
        }
    }

    fun exportEncryptedVaultBackup(password: String) {
        if (password.length < 4) {
            _state.update { it.copy(statusMessage = "Use a backup password of at least 4 characters.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Encrypting vault backup (AES-256)...") }
            runCatching {
                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                val outFile = repository.createExportFile("OwnDocs_Vault_$stamp.aurabackup")
                VaultBackupManager.exportEncryptedBackup(getApplication(), password, outFile)
                repository.saveToPublicStorage(outFile, "application/octet-stream")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/octet-stream", outFile.length())
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = res,
                        statusMessage = "Encrypted backup ready (${VaultRepository.formatBytes(res.sizeBytes)})",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Backup failed: ${err.message}") }
            }
        }
    }

    fun restoreEncryptedVaultBackup(uri: Uri, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Decrypting & restoring vault...") }
            runCatching {
                val count = VaultBackupManager.restoreEncryptedBackup(getApplication(), uri, password)
                val docs = repository.loadDocuments()
                val sigs = withContext(Dispatchers.IO) { repository.listSignatures() }
                _state.update {
                    it.copy(
                        busy = false,
                        documents = docs,
                        savedSignatures = sigs,
                        statusMessage = "Restored $count file(s) · ${docs.size} document(s) in Vault.",
                    )
                }
            }.onFailure {
                _state.update { it.copy(busy = false, statusMessage = "Wrong password or invalid .aurabackup file.") }
            }
        }
    }

    fun exportPassportSheet4x6(savePublic: Boolean = true) {
        val doc = _state.value.activeDocument ?: return
        val page = doc.pages.getOrNull(_state.value.activePageIndex) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Building 4×6\" Passport Photo Sheet...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
                val outFile = repository.createExportFile("${safeName}_Passport_4x6.pdf")
                PdfEngine.exportPassportSheet4x6Pdf(page, outFile)
                if (savePublic) repository.saveToPublicStorage(outFile, "application/pdf")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length())
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = res,
                        statusMessage = "4×6\" sheet ready (8 × 35×45 mm) · ${VaultRepository.formatBytes(res.sizeBytes)}",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Passport sheet failed: ${err.message}") }
            }
        }
    }

    /** Runs offline on-device OCR on the active page and caches text for Vault search & Searchable PDFs. */
    fun runOcrOnActivePage(script: OcrScript = OcrScript.ENGLISH) {
        val doc = _state.value.activeDocument ?: return
        val idx = _state.value.activePageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0))
        val page = doc.pages.getOrNull(idx) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, ocrScript = script, statusMessage = "Reading text offline (${script.label})...") }
            runCatching {
                val bmp = BitmapFactory.decodeFile(page.processedPath) ?: error("Could not load page")
                val res = OcrEngine.recognizeBitmap(bmp, script)
                bmp.recycle()
                val updatedPage = page.copy(ocrText = res.fullText)
                val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
                updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
                _state.update {
                    it.copy(
                        busy = false,
                        ocrSheetText = res.fullText.ifBlank { "(No readable text detected — try Crisp Text filter or higher lighting.)" },
                        statusMessage = null,
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "OCR unavailable yet (needs 1-time Play Services model): ${err.message}",
                    )
                }
            }
        }
    }

    fun exportActiveAsSearchablePdf() {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Building searchable PDF...") }
            runCatching {
                // Auto-OCR any page that hasn't been scanned for text yet
                val enriched = doc.pages.map { p ->
                    if (p.ocrText.isNotBlank()) p else {
                        val bmp = BitmapFactory.decodeFile(p.processedPath)
                        if (bmp != null) {
                            val txt = runCatching { OcrEngine.recognizeBitmap(bmp, _state.value.ocrScript).fullText }.getOrDefault("")
                            bmp.recycle()
                            p.copy(ocrText = txt)
                        } else p
                    }
                }
                val updatedDoc = doc.copy(pages = enriched, updatedAtMs = System.currentTimeMillis())
                updateDocument(updatedDoc)
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
                val outFile = repository.createExportFile("${safeName}_searchable.pdf")
                PdfEngine.exportSearchablePdf(getApplication(), enriched, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length())
                _state.update { it.copy(busy = false, lastExport = res, statusMessage = "Searchable PDF saved (${VaultRepository.formatBytes(res.sizeBytes)})") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Searchable PDF failed: ${err.message}") }
            }
        }
    }

    fun lockExternalPdf(uri: Uri, password: String, printOnly: Boolean) {
        if (password.length < 4) {
            _state.update { it.copy(statusMessage = "Use a password of at least 4 characters.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Encrypting PDF (AES-256)...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Locked_${System.currentTimeMillis()}.pdf")
                PdfEngine.lockPdf(getApplication(), uri, password, printOnly, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length())
                _state.update { it.copy(busy = false, lastExport = res, statusMessage = "Locked with AES-256 → ${VaultRepository.formatBytes(res.sizeBytes)}") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Lock failed: ${err.message}") }
            }
        }
    }

    fun unlockExternalPdf(uri: Uri, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Unlocking PDF locally...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Unlocked_${System.currentTimeMillis()}.pdf")
                PdfEngine.unlockPdf(getApplication(), uri, password, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length())
                _state.update { it.copy(busy = false, lastExport = res, statusMessage = "Unlocked locally → ${VaultRepository.formatBytes(res.sizeBytes)}") }
            }.onFailure {
                _state.update { it.copy(busy = false, statusMessage = "Wrong password or unsupported encryption.") }
            }
        }
    }

    fun applyFilterToActivePage(filter: FilterPreset) {
        val doc = _state.value.activeDocument ?: return
        val idx = _state.value.activePageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0))
        val page = doc.pages.getOrNull(idx) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val updatedPage = repository.rerenderPage(page, newFilter = filter)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(busy = false) }
        }
    }

    fun rotateActivePage() {
        val doc = _state.value.activeDocument ?: return
        val idx = _state.value.activePageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0))
        val page = doc.pages.getOrNull(idx) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val updatedPage = repository.rerenderPage(page, newRotationDeg = page.rotationDeg + 90)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(busy = false) }
        }
    }

    fun applyManualCrop(pageId: String, quad: CropQuad) {
        val doc = _state.value.activeDocument ?: return
        val idx = doc.pages.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, croppingPageId = null) }
            val updatedPage = repository.rerenderPage(doc.pages[idx], newQuad = quad)
            val newPages = doc.pages.toMutableList().apply { set(idx, updatedPage) }
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(busy = false, statusMessage = "Crop applied (non-destructive).") }
        }
    }

    fun moveActivePage(delta: Int) {
        val doc = _state.value.activeDocument ?: return
        val from = _state.value.activePageIndex
        val to = (from + delta).coerceIn(0, doc.pages.lastIndex)
        if (from == to || doc.pages.size < 2) return
        val list = doc.pages.toMutableList()
        val moved = list.removeAt(from)
        list.add(to, moved)
        viewModelScope.launch {
            updateDocument(doc.copy(pages = list, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(activePageIndex = to) }
        }
    }

    fun removeActivePage() {
        val doc = _state.value.activeDocument ?: return
        if (doc.pages.size <= 1) return
        val idx = _state.value.activePageIndex.coerceIn(0, doc.pages.lastIndex)
        val newPages = doc.pages.toMutableList().apply { removeAt(idx) }
        viewModelScope.launch {
            updateDocument(doc.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
            _state.update { it.copy(activePageIndex = idx.coerceAtMost(newPages.lastIndex)) }
        }
    }

    fun deleteDocument(doc: AuraDocument) {
        viewModelScope.launch {
            repository.deleteDocumentFiles(doc)
            val next = _state.value.documents.filterNot { it.id == doc.id }
            repository.saveDocuments(next)
            _state.update {
                it.copy(
                    documents = next,
                    activeDocumentId = if (it.activeDocumentId == doc.id) null else it.activeDocumentId,
                    statusMessage = "Deleted locally.",
                )
            }
        }
    }

    fun exportActiveAsPdf(targetMaxKb: Int? = null, idCardSheet: Boolean = false, savePublic: Boolean = false) {
        val doc = _state.value.activeDocument ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Building PDF...") }
            runCatching {
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
                val suffix = when {
                    idCardSheet -> "_ID_A4"
                    targetMaxKb != null -> "_${targetMaxKb}KB"
                    else -> ""
                }
                val outFile = repository.createExportFile("${safeName}${suffix}.pdf")
                if (idCardSheet) {
                    PdfEngine.exportIdCardA4Pdf(doc.pages.first(), doc.pages.getOrNull(1), outFile)
                } else {
                    PdfEngine.exportPagesToPdf(doc.pages, outFile, targetMaxKb = targetMaxKb)
                }
                if (savePublic) repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                updateDocument(doc.copy(lastExportedSizeBytes = size, updatedAtMs = System.currentTimeMillis()))
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", size)
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = res,
                        statusMessage = "Exported ${VaultRepository.formatBytes(size)}" + if (savePublic) " to Downloads/OwnDocs" else "",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Export failed: ${err.message}") }
            }
        }
    }

    fun exportActivePageAsImage(preset: PortalPreset? = null, customKb: Int? = null, savePublic: Boolean = false) {
        val doc = _state.value.activeDocument ?: return
        val page = doc.pages.getOrNull(_state.value.activePageIndex) ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Compressing image...") }
            runCatching {
                val bmp = BitmapFactory.decodeFile(page.processedPath) ?: error("Could not load page")
                val targetKb = preset?.targetMaxKb ?: customKb ?: 200
                val compressed = withContext(Dispatchers.Default) {
                    ExactKbCompressor.compressToTargetKb(
                        source = bmp,
                        targetMaxKb = targetKb,
                        exactWidthPx = preset?.targetWidthPx,
                        exactHeightPx = preset?.targetHeightPx,
                    )
                }
                bmp.recycle()
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
                val outFile = repository.createExportFile("${safeName}_${targetKb}KB.jpg")
                withContext(Dispatchers.IO) { FileOutputStream(outFile).use { it.write(compressed.bytes) } }
                if (savePublic) repository.saveToPublicStorage(outFile, "image/jpeg")
                val res = ExportResult(
                    fileName = outFile.name,
                    path = outFile.absolutePath,
                    mimeType = "image/jpeg",
                    sizeBytes = outFile.length(),
                    qualityUsed = compressed.qualityUsed,
                    dimensions = "${compressed.width}×${compressed.height} px",
                )
                _state.update {
                    it.copy(
                        busy = false,
                        lastExport = res,
                        statusMessage = "Ready: ${VaultRepository.formatBytes(res.sizeBytes)} (${res.dimensions}, Q${res.qualityUsed})",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Compress failed: ${err.message}") }
            }
        }
    }

    fun mergeExternalPdfs(uris: List<Uri>) {
        if (uris.size < 2) {
            _state.update { it.copy(statusMessage = "Pick at least 2 PDFs to merge.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Merging ${uris.size} PDFs...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Merged_${System.currentTimeMillis()}.pdf")
                PdfEngine.mergePdfUris(getApplication(), uris, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length())
                _state.update { it.copy(busy = false, lastExport = res, statusMessage = "Merged ${uris.size} PDFs → ${VaultRepository.formatBytes(res.sizeBytes)}") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Merge error: ${err.message}") }
            }
        }
    }

    fun extractPagesFromPdf(uri: Uri, rangeSpec: String) {
        val pages = PdfEngine.parsePageRanges(rangeSpec)
        if (pages.isEmpty()) {
            _state.update { it.copy(statusMessage = "Enter pages like: 1-3, 5") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Extracting pages...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Extracted_${System.currentTimeMillis()}.pdf")
                PdfEngine.extractPdfPages(getApplication(), uri, pages, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val res = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", outFile.length())
                _state.update { it.copy(busy = false, lastExport = res, statusMessage = "Extracted ${pages.size} page(s) → ${VaultRepository.formatBytes(res.sizeBytes)}") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Split error: ${err.message}") }
            }
        }
    }

    fun convertPdfToImages(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Rendering PDF pages...") }
            runCatching {
                val outDir = File(getApplication<Application>().cacheDir, "exports/pdf_pages_${System.currentTimeMillis()}")
                val imgs = PdfEngine.pdfToImages(getApplication(), uri, outDir)
                imgs.forEach { repository.saveToPublicStorage(it, "image/jpeg") }
                _state.update { it.copy(busy = false, statusMessage = "Saved ${imgs.size} image(s) to Pictures/OwnDocs.") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Convert error: ${err.message}") }
            }
        }
    }

    fun saveSignatureFromBitmap(bitmap: Bitmap, label: String = "My Signature") {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching {
                val file = repository.saveSignatureBitmap(bitmap, label)
                repository.saveToPublicStorage(file, "image/png")
                val sigs = withContext(Dispatchers.IO) { repository.listSignatures() }
                _state.update { it.copy(busy = false, savedSignatures = sigs, statusMessage = "Saved transparent PNG to Pictures/OwnDocs.") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Signature error: ${err.message}") }
            }
        }
    }

    fun extractSignatureFromPhoto(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Removing paper background...") }
            runCatching {
                val src = ImageFilters.decodeUprightBitmap(getApplication(), uri, maxDimension = 1400)
                    ?: error("Could not read photo")
                val cleanPng = withContext(Dispatchers.Default) { SignatureExtractor.extractTransparentInk(src) }
                src.recycle()
                val file = repository.saveSignatureBitmap(cleanPng, "extracted_sign")
                cleanPng.recycle()
                repository.saveToPublicStorage(file, "image/png")
                val sigs = withContext(Dispatchers.IO) { repository.listSignatures() }
                _state.update { it.copy(busy = false, savedSignatures = sigs, statusMessage = "Clean signature PNG saved to Pictures/OwnDocs.") }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Extract error: ${err.message}") }
            }
        }
    }

    fun shareExport(result: ExportResult) {
        repository.shareFile(File(result.path), result.mimeType)
    }

    fun saveExportToDownloads(result: ExportResult) {
        viewModelScope.launch {
            val uri = repository.saveToPublicStorage(File(result.path), result.mimeType)
            _state.update {
                it.copy(
                    statusMessage = if (uri != null) {
                        "Saved to ${if (result.mimeType.startsWith("image/")) "Pictures" else "Downloads"}/OwnDocs"
                    } else {
                        "Could not save file."
                    },
                )
            }
        }
    }

    fun openPassportStudio(sourcePath: String? = null) {
        _state.update { it.copy(passportStudioOpen = true, passportSourcePath = sourcePath) }
    }

    fun closePassportStudio() {
        _state.update { it.copy(passportStudioOpen = false, passportSourcePath = null) }
    }

    fun openPdfPicker(uri: Uri, purpose: PdfPickerPurpose) {
        _state.update { it.copy(pdfPickerUri = uri, pdfPickerPurpose = purpose) }
    }

    fun closePdfPicker() {
        _state.update { it.copy(pdfPickerUri = null) }
    }

    fun openDirectSign(uri: Uri, pageIndex0Based: Int) {
        _state.update { it.copy(pdfPickerUri = null, directSignPdfUri = uri, directSignPageIndex = pageIndex0Based) }
    }

    fun closeDirectSign() {
        _state.update { it.copy(directSignPdfUri = null) }
    }

    fun confirmPickerToImages(
        selected1Based: List<Int>,
        format: OutputImageFormat,
        dpiScale: Float,
        stitchLong: Boolean,
        zipAll: Boolean,
    ) {
        val uri = _state.value.pdfPickerUri ?: return
        val rangeSpec = PdfUtilitiesEngine.formatSelectionRange(selected1Based)
        closePdfPicker()
        if (!zipAll) {
            convertPdfToImagesPro(uri, format, dpiScale, rangeSpec, stitchLong)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Rendering ${selected1Based.size} page(s) to ZIP...") }
            runCatching {
                val tmpDir = File(getApplication<Application>().cacheDir, "picker_img_${System.currentTimeMillis()}").apply { mkdirs() }
                val files = ConversionEngine.pdfToImagesFormatted(
                    context = getApplication(),
                    sourceUri = uri,
                    format = format,
                    dpiScale = dpiScale,
                    pageRangeSpec = rangeSpec,
                    stitchLongImage = false,
                    outDir = tmpDir,
                )
                val outZip = repository.createExportFile("OwnDocs_PDF_Pages_${System.currentTimeMillis()}.zip")
                withContext(Dispatchers.IO) {
                    java.util.zip.ZipOutputStream(FileOutputStream(outZip)).use { zos ->
                        files.forEach { f ->
                            zos.putNextEntry(java.util.zip.ZipEntry(f.name))
                            f.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                    tmpDir.deleteRecursively()
                }
                repository.saveToPublicStorage(outZip, "application/zip")
                val size = outZip.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Saved ${files.size} page(s) ZIP (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(outZip.name, outZip.absolutePath, "application/zip", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Export error: ${err.message}") }
            }
        }
    }

    fun confirmPickerExtractPdf(selected1Based: List<Int>) {
        val uri = _state.value.pdfPickerUri ?: return
        closePdfPicker()
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Extracting ${selected1Based.size} page(s)...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Extracted_${selected1Based.size}p_${System.currentTimeMillis()}.pdf")
                PdfUtilitiesEngine.extractSelectedPages(getApplication(), uri, selected1Based, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Saved ${selected1Based.size}-page PDF (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Extract error: ${err.message}") }
            }
        }
    }

    fun confirmPickerToWord(selected1Based: List<Int>, useOcr: Boolean) {
        val uri = _state.value.pdfPickerUri ?: return
        closePdfPicker()
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Converting ${selected1Based.size} page(s) → Word...") }
            runCatching {
                val tmpPdf = File(getApplication<Application>().cacheDir, "p2w_sel_${System.currentTimeMillis()}.pdf")
                PdfUtilitiesEngine.extractSelectedPages(getApplication(), uri, selected1Based, tmpPdf)
                val wordDoc = ConversionEngine.pdfToWordDocument(
                    context = getApplication(),
                    sourceUri = Uri.fromFile(tmpPdf),
                    titleFallback = "PDF_${selected1Based.size}p_Word",
                    useOcrIfScanned = useOcr,
                )
                tmpPdf.delete()
                val next = listOf(wordDoc) + _state.value.wordDocuments
                wordRepository.saveWordDocuments(next)
                _state.update {
                    it.copy(
                        busy = false,
                        wordDocuments = next,
                        activeWordDocId = wordDoc.id,
                        convertHubOpen = false,
                        statusMessage = "Converted ${selected1Based.size} page(s) to Word Studio!",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "PDF→Word error: ${err.message}") }
            }
        }
    }

    fun applyDirectPdfSign(
        signatureFile: File,
        cxFrac: Float,
        cyFrac: Float,
        widthFrac: Float,
        dateText: String?,
    ) {
        val uri = _state.value.directSignPdfUri ?: return
        val pageIdx = _state.value.directSignPageIndex
        closeDirectSign()
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Signing PDF page ${pageIdx + 1}...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Signed_${System.currentTimeMillis()}.pdf")
                PdfUtilitiesEngine.signPdfPage(getApplication(), uri, pageIdx, signatureFile, cxFrac, cyFrac, widthFrac, dateText, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Signed PDF saved (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Sign PDF error: ${err.message}") }
            }
        }
    }

    fun exportNUpPdf(uri: Uri, pagesPerSheet: Int) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Building $pagesPerSheet-in-1 A4 PDF...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_${pagesPerSheet}in1_${System.currentTimeMillis()}.pdf")
                PdfUtilitiesEngine.exportNUpPdf(getApplication(), uri, pagesPerSheet, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Saved $pagesPerSheet-in-1 PDF (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "N-Up error: ${err.message}") }
            }
        }
    }

    fun convertDarkSlidesToWhite(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Converting dark slides to white paper...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_WhiteSlides_${System.currentTimeMillis()}.pdf")
                val (_, inverted) = PdfUtilitiesEngine.convertDarkSlidesToWhitePdf(getApplication(), uri, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Inverted $inverted dark page(s) · Saved to Downloads/OwnDocs.",
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Slide convert error: ${err.message}") }
            }
        }
    }

    fun stampPdfFooter(uri: Uri, footerLabel: String, includePageNumbers: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Stamping page numbers & footer...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Numbered_${System.currentTimeMillis()}.pdf")
                PdfUtilitiesEngine.stampPageNumbersAndFooter(getApplication(), uri, footerLabel, includePageNumbers, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Stamped PDF saved (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Stamp error: ${err.message}") }
            }
        }
    }

    fun mergeVaultDocuments(ids: Set<String>) {
        val docs = _state.value.documents.filter { it.id in ids }
        if (docs.size < 2) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Merging ${docs.size} document(s)...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Merged_${docs.size}docs_${System.currentTimeMillis()}.pdf")
                PdfUtilitiesEngine.mergeVaultDocumentsToPdf(docs, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Merged ${docs.size} doc(s) (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(outFile.name, outFile.absolutePath, "application/pdf", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Merge error: ${err.message}") }
            }
        }
    }

    fun exportVaultDocumentsZip(ids: Set<String>) {
        val docs = _state.value.documents.filter { it.id in ids }
        if (docs.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Zipping ${docs.size} document(s)...") }
            runCatching {
                val outZip = repository.createExportFile("OwnDocs_Vault_${docs.size}docs_${System.currentTimeMillis()}.zip")
                PdfUtilitiesEngine.exportVaultDocumentsZip(docs, getApplication<Application>().cacheDir, outZip)
                repository.saveToPublicStorage(outZip, "application/zip")
                val size = outZip.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Zipped ${docs.size} doc(s) (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(outZip.name, outZip.absolutePath, "application/zip", size),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "ZIP error: ${err.message}") }
            }
        }
    }

    fun deleteVaultDocuments(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val remaining = _state.value.documents.filterNot { it.id in ids }
            repository.saveDocuments(remaining)
            _state.update { it.copy(documents = remaining, statusMessage = "Deleted ${ids.size} document(s).") }
            refreshStorageStats()
        }
    }

    fun exportPassportSheetPdf(portrait: Bitmap, plan: PassportSheetPlan) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Building ${plan.slots.size}-copy Passport PDF...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Passport_${plan.slots.size}x_${System.currentTimeMillis()}.pdf")
                PassportBackgroundEngine.exportSheetPdf(portrait, plan, outFile)
                repository.saveToPublicStorage(outFile, "application/pdf")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Saved ${plan.slots.size}-copy PDF (${VaultRepository.formatBytes(size)}) to Downloads/OwnDocs.",
                        lastExport = ExportResult(
                            fileName = outFile.name,
                            path = outFile.absolutePath,
                            mimeType = "application/pdf",
                            sizeBytes = size,
                        ),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Passport PDF error: ${err.message}") }
            }
        }
    }

    fun exportPassportSheetJpg(portrait: Bitmap, plan: PassportSheetPlan) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Rendering 300 DPI ${plan.slots.size}-copy JPG...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Passport_${plan.slots.size}x_${System.currentTimeMillis()}.jpg")
                withContext(Dispatchers.Default) {
                    val sheet = PassportBackgroundEngine.renderSheetBitmap(portrait, plan, dpi = 300)
                    FileOutputStream(outFile).use { sheet.compress(Bitmap.CompressFormat.JPEG, 94, it) }
                    sheet.recycle()
                }
                repository.saveToPublicStorage(outFile, "image/jpeg")
                val size = outFile.length()
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Saved 300 DPI sheet (${VaultRepository.formatBytes(size)}) to Pictures/OwnDocs.",
                        lastExport = ExportResult(
                            fileName = outFile.name,
                            path = outFile.absolutePath,
                            mimeType = "image/jpeg",
                            sizeBytes = size,
                        ),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Passport JPG error: ${err.message}") }
            }
        }
    }

    fun exportPassportSingleExactKb(
        portrait: Bitmap,
        maxKb: Int,
        size: PassportPhotoSize,
        customWidthPx: Int? = null,
        customHeightPx: Int? = null,
    ) {
        val targetW = customWidthPx ?: size.exportWidthPx
        val targetH = customHeightPx ?: size.exportHeightPx
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Compressing portrait (${targetW}×${targetH} px ≤ $maxKb KB)...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Photo_${targetW}x${targetH}_${maxKb}KB_${System.currentTimeMillis()}.jpg")
                val compressed = withContext(Dispatchers.Default) {
                    ExactKbCompressor.compressToTargetKb(
                        source = portrait,
                        targetMaxKb = maxKb,
                        exactWidthPx = targetW,
                        exactHeightPx = targetH,
                    )
                }
                withContext(Dispatchers.IO) { outFile.writeBytes(compressed.bytes) }
                val finalBytes = compressed.bytes.size.toLong()
                repository.saveToPublicStorage(outFile, "image/jpeg")
                _state.update {
                    it.copy(
                        busy = false,
                        statusMessage = "Saved portrait (${VaultRepository.formatBytes(finalBytes)}) to Pictures/OwnDocs.",
                        lastExport = ExportResult(
                            fileName = outFile.name,
                            path = outFile.absolutePath,
                            mimeType = "image/jpeg",
                            sizeBytes = finalBytes,
                            qualityUsed = compressed.qualityUsed,
                            dimensions = "${compressed.width}×${compressed.height} px",
                        ),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Portrait export error: ${err.message}") }
            }
        }
    }

    fun sharePassportWhatsApp(portrait: Bitmap, plan: PassportSheetPlan) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = "Preparing sheet for WhatsApp...") }
            runCatching {
                val outFile = repository.createExportFile("OwnDocs_Passport_${plan.slots.size}x_${System.currentTimeMillis()}.pdf")
                PassportBackgroundEngine.exportSheetPdf(portrait, plan, outFile)
                _state.update { it.copy(busy = false, statusMessage = null) }
                repository.shareFile(outFile, "application/pdf")
            }.onFailure { err ->
                _state.update { it.copy(busy = false, statusMessage = "Share error: ${err.message}") }
            }
        }
    }

    private suspend fun updateDocument(updated: AuraDocument) {
        val next = _state.value.documents
            .map { if (it.id == updated.id) updated else it }
            .sortedByDescending { it.updatedAtMs }
        repository.saveDocuments(next)
        _state.update { it.copy(documents = next) }
    }
}
