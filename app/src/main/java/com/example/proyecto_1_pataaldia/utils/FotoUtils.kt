package com.example.proyecto_1_pataaldia.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Log
import android.util.LruCache
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.example.proyecto_1_pataaldia.R
import java.io.File

/*
 * Utilidades para mostrar las fotografías de las mascotas.
 *
 * La foto se guarda como un archivo JPG en el almacenamiento interno de la app (filesDir)
 * y en SQLite solo se guarda su ruta (columna foto_uri).
 */

private const val TAG_FOTOS = "FotoUtils"

/**
 * Caché en memoria de las miniaturas ya cargadas (hasta ~8 MB).
 * Así, al hacer scroll en el RecyclerView, la misma foto no se vuelve a leer del disco.
 */
private val cacheMiniaturas = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

/** Convierte la ruta guardada en SQLite en un File (acepta "/data/..." o "file:///data/..."). */
fun archivoDeFoto(ruta: String?): File? {
    if (ruta.isNullOrBlank()) return null
    val archivo = File(ruta.removePrefix("file://"))
    return if (archivo.exists()) archivo else null
}

/**
 * Lee la foto en un tamaño reducido (aprox. [anchoPx] x [altoPx]) para no gastar memoria,
 * y la endereza según la orientación con que se tomó (dato EXIF de la cámara).
 * Devuelve null si el archivo no existe o no se pudo leer.
 */
fun cargarFotoReducida(ruta: String?, anchoPx: Int, altoPx: Int): Bitmap? {
    val archivo = archivoDeFoto(ruta) ?: return null
    val clave = "${archivo.absolutePath}|${archivo.lastModified()}|${anchoPx}x$altoPx"
    cacheMiniaturas.get(clave)?.let { return it }

    return try {
        // 1. Leer solo las dimensiones de la imagen, sin cargarla.
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.absolutePath, opciones)
        if (opciones.outWidth <= 0 || opciones.outHeight <= 0) return null

        // 2. Calcular cuánto reducirla (1 = tamaño real, 2 = la mitad, 4 = la cuarta parte...).
        var reduccion = 1
        while (opciones.outWidth / (reduccion * 2) >= anchoPx &&
            opciones.outHeight / (reduccion * 2) >= altoPx
        ) {
            reduccion *= 2
        }

        // 3. Cargar la imagen ya reducida.
        val bitmap = BitmapFactory.decodeFile(
            archivo.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = reduccion }
        ) ?: return null

        // 4. Enderezarla según la orientación de la cámara.
        val enderezada = rotarSegunExif(bitmap, archivo)
        cacheMiniaturas.put(clave, enderezada)
        enderezada
    } catch (e: Exception) {
        Log.e(TAG_FOTOS, "No se pudo cargar la foto $ruta", e)
        null
    }
}

/** Gira el bitmap si la cámara guardó la foto "acostada" (orientación indicada en el EXIF). */
private fun rotarSegunExif(bitmap: Bitmap, archivo: File): Bitmap {
    val grados = try {
        when (ExifInterface(archivo.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
        )) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } catch (e: Exception) {
        0f
    }
    if (grados == 0f) return bitmap

    val matriz = Matrix().apply { postRotate(grados) }
    val rotada = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
    if (rotada != bitmap) bitmap.recycle()
    return rotada
}

/** Borra de la caché las miniaturas de esa foto (por ejemplo, al reemplazarla o eliminarla). */
fun olvidarFotoEnCache(ruta: String?) {
    if (ruta.isNullOrBlank()) return
    val prefijo = "${File(ruta.removePrefix("file://")).absolutePath}|"
    cacheMiniaturas.snapshot().keys
        .filter { it.startsWith(prefijo) }
        .forEach { cacheMiniaturas.remove(it) }
}

/**
 * Muestra la foto de la mascota en este ImageView.
 * - Con foto: la recorta para llenar el espacio (scaleType = centerCrop).
 * - Sin foto (o si el archivo ya no existe): muestra el ícono de la huella como imagen por defecto.
 *
 * @param ruta ruta de la foto guardada en SQLite (puede ser null).
 * @param tamanoPx tamaño aproximado en pantalla, para cargar la foto reducida.
 * @param paddingIconoPx margen interno del ícono por defecto, para que no se vea pegado al borde.
 */
fun ImageView.mostrarFotoMascota(ruta: String?, tamanoPx: Int, paddingIconoPx: Int = tamanoPx / 5) {
    val foto = cargarFotoReducida(ruta, tamanoPx, tamanoPx)
    if (foto != null) {
        setPadding(0, 0, 0, 0)
        scaleType = ImageView.ScaleType.CENTER_CROP
        setImageBitmap(foto)
    } else {
        setPadding(paddingIconoPx, paddingIconoPx, paddingIconoPx, paddingIconoPx)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_paw))
    }
}
