package com.brayan.aeropdf

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.brayan.aeropdf.pdf.Annot
import com.brayan.aeropdf.pdf.FormFieldInfo
import com.brayan.aeropdf.pdf.InkAnnot
import com.brayan.aeropdf.pdf.PdfEditor
import com.brayan.aeropdf.pdf.PdfSession
import com.brayan.aeropdf.pdf.StampAnnot
import com.brayan.aeropdf.ui.theme.Aero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Tool { VIEW, PEN, HIGHLIGHT, TEXT, SIGN }
enum class Screen { HOME, VIEWER, PAGES }

data class RecentFile(val uri: String, val name: String)

class PdfViewModel(app: Application) : AndroidViewModel(app) {

    private val context: Context get() = getApplication<Application>()
    private val prefs = app.getSharedPreferences("aeropdf", Context.MODE_PRIVATE)

    private var session: PdfSession? = null

    var screen by mutableStateOf(Screen.HOME)
    var fileName by mutableStateOf("")
        private set
    var pageAspects by mutableStateOf<List<Float>>(emptyList())
        private set
    var version by mutableIntStateOf(0)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    var dirty by mutableStateOf(false)
        private set

    var tool by mutableStateOf(Tool.VIEW)
    var penColor by mutableStateOf(Aero.PenColors[1])
    var penWidth by mutableFloatStateOf(0.005f)
    var highlightColor by mutableStateOf(Aero.HighlightColors[0])
    var highlightWidth by mutableFloatStateOf(0.03f)

    var pendingStamp by mutableStateOf<Bitmap?>(null)
        private set

    val annotations = mutableStateMapOf<Int, List<Annot>>()
    private val undoStack = ArrayDeque<Pair<Int, Long>>()
    var canUndo by mutableStateOf(false)
        private set

    val recents = mutableStateListOf<RecentFile>()

    var formFields by mutableStateOf<List<FormFieldInfo>?>(null)
        private set

