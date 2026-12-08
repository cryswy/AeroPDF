# AeroPDF

Visor, lector y editor de PDF para Android con estilo Frutiger Aero.
Kotlin + Jetpack Compose · PdfRenderer (lectura) · PDFBox-Android (edición).

## Funciones

- **Leer:** desplazamiento vertical, zoom con dos dedos, recientes, abrir desde otras apps («Abrir con AeroPDF»).
- **Anotar:** lápiz y resaltador con colores y grosor, texto con tamaño/color/negrita, deshacer.
- **Firmar:** dibujas la firma y la colocas tocando la página; se puede mover, agrandar, achicar o borrar.
- **Formularios:** detecta campos del PDF (texto, casillas y opciones) y los llena.
- **Páginas:** rotar, eliminar, mover y unir otro PDF al final.
- **Guardar y compartir:** las anotaciones se integran al PDF y se guarda una copia `_editado.pdf`.

## Notas

- Los PDF con contraseña de apertura no se pueden abrir.
- Al guardar, el texto, las firmas y los trazos quedan fijos dentro del PDF.
