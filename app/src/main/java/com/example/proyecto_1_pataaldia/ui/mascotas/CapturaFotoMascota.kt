package com.example.proyecto_1_pataaldia.ui.mascotas

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.utils.borrarFotoMascota
import com.example.proyecto_1_pataaldia.utils.crearArchivoFotoMascota
import com.example.proyecto_1_pataaldia.utils.mostrarFotoMascota
import com.example.proyecto_1_pataaldia.utils.procesarFotoCapturada
import com.google.android.material.snackbar.Snackbar
import java.io.File

/**
 * Hardware 1 — Cámara.
 * Maneja la foto de la mascota en los formularios de Agregar y Editar:
 *
 * 1. Pide el permiso de CÁMARA en tiempo de ejecución (y explica qué hacer si se niega).
 * 2. Abre la cámara del dispositivo y guarda la foto en el almacenamiento interno (filesDir).
 * 3. Muestra la foto en el formulario (o el ícono por defecto si no hay foto).
 * 4. Lleva el control de qué archivo se debe borrar, para no dejar fotos "huérfanas":
 *    - si el usuario cancela el formulario, se borra la foto nueva que no se guardó;
 *    - si guarda con una foto distinta (o sin foto), se borra la foto anterior.
 *
 * Se debe crear como propiedad de la Activity (antes de onCreate), porque registra
 * los "launchers" de permisos y de cámara con registerForActivityResult.
 */
class CapturaFotoMascota(private val activity: AppCompatActivity) {

    private lateinit var ivFoto: ImageView
    private lateinit var btnTomarFoto: Button
    private lateinit var btnQuitarFoto: Button
    private lateinit var vistaRaiz: View
    private var vinculada = false

    /** Foto que la mascota ya tenía guardada en SQLite (solo en Editar; en Agregar es null). */
    private var rutaOriginal: String? = null

    /** Foto que se muestra en el formulario y que se guardará en la base de datos. */
    var rutaActual: String? = null
        private set

    /** Archivo que la cámara está llenando en este momento (se espera su resultado). */
    private var rutaEnCaptura: String? = null

    /** true cuando el formulario ya se guardó en SQLite (entonces no se borra nada al salir). */
    private var guardado = false

