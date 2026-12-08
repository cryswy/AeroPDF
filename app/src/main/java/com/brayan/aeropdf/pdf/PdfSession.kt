package com.brayan.aeropdf.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors

class PdfSession(val file: File) {

    private val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private var descriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null

    var pageAspects: List<Float> = emptyList()
        private set

    suspend fun open() = withContext(dispatcher) {
        closeInternal()
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val r = PdfRenderer(pfd)
        descriptor = pfd
        renderer = r
        val aspects = ArrayList<Float>(r.pageCount)
        for (i in 0 until r.pageCount) {
            val page = r.openPage(i)
            try {
                aspects += page.height.toFloat() / page.width.toFloat()
            } finally {
                page.close()
            }
        }
        pageAspects = aspects
    }

    suspend fun render(index: Int, widthPx: Int): Bitmap? = withContext(dispatcher) {
        val r = renderer ?: return@withContext null
        if (index !in 0 until r.pageCount || widthPx <= 0) return@withContext null
        val page = r.openPage(index)
        try {
            val height = (widthPx.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(widthPx, height, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bmp
        } finally {
            page.close()
        }
    }

    suspend fun close() {
        withContext(dispatcher) { closeInternal() }
        dispatcher.close()
    }

    private fun closeInternal() {
        try {
            renderer?.close()
        } catch (_: Exception) {
        }
        try {
            descriptor?.close()
        } catch (_: Exception) {
        }
        renderer = null
        descriptor = null
    }
}
