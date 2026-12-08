package com.brayan.aeropdf.pdf

import android.content.Context
import android.graphics.PointF
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.blend.BlendMode
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDChoice
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.io.InputStream

object PdfEditor {

    fun init(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    private inline fun modify(file: File, block: (PDDocument) -> Unit) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        val doc = PDDocument.load(file)
        try {
            doc.isAllSecurityToBeRemoved = true
            block(doc)
            doc.save(tmp)
        } finally {
            doc.close()
        }
        replace(tmp, file)
    }

    private fun replace(tmp: File, target: File) {
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private class PageMapper(page: PDPage) {
        private val box = page.cropBox
        private val rotation = ((page.rotation % 360) + 360) % 360
        private val x0 = box.lowerLeftX
        private val y0 = box.lowerLeftY
        private val w = box.width
        private val h = box.height
        val displayWidth: Float = if (rotation == 90 || rotation == 270) h else w

        fun map(u: Float, v: Float): PointF = when (rotation) {
            90 -> PointF(x0 + v * w, y0 + u * h)
            180 -> PointF(x0 + (1f - u) * w, y0 + v * h)
            270 -> PointF(x0 + (1f - v) * w, y0 + (1f - u) * h)
            else -> PointF(x0 + u * w, y0 + (1f - v) * h)
        }
    }

    fun bake(file: File, annotations: Map<Int, List<Annot>>) {
        if (annotations.values.all { it.isEmpty() }) return
        modify(file) { doc ->
            for ((index, list) in annotations) {
                if (list.isEmpty() || index !in 0 until doc.numberOfPages) continue
                val page = doc.getPage(index)
                val mapper = PageMapper(page)
                val cs = PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true)
                try {
                    for (a in list) {
                        when (a) {
                            is InkAnnot -> drawInk(cs, mapper, a)
                            is StampAnnot -> drawStamp(doc, cs, mapper, a)
                        }
                    }
                } finally {
                    cs.close()
                }
            }
        }
    }

    private fun drawInk(cs: PDPageContentStream, mapper: PageMapper, a: InkAnnot) {
        if (a.points.isEmpty()) return
        cs.saveGraphicsState()
        val gs = PDExtendedGraphicsState()
        if (a.highlight) {
            gs.strokingAlphaConstant = 0.45f
            gs.blendMode = BlendMode.MULTIPLY
        } else {
            gs.strokingAlphaConstant = 1f
        }
        cs.setGraphicsStateParameters(gs)
        cs.setStrokingColor(a.color.red, a.color.green, a.color.blue)
        cs.setLineWidth(a.width * mapper.displayWidth)
        cs.setLineCapStyle(if (a.highlight) 2 else 1)
        cs.setLineJoinStyle(1)
        val first = mapper.map(a.points[0].x, a.points[0].y)
        cs.moveTo(first.x, first.y)
        if (a.points.size == 1) {
            cs.lineTo(first.x + 0.1f, first.y + 0.1f)
        } else {
            for (i in 1 until a.points.size) {
                val p = mapper.map(a.points[i].x, a.points[i].y)
                cs.lineTo(p.x, p.y)
            }
        }
        cs.stroke()
        cs.restoreGraphicsState()
    }

    private fun drawStamp(doc: PDDocument, cs: PDPageContentStream, mapper: PageMapper, a: StampAnnot) {
        val image = LosslessFactory.createFromImage(doc, a.bitmap)
        val origin = mapper.map(a.x, a.y + a.h)
        val right = mapper.map(a.x + a.w, a.y + a.h)
        val up = mapper.map(a.x, a.y)
        val m = Matrix(
            right.x - origin.x, right.y - origin.y,
            up.x - origin.x, up.y - origin.y,
            origin.x, origin.y
        )
        cs.drawImage(image, m)
    }

    fun rotatePage(file: File, index: Int, delta: Int) = modify(file) { doc ->
        val page = doc.getPage(index)
        page.rotation = (((page.rotation + delta) % 360) + 360) % 360
    }

    fun deletePage(file: File, index: Int) = modify(file) { doc ->
        if (doc.numberOfPages > 1) doc.removePage(index)
    }

    fun movePage(file: File, from: Int, to: Int) = modify(file) { doc ->
        val count = doc.numberOfPages
        if (from !in 0 until count || to !in 0 until count || from == to) return@modify
        val pages = (0 until count).map { doc.getPage(it) }.toMutableList()
        pages.forEach { p ->
            p.mediaBox = p.mediaBox
            p.cropBox = p.cropBox
            p.resources = p.resources
            p.rotation = p.rotation
        }
        val moved = pages.removeAt(from)
        pages.add(to, moved)
        for (i in count - 1 downTo 0) doc.removePage(i)
        pages.forEach { doc.addPage(it) }
    }

    fun merge(file: File, other: InputStream) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        val dest = PDDocument.load(file)
        try {
            dest.isAllSecurityToBeRemoved = true
            val src = PDDocument.load(other)
            try {
                PDFMergerUtility().appendDocument(dest, src)
                dest.save(tmp)
            } finally {
                src.close()
            }
        } finally {
            dest.close()
        }
        replace(tmp, file)
    }

    fun readFields(file: File): List<FormFieldInfo> {
        val doc = PDDocument.load(file)
        try {
            val form = doc.documentCatalog.acroForm ?: return emptyList()
            val result = ArrayList<FormFieldInfo>()
            for (field in form.fieldTree) {
                val name = field.fullyQualifiedName ?: continue
                val label = field.alternateFieldName?.takeIf { it.isNotBlank() } ?: field.partialName ?: name
                when (field) {
                    is PDTextField -> result += FormFieldInfo(name, label, FieldType.TEXT, field.valueAsString ?: "")
                    is PDCheckBox -> result += FormFieldInfo(name, label, FieldType.CHECK, field.isChecked.toString())
                    is PDRadioButton -> result += FormFieldInfo(
                        name, label, FieldType.CHOICE, field.value ?: "", field.onValues.toList()
                    )
                    is PDChoice -> result += FormFieldInfo(
                        name, label, FieldType.CHOICE, field.value.firstOrNull() ?: "", field.options
                    )
                    else -> Unit
                }
            }
            return result
        } finally {
            doc.close()
        }
    }

    fun writeFields(file: File, values: Map<String, String>) = modify(file) { doc ->
        val form = doc.documentCatalog.acroForm ?: return@modify
        for ((name, value) in values) {
            val field = form.getField(name) ?: continue
            try {
                when (field) {
                    is PDCheckBox -> if (value == "true") field.check() else field.unCheck()
                    is PDTextField -> field.setValue(value)
                    is PDRadioButton -> if (value.isNotEmpty()) field.setValue(value)
                    is PDChoice -> if (value.isNotEmpty()) field.setValue(value)
                }
            } catch (_: Exception) {
            }
        }
        form.setNeedAppearances(true)
    }
}