    // 1. Respuesta al pedir el permiso de cámara.
    private val pedirPermisoCamara =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
            if (concedido) abrirCamara() else avisarPermisoDenegado()
        }

    // 2. Respuesta de la app de cámara: true si se tomó la foto.
    private val tomarFoto =
        activity.registerForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
            recibirFoto(exito)
        }

    /**
     * Conecta el controlador con las vistas del formulario. Se llama en onCreate.
     *
     * @param fotoGuardada ruta de la foto que ya tiene la mascota (Editar) o null (Agregar).
     * @param estadoGuardado el Bundle de onCreate, para recuperar la foto si la pantalla se recreó
     *   (por ejemplo, al girar el teléfono o si Android cerró la app mientras la cámara estaba abierta).
     */
    fun vincular(
        ivFoto: ImageView,
        btnTomarFoto: Button,
        btnQuitarFoto: Button,
        vistaRaiz: View,
        fotoGuardada: String?,
        estadoGuardado: Bundle?
    ) {
        this.ivFoto = ivFoto
        this.btnTomarFoto = btnTomarFoto
        this.btnQuitarFoto = btnQuitarFoto
        this.vistaRaiz = vistaRaiz
        vinculada = true

        rutaOriginal = fotoGuardada
        rutaActual = fotoGuardada
        if (estadoGuardado != null && estadoGuardado.containsKey(CLAVE_RUTA_ACTUAL)) {
            rutaActual = estadoGuardado.getString(CLAVE_RUTA_ACTUAL)
            rutaEnCaptura = estadoGuardado.getString(CLAVE_RUTA_EN_CAPTURA)
        }

        btnTomarFoto.setOnClickListener { solicitarFoto() }
        ivFoto.setOnClickListener { solicitarFoto() }
        btnQuitarFoto.setOnClickListener { quitarFoto() }
        mostrarFoto()
    }

    /** Guarda qué foto se está usando, para no perderla si la pantalla se recrea. Llamar en onSaveInstanceState. */
    fun guardarEstado(outState: Bundle) {
        if (!vinculada) return
        outState.putString(CLAVE_RUTA_ACTUAL, rutaActual)
        outState.putString(CLAVE_RUTA_EN_CAPTURA, rutaEnCaptura)
    }

    /** Llamar después de guardar la mascota en SQLite con éxito: borra la foto anterior si se cambió o se quitó. */
    fun confirmarGuardado() {
        if (rutaOriginal != null && rutaOriginal != rutaActual) {
            borrarFotoMascota(rutaOriginal)
        }
        rutaOriginal = rutaActual
        guardado = true
    }

    /**
     * Llamar en onDestroy: si el usuario salió SIN guardar, borra la foto nueva
     * (la anterior se conserva porque sigue registrada en la base de datos).
     */
    fun descartarSiNoSeGuardo() {
        if (!vinculada || guardado || !activity.isFinishing) return
        if (rutaActual != null && rutaActual != rutaOriginal) borrarFotoMascota(rutaActual)
        rutaEnCaptura?.let { borrarFotoMascota(it) }
    }

    // ---------------------------------------------------------------------------------------------
    // Permiso de cámara
    // ---------------------------------------------------------------------------------------------

    /** Revisa el permiso: si ya está concedido abre la cámara; si no, lo pide (explicando el motivo si hace falta). */
    private fun solicitarFoto() {
        val permisoConcedido = ContextCompat.checkSelfPermission(
            activity, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        when {
            permisoConcedido -> abrirCamara()

            // El usuario ya lo negó una vez: se le explica para qué se usa antes de volver a pedirlo.
            activity.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                AlertDialog.Builder(activity)
                    .setTitle("Permiso de cámara")
                    .setMessage("PataAlDía usa la cámara solo para tomar la foto de tu mascota. La foto se guarda en tu teléfono.")
                    .setPositiveButton("Permitir") { _, _ ->
                        pedirPermisoCamara.launch(Manifest.permission.CAMERA)
                    }
                    .setNegativeButton("Ahora no", null)
                    .show()
            }

            else -> pedirPermisoCamara.launch(Manifest.permission.CAMERA)
        }
    }

    /** El usuario negó el permiso: se avisa, y si eligió "No volver a preguntar" se ofrece abrir Ajustes. */
    private fun avisarPermisoDenegado() {
        val bloqueadoPermanentemente =
            !activity.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)

        if (bloqueadoPermanentemente) {
            Snackbar.make(
                vistaRaiz,
                "El permiso de cámara está bloqueado. Actívalo en Ajustes para tomar la foto.",
                Snackbar.LENGTH_LONG
            ).setAction("Ajustes") { abrirAjustesDeLaApp() }.show()
        } else {
            Snackbar.make(
                vistaRaiz,
                "Permiso de cámara denegado. Puedes guardar la mascota sin foto.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    private fun abrirAjustesDeLaApp() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", activity.packageName, null)
        )
        activity.startActivity(intent)
    }

    // ---------------------------------------------------------------------------------------------
    // Cámara y archivo de la foto
    // ---------------------------------------------------------------------------------------------

    /**
     * Crea el archivo en filesDir/fotos_mascotas y abre la cámara para que guarde la foto ahí.
     * La cámara es otra app, así que se le comparte el archivo mediante un FileProvider (content://).
     */
    private fun abrirCamara() {
        val archivo = crearArchivoFotoMascota(activity.filesDir)
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", archivo)
        rutaEnCaptura = archivo.absolutePath

        try {
            tomarFoto.launch(uri)
        } catch (e: ActivityNotFoundException) {
            rutaEnCaptura = null
            archivo.delete()
            Snackbar.make(vistaRaiz, "No se encontró una app de cámara en este dispositivo.", Snackbar.LENGTH_LONG).show()
        }
    }

    /** Resultado de la cámara: si hay foto, se prepara y se muestra; si se canceló, se borra el archivo vacío. */
    private fun recibirFoto(exito: Boolean) {
        val ruta = rutaEnCaptura ?: return
        rutaEnCaptura = null
        val archivo = File(ruta)

        if (!exito) {
            archivo.delete() // Se canceló la cámara: el archivo quedó vacío.
            return
        }

        if (!procesarFotoCapturada(archivo)) {
            archivo.delete()
            Snackbar.make(vistaRaiz, "No se pudo guardar la foto. Intenta de nuevo.", Snackbar.LENGTH_LONG).show()
            return
        }

        // Si ya se había tomado otra foto nueva en este formulario, esa se reemplaza y se borra.
        if (rutaActual != null && rutaActual != rutaOriginal) borrarFotoMascota(rutaActual)
        rutaActual = ruta
        mostrarFoto()
        Snackbar.make(vistaRaiz, "Foto lista. Se guardará junto con la mascota.", Snackbar.LENGTH_SHORT).show()
    }

    /** Quita la foto del formulario (si era una foto nueva sin guardar, también se borra el archivo). */
    private fun quitarFoto() {
        if (rutaActual != null && rutaActual != rutaOriginal) borrarFotoMascota(rutaActual)
        rutaActual = null
        mostrarFoto()
    }

    /** Muestra la foto actual (centerCrop) o el ícono por defecto, y ajusta los botones. */
    private fun mostrarFoto() {
        val tamanoPx = activity.resources.getDimensionPixelSize(R.dimen.mascota_foto_formulario)
        ivFoto.mostrarFotoMascota(rutaActual, tamanoPx)
        val tieneFoto = !rutaActual.isNullOrBlank()
        ivFoto.contentDescription = if (tieneFoto) "Foto de la mascota. Toca para cambiarla" else "Sin foto. Toca para tomar una"
        btnTomarFoto.text = if (tieneFoto) "Cambiar foto" else "Tomar foto"
        btnQuitarFoto.visibility = if (tieneFoto) View.VISIBLE else View.GONE
    }

    private companion object {
        const val CLAVE_RUTA_ACTUAL = "foto_mascota_ruta_actual"
        const val CLAVE_RUTA_EN_CAPTURA = "foto_mascota_ruta_en_captura"
    }
}
