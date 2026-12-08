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

## Compilar en Android Studio

1. Abre la carpeta `AeroPDF` con **File → Open**.
2. Espera a que sincronice Gradle (necesita internet la primera vez).
3. Conecta tu celular con depuración USB y pulsa **Run ▶**.
4. Para el APK: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

## Compilar el APK con GitHub (sin Android Studio)

1. Crea un repositorio en GitHub y sube esta carpeta completa.
2. Entra a la pestaña **Actions**: el flujo «Compilar APK» corre solo.
3. Al terminar, descarga el artefacto **AeroPDF-apk** y pasa el `.apk` a tu celular.

El APK sale firmado con la clave de depuración, así que se instala directo (activa «Instalar apps desconocidas»).

## Notas

- Los PDF con contraseña de apertura no se pueden abrir.
- Al guardar, el texto, las firmas y los trazos quedan fijos dentro del PDF.