    private var nextId = 1L

    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 5).toInt()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private val workDir = File(app.cacheDir, "work").apply { mkdirs() }
    private val workFile = File(workDir, "current.pdf")

    init {
        PdfEditor.init(app)
        loadRecents()
    }

    val pageCount: Int get() = pageAspects.size
    val hasPendingAnnotations: Boolean get() = annotations.values.any { it.isNotEmpty() }

    fun open(uri: Uri) {
        viewModelScope.launch {
            busy = true
            try {
                session?.close()
                session = null
                pageAspects = emptyList()
                resetEditingState()
                val name = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: Exception) {
                    }
                    val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo abrir el archivo")
                    val tmp = File(workDir, "incoming.pdf")
                    input.use { inp -> tmp.outputStream().use { out -> inp.copyTo(out) } }
                    if (!tmp.renameTo(workFile)) {
                        tmp.copyTo(workFile, overwrite = true)
                        tmp.delete()
                    }
                    queryName(uri)
                }
                val s = PdfSession(workFile)
                s.open()
                session = s
                fileName = name
                resetEditingState()
                pageAspects = s.pageAspects
                version++
                dirty = false
                screen = Screen.VIEWER
                addRecent(RecentFile(uri.toString(), name))
            } catch (e: SecurityException) {
                message = "El PDF está protegido con contraseña"
                screen = Screen.HOME
            } catch (e: Exception) {
                message = "No se pudo abrir: ${e.message ?: "archivo inválido"}"
                screen = Screen.HOME
                recents.removeAll { it.uri == uri.toString() }
                saveRecents()
            } finally {
                busy = false
            }
        }
    }

    fun closeDocument() {
        viewModelScope.launch {
            session?.close()
            session = null
            pageAspects = emptyList()
            resetEditingState()
            dirty = false
            cache.evictAll()
            screen = Screen.HOME
        }
    }

    private fun resetEditingState() {
        annotations.clear()
        undoStack.clear()
        canUndo = false
        pendingStamp = null
        tool = Tool.VIEW
        formFields = null
        cache.evictAll()
    }

    private fun queryName(uri: Uri): String {
        var name: String? = null
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) name = c.getString(0)
            }
        } catch (_: Exception) {
        }
        return name ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Documento.pdf"
    }

    suspend fun render(index: Int, widthPx: Int): Bitmap? {
        val key = "$version:$index:$widthPx"
        cache.get(key)?.let { return it }
        val bmp = try {
            session?.render(index, widthPx)
        } catch (_: Exception) {
            null
        } ?: return null
        cache.put(key, bmp)
        return bmp
    }

    fun addInk(page: Int, points: List<Offset>, highlight: Boolean) {
        if (points.isEmpty()) return
        val a = InkAnnot(
            id = nextId++,
            points = points,
            color = if (highlight) highlightColor else penColor,
            width = if (highlight) highlightWidth else penWidth,
            highlight = highlight
        )
        push(page, a)
    }

    private var pendingWidth = 0.35f

    fun prepareStamp(bitmap: Bitmap, widthFraction: Float) {
        pendingStamp = bitmap
        pendingWidth = widthFraction
    }

    fun cancelStamp() {
        pendingStamp = null
    }

    fun placeStamp(page: Int, u: Float, v: Float) {
        val bmp = pendingStamp ?: return
        val aspect = pageAspects.getOrNull(page) ?: return
        val w = pendingWidth.coerceIn(0.02f, 0.95f)
        val h = w * (bmp.height.toFloat() / bmp.width) / aspect
        val x = (u - w / 2f).coerceIn(0f, (1f - w).coerceAtLeast(0f))
        val y = (v - h / 2f).coerceIn(0f, (1f - h).coerceAtLeast(0f))
        push(page, StampAnnot(nextId++, bmp, x, y, w, h))
        pendingStamp = null
    }

    fun moveStamp(page: Int, id: Long, dx: Float, dy: Float) {
        val list = annotations[page] ?: return
        annotations[page] = list.map {
            if (it is StampAnnot && it.id == id) {
                it.copy(
                    x = (it.x + dx).coerceIn(0f, (1f - it.w).coerceAtLeast(0f)),
                    y = (it.y + dy).coerceIn(0f, (1f - it.h).coerceAtLeast(0f))
                )
            } else it
        }
    }

    fun resizeStamp(page: Int, id: Long, factor: Float) {
        val list = annotations[page] ?: return
        annotations[page] = list.map {
            if (it is StampAnnot && it.id == id) {
                val nw = (it.w * factor).coerceIn(0.03f, 0.95f)
                val nh = it.h * (nw / it.w)
                it.copy(w = nw, h = nh, x = it.x.coerceAtMost(1f - nw), y = it.y.coerceAtMost((1f - nh).coerceAtLeast(0f)))
            } else it
        }
    }

    fun removeAnnot(page: Int, id: Long) {
        val list = annotations[page] ?: return
        annotations[page] = list.filterNot { it.id == id }
        undoStack.removeAll { it.second == id }
        canUndo = undoStack.isNotEmpty()
    }

    private fun push(page: Int, a: Annot) {
        annotations[page] = (annotations[page] ?: emptyList()) + a
        undoStack.addLast(page to a.id)
        canUndo = true
        dirty = true
    }

    fun undo() {
        val last = undoStack.removeLastOrNull() ?: return
        val list = annotations[last.first] ?: emptyList()
        annotations[last.first] = list.filterNot { it.id == last.second }
        canUndo = undoStack.isNotEmpty()
    }

    private suspend fun bakePending() {
        if (!hasPendingAnnotations) return
        val snapshot = annotations.toMap()
        withContext(Dispatchers.IO) { PdfEditor.bake(workFile, snapshot) }
        annotations.clear()
        undoStack.clear()
        canUndo = false
    }

    private suspend fun reload() {
        val s = session ?: return
        s.open()
        cache.evictAll()
        pageAspects = s.pageAspects
        version++
    }

    private fun runEdit(successMessage: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            try {
                block()
                if (successMessage != null) message = successMessage
            } catch (e: Exception) {
                message = "Error: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                busy = false
            }
        }
    }

    private fun pageOp(op: (File) -> Unit) = runEdit {
        bakePending()
        withContext(Dispatchers.IO) { op(workFile) }
        reload()
        dirty = true
    }

    fun rotatePage(index: Int, delta: Int = 90) = pageOp { PdfEditor.rotatePage(it, index, delta) }

    fun deletePage(index: Int) {
        if (pageCount <= 1) {
            message = "El documento necesita al menos una página"
            return
        }
        pageOp { PdfEditor.deletePage(it, index) }
    }

    fun movePage(from: Int, to: Int) {
        if (to !in 0 until pageCount) return
        pageOp { PdfEditor.movePage(it, from, to) }
    }

    fun mergeWith(uri: Uri) = runEdit("PDF unido al final") {
        bakePending()
        withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo leer el PDF")
            input.use { PdfEditor.merge(workFile, it) }
        }
        reload()
        dirty = true
    }

    fun loadFormFields() = runEdit {
        bakePending()
        reload()
        formFields = withContext(Dispatchers.IO) { PdfEditor.readFields(workFile) }
    }

    fun dismissForm() {
        formFields = null
    }

    fun applyFormFields(values: Map<String, String>) = runEdit("Formulario actualizado") {
        formFields = null
        withContext(Dispatchers.IO) { PdfEditor.writeFields(workFile, values) }
        reload()
        dirty = true
    }

    fun saveTo(uri: Uri) = runEdit("PDF guardado") {
        bakePending()
        reload()
        withContext(Dispatchers.IO) {
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("No se pudo escribir")
            out.use { o -> workFile.inputStream().use { it.copyTo(o) } }
        }
        dirty = false
    }

    fun share(onReady: (Intent) -> Unit) = runEdit {
        bakePending()
        reload()
        val shared = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val f = File(dir, suggestedName())
            workFile.copyTo(f, overwrite = true)
            f
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", shared)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        onReady(Intent.createChooser(intent, "Compartir PDF"))
    }

    fun suggestedName(): String {
        val base = fileName.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Documento" }
        val clean = base.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_")
        return if (clean.endsWith("_editado")) "$clean.pdf" else "${clean}_editado.pdf"
    }

    private fun loadRecents() {
        recents.clear()
        val raw = prefs.getString("recents", "") ?: ""
        raw.lines().filter { it.contains('\u0001') }.forEach {
            val parts = it.split('\u0001')
            if (parts.size == 2) recents += RecentFile(parts[0], parts[1])
        }
    }

    private fun addRecent(r: RecentFile) {
        recents.removeAll { it.uri == r.uri }
        recents.add(0, r)
        while (recents.size > 12) recents.removeAt(recents.lastIndex)
        saveRecents()
    }

    fun removeRecent(r: RecentFile) {
        recents.removeAll { it.uri == r.uri }
        saveRecents()
    }

    private fun saveRecents() {
        prefs.edit().putString("recents", recents.joinToString("\n") { "${it.uri}\u0001${it.name}" }).apply()
    }

    fun penColorFor(highlight: Boolean): Color = if (highlight) highlightColor else penColor

    override fun onCleared() {
        super.onCleared()
        val s = session
        session = null
        if (s != null) {
            kotlinx.coroutines.runBlocking { s.close() }
        }
    }
}
