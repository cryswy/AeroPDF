package com.brayan.aeropdf.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brayan.aeropdf.PdfViewModel
import com.brayan.aeropdf.ui.components.ConfirmDialog
import com.brayan.aeropdf.ui.components.GlassPanel
import com.brayan.aeropdf.ui.components.GlossyButton
import com.brayan.aeropdf.ui.components.GlossyOrb
import com.brayan.aeropdf.ui.theme.Aero

@Composable
fun PagesScreen(vm: PdfViewModel, onBack: () -> Unit, onMerge: () -> Unit) {
    var toDelete by remember { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize()) {
        GlassPanel(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlossyOrb(Icons.AutoMirrored.Filled.ArrowBack, onBack, size = 40.dp, color = Aero.SkyDeep)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Organizar páginas", color = Aero.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("${vm.pageCount} páginas", color = Aero.DeepBlue, fontSize = 12.sp)
                }
                GlossyButton("Unir PDF", onMerge, icon = Icons.Filled.Add, color = Aero.Lime, height = 42.dp)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(count = vm.pageCount, key = { "${vm.version}-$it" }) { index ->
                PageCard(
                    vm = vm,
                    index = index,
                    onRotate = { vm.rotatePage(index) },
                    onDelete = { toDelete = index },
                    onLeft = { vm.movePage(index, index - 1) },
                    onRight = { vm.movePage(index, index + 1) }
                )
            }
        }
    }

    toDelete?.let { idx ->
        ConfirmDialog(
            title = "Eliminar página",
            text = "¿Eliminar la página ${idx + 1}? Podrás descartar el cambio si sales sin guardar.",
            confirmText = "Eliminar",
            onConfirm = {
                toDelete = null
                vm.deletePage(idx)
            },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
private fun PageCard(
    vm: PdfViewModel,
    index: Int,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit
) {
    val aspect = vm.pageAspects.getOrElse(index) { 1.414f }
    var bitmap by remember(index, vm.version) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(index, vm.version) {
        bitmap = vm.render(index, 360)
    }
    GlassPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f / aspect)
                    .shadow(4.dp, RoundedCornerShape(4.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(bmp.asImageBitmap(), "Página ${index + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                } else {
                    CircularProgressIndicator(color = Aero.Aqua, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Página ${index + 1}", color = Aero.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GlossyOrb(Icons.AutoMirrored.Filled.ArrowBack, onLeft, size = 30.dp, color = Aero.SkyDeep, enabled = index > 0)
                GlossyOrb(Icons.Filled.Rotate90DegreesCw, onRotate, size = 30.dp, color = Aero.Aqua)
                GlossyOrb(Icons.Filled.Delete, onDelete, size = 30.dp, color = Aero.Danger, enabled = vm.pageCount > 1)
                GlossyOrb(Icons.AutoMirrored.Filled.ArrowForward, onRight, size = 30.dp, color = Aero.SkyDeep, enabled = index < vm.pageCount - 1)
            }
        }
    }
}
