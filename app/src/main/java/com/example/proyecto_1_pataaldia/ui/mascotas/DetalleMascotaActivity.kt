package com.example.proyecto_1_pataaldia.ui.mascotas

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.EXTRA_MENSAJE_MASCOTA
import com.example.proyecto_1_pataaldia.utils.borrarFotoMascota
import com.example.proyecto_1_pataaldia.utils.formatearPesoMascota
import com.example.proyecto_1_pataaldia.utils.mostrarFotoMascota
import com.example.proyecto_1_pataaldia.utils.mostrarMensajePendiente
import com.google.android.material.snackbar.Snackbar

/**
 * Pantalla de Detalle de una Mascota.
 * Recibe el ID de la mascota por Intent, consulta sus datos en SQLite y los presenta en TextViews.
 * Permite navegar a EditarMascotaActivity, eliminar el registro con AlertDialog de confirmación,
 * o regresar al listado principal.
 */
class DetalleMascotaActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var vistaRaiz: View
    private lateinit var ivDetalleFoto: ImageView
    private lateinit var tvDetalleId: TextView
    private lateinit var tvDetalleNombre: TextView
    private lateinit var tvDetalleEspecie: TextView
    private lateinit var tvDetalleEdad: TextView
    private lateinit var tvDetallePeso: TextView
    private lateinit var tvDetalleNotas: TextView
    private lateinit var btnEditarMascota: Button
    private lateinit var btnEliminarMascota: Button
    private lateinit var btnRegresarListado: Button

    private var mascotaId: Int = -1
    private var mascotaActual: Mascota? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_mascota)
        vistaRaiz = findViewById(R.id.detalleMascotaRoot)
        vistaRaiz.aplicarInsetsSistema()

        // Inicialización de base de datos y vistas
        dbHelper = DatabaseHelper(this)
        ivDetalleFoto = findViewById(R.id.ivDetalleFoto)
        tvDetalleId = findViewById(R.id.tvDetalleId)
        tvDetalleNombre = findViewById(R.id.tvDetalleNombre)
        tvDetalleEspecie = findViewById(R.id.tvDetalleEspecie)
        tvDetalleEdad = findViewById(R.id.tvDetalleEdad)
        tvDetallePeso = findViewById(R.id.tvDetallePeso)
        tvDetalleNotas = findViewById(R.id.tvDetalleNotas)
        btnEditarMascota = findViewById(R.id.btnEditarMascota)
        btnEliminarMascota = findViewById(R.id.btnEliminarMascota)
        btnRegresarListado = findViewById(R.id.btnRegresarListado)

        // Recepción del ID enviado mediante el Intent
        mascotaId = intent.getIntExtra(Mascota.EXTRA_ID, -1)
        if (mascotaId == -1) {
            Toast.makeText(this, "Error: No se recibió un ID de mascota válido.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Botón Editar: abre EditarMascotaActivity pasando el ID actual
        btnEditarMascota.setOnClickListener {
            val intentEditar = Intent(this, EditarMascotaActivity::class.java).apply {
                putExtra(Mascota.EXTRA_ID, mascotaId)
            }
            startActivity(intentEditar)
        }

        // Botón Eliminar: muestra un AlertDialog obligatorio antes de borrar físicamente en SQLite
        btnEliminarMascota.setOnClickListener {
            mostrarDialogoConfirmacionEliminar()
        }

        // Botón explícito para regresar al listado
        btnRegresarListado.setOnClickListener {
            finish()
        }

        // Carga inicial de datos
        cargarDetalleMascota()

        // Mensaje de confirmación (solo la primera vez, no al girar la pantalla).
        if (savedInstanceState == null) mostrarMensajePendiente(vistaRaiz)
    }

    /**
     * Se llama cuando EditarMascotaActivity regresa a este detalle (que ya estaba abierto)
     * con el mensaje "Cambios guardados": se muestra en un Snackbar.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        mostrarMensajePendiente(vistaRaiz)
    }

    /**
     * Al regresar desde EditarMascotaActivity se recargan los datos actualizados desde SQLite.
     */
    override fun onResume() {
        super.onResume()
        if (mascotaId != -1) {
            cargarDetalleMascota()
        }
    }

    /**
     * Consulta la mascota por su ID en SQLite y rellena los TextView correspondientes.
     */
    private fun cargarDetalleMascota() {
        mascotaActual = dbHelper.obtenerMascotaPorId(mascotaId)
        val mascota = mascotaActual

        if (mascota == null) {
            Toast.makeText(this, "El registro de la mascota ya no existe.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Foto (se carga al ancho de la pantalla) o ícono de huella si no tiene.
        ivDetalleFoto.mostrarFotoMascota(
            mascota.fotoUri,
            tamanoPx = resources.displayMetrics.widthPixels,
            paddingIconoPx = resources.getDimensionPixelSize(R.dimen.mascota_foto_detalle) / 4
        )
        ivDetalleFoto.contentDescription =
            if (mascota.tieneFoto) "Foto de ${mascota.nombre}" else "${mascota.nombre} no tiene foto"

        tvDetalleId.text = "#${mascota.id}"
        tvDetalleNombre.text = mascota.nombre
        tvDetalleEspecie.text = mascota.especie
        tvDetalleEdad.text = "${mascota.edad} años"
        val peso = formatearPesoMascota(mascota.peso)
        tvDetallePeso.text = if (peso.isEmpty()) "No registrado" else "$peso kg"
        tvDetalleNotas.text = if (mascota.notas.isNotBlank()) mascota.notas else "Sin notas registradas."
    }

    /**
     * Lanza un AlertDialog de confirmación para prevenir eliminaciones accidentales.
     * Si el usuario acepta, elimina el registro y su foto, y regresa al listado con un Snackbar de confirmación.
     */
    private fun mostrarDialogoConfirmacionEliminar() {
        val nombreMostrar = mascotaActual?.nombre ?: "esta mascota"

        AlertDialog.Builder(this)
            .setTitle("Confirmar Eliminación")
            .setMessage("¿Estás seguro de que deseas eliminar permanentemente el expediente de \"$nombreMostrar\"? Esta acción no se puede deshacer.")
            .setPositiveButton("Sí, Eliminar") { _, _ ->
                // Inmovilizar botones durante el cierre para evitar dobles clics
                btnEliminarMascota.isEnabled = false
                btnEditarMascota.isEnabled = false

                val filasEliminadas = dbHelper.eliminarMascota(mascotaId)
                if (filasEliminadas > 0) {
                    // También se borra la foto del almacenamiento interno para no dejar archivos sin usar.
                    borrarFotoMascota(mascotaActual?.fotoUri)
                    volverAlListado("Mascota «${nombreMostrar}» eliminada correctamente.")
                } else {
                    btnEliminarMascota.isEnabled = true
                    btnEditarMascota.isEnabled = true
                    Snackbar.make(vistaRaiz, "No se pudo eliminar la mascota. Intenta de nuevo.", Snackbar.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    /** Regresa al listado (cerrando este detalle) y le envía el mensaje para el Snackbar. */
    private fun volverAlListado(mensaje: String) {
        val intent = Intent(this, MascotasActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        intent.putExtra(EXTRA_MENSAJE_MASCOTA, mensaje)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
