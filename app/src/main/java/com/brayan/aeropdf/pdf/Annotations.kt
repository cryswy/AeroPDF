package com.brayan.aeropdf.pdf

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

sealed class Annot {
    abstract val id: Long
}

data class InkAnnot(
    override val id: Long,
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val highlight: Boolean
) : Annot()

data class StampAnnot(
    override val id: Long,
    val bitmap: Bitmap,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
) : Annot()

enum class FieldType { TEXT, CHECK, CHOICE }

data class FormFieldInfo(
    val name: String,
    val label: String,
    val type: FieldType,
    val value: String,
    val options: List<String> = emptyList()
)
