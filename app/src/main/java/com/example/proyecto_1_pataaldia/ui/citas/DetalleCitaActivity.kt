package com.example.proyecto_1_pataaldia.ui.citas

import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.coordenadasParaMostrar
import com.example.proyecto_1_pataaldia.utils.estadoDeCita
import com.example.proyecto_1_pataaldia.utils.fechaCitaParaMostrar
import com.example.proyecto_1_pataaldia.utils.horaCitaParaMostrar
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar

/** Pantalla de detalle de una cita, con opciones para editarla, cancelarla y regresar a la agenda. */
class DetalleCitaActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var tvMotivo: TextView
    private lateinit var tvVeterinaria: TextView
    private lateinit var tvFecha: TextView
    private lateinit var tvHora: TextView
    private lateinit var tvEstado: TextView
    private lateinit var tvCategoria: TextView
    private lateinit var tvCoordenadas: TextView
    private lateinit var btnVerUbicacion: Button

    private var citaId: Int = -1
    private var citaActual: Cita? = null

    /** Edición: al volver trae un mensaje de éxito para mostrar en un Snackbar. */
    private val lanzadorEditar = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        resultado.data?.getStringExtra(Cita.EXTRA_MENSAJE)?.let {
            Snackbar.make(findViewById(R.id.detalleCitaRoot), it, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_cita)
        findViewById<View>(R.id.detalleCitaRoot).aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        citaId = intent.getIntExtra(Cita.EXTRA_ID, -1)

        tvMotivo = findViewById(R.id.tvDetalleCitaMotivo)
        tvVeterinaria = findViewById(R.id.tvDetalleCitaVeterinaria)
        tvFecha = findViewById(R.id.tvDetalleCitaFecha)
        tvHora = findViewById(R.id.tvDetalleCitaHora)
        tvEstado = findViewById(R.id.tvDetalleCitaEstado)
        tvCategoria = findViewById(R.id.tvDetalleCitaCategoria)
        tvCoordenadas = findViewById(R.id.tvDetalleCitaCoordenadas)
        btnVerUbicacion = findViewById(R.id.btnVerUbicacion)

        findViewById<Button>(R.id.btnEditarCita).setOnClickListener {
            val intent = Intent(this, EditarCitaActivity::class.java)
            intent.putExtra(Cita.EXTRA_ID, citaId)
            lanzadorEditar.launch(intent)
        }
        btnVerUbicacion.setOnClickListener { verUbicacionEnMapa() }
        findViewById<Button>(R.id.btnCancelarCita).setOnClickListener { confirmarCancelacion() }
        findViewById<Button>(R.id.btnRegresarAgenda).setOnClickListener { finish() }
    }

    // Se vuelve a leer de SQLite para reflejar los cambios hechos en la pantalla de edición.
    override fun onResume() {
        super.onResume()
        cargarDetalle()
    }

    /** Consulta la cita por id y muestra motivo, fecha, hora, veterinaria y estado. */
    private fun cargarDetalle() {
        val cita = dbHelper.obtenerCitaPorId(citaId)
        if (cita == null) {
            Toast.makeText(this, "No se encontró la cita seleccionada", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        citaActual = cita
        tvMotivo.text = cita.motivo
        tvVeterinaria.text = cita.veterinaria
        tvFecha.text = fechaCitaParaMostrar(cita.fechaHora)
        tvHora.text = horaCitaParaMostrar(cita.fechaHora)

        val estado = estadoDeCita(cita.fechaHora)
        tvEstado.text = estado.etiqueta
        tvEstado.setTextColor(estado.color)

        tvCategoria.text = cita.categoria
        // Coordenadas guardadas en SQLite (obtenidas con el GPS al agendar o editar la cita).
        tvCoordenadas.text = coordenadasParaMostrar(cita.latitud, cita.longitud)
        btnVerUbicacion.isEnabled = cita.tieneUbicacion
    }

    /** Abre la ubicación guardada de la clínica en una app de mapas (si hay una instalada). */
    private fun verUbicacionEnMapa() {
        val cita = citaActual ?: return
        val lat = cita.latitud
        val lon = cita.longitud
        if (lat == null || lon == null) {
            Snackbar.make(findViewById(R.id.detalleCitaRoot), "Esta cita no tiene ubicación guardada", Snackbar.LENGTH_LONG).show()
            return
        }
        val uri = Uri.parse(
            String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)", lat, lon, lat, lon, Uri.encode(cita.veterinaria))
        )
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(
                findViewById(R.id.detalleCitaRoot),
                "No hay una app de mapas instalada. Coordenadas: " +
                    String.format(Locale.US, "%.6f, %.6f", lat, lon),
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    /** Muestra el AlertDialog de confirmación antes de eliminar la cita. */
    private fun confirmarCancelacion() {
        val cita = citaActual ?: return
        AlertDialog.Builder(this)
            .setTitle("Cancelar cita")
            .setMessage(
                "¿Seguro que deseas cancelar la cita \"${cita.motivo}\" del " +
                    "${fechaCitaParaMostrar(cita.fechaHora)} a las ${horaCitaParaMostrar(cita.fechaHora)}? " +
                    "Se eliminará de la agenda."
            )
            .setPositiveButton("Sí, cancelar") { _, _ -> eliminarCita(cita) }
            .setNegativeButton("No", null)
            .show()
    }

    /** Borra la cita en SQLite, informa con un Toast y regresa al listado. */
    private fun eliminarCita(cita: Cita) {
        if (dbHelper.eliminarCita(cita.id) > 0) {
            // La agenda muestra el Snackbar con este mensaje al recibir el resultado.
            setResult(Activity.RESULT_OK, Intent().putExtra(Cita.EXTRA_MENSAJE, "Cita cancelada correctamente"))
            finish() // Regresa a la agenda, que se recarga en onResume().
        } else {
            Snackbar.make(findViewById(R.id.detalleCitaRoot), "No se pudo cancelar la cita", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
