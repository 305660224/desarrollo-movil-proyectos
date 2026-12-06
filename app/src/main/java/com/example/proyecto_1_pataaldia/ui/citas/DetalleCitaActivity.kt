package com.example.proyecto_1_pataaldia.ui.citas

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.abrirUbicacionCitaEnMapa
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.estadoDeCita
import com.example.proyecto_1_pataaldia.utils.fechaCitaParaMostrar
import com.example.proyecto_1_pataaldia.utils.horaCitaParaMostrar
import com.google.android.material.snackbar.Snackbar
import java.util.Locale

/** Pantalla de detalle de una cita, con categoría, ubicación GPS, apertura en Google Maps y opciones CRUD. */
class DetalleCitaActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var rootView: View
    private lateinit var tvMotivo: TextView
    private lateinit var tvCategoria: TextView
    private lateinit var tvVeterinaria: TextView
    private lateinit var tvFecha: TextView
    private lateinit var tvHora: TextView
    private lateinit var tvUbicacion: TextView
    private lateinit var btnVerMapaCita: Button
    private lateinit var tvEstado: TextView

    private var citaId: Int = -1
    private var citaActual: Cita? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_cita)
        rootView = findViewById(R.id.detalleCitaRoot)
        rootView.aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        citaId = intent.getIntExtra(Cita.EXTRA_ID, -1)

        tvMotivo = findViewById(R.id.tvDetalleCitaMotivo)
        tvCategoria = findViewById(R.id.tvDetalleCitaCategoria)
        tvVeterinaria = findViewById(R.id.tvDetalleCitaVeterinaria)
        tvFecha = findViewById(R.id.tvDetalleCitaFecha)
        tvHora = findViewById(R.id.tvDetalleCitaHora)
        tvUbicacion = findViewById(R.id.tvDetalleCitaUbicacion)
        btnVerMapaCita = findViewById(R.id.btnVerMapaCita)
        tvEstado = findViewById(R.id.tvDetalleCitaEstado)

        findViewById<Button>(R.id.btnEditarCita).setOnClickListener {
            val intent = Intent(this, EditarCitaActivity::class.java)
            intent.putExtra(Cita.EXTRA_ID, citaId)
            startActivity(intent)
        }
        findViewById<Button>(R.id.btnCancelarCita).setOnClickListener { confirmarCancelacion() }
        findViewById<Button>(R.id.btnRegresarAgenda).setOnClickListener { finish() }
    }

    // Se vuelve a leer de SQLite para reflejar los cambios hechos en la pantalla de edición.
    override fun onResume() {
        super.onResume()
        cargarDetalle()
    }

    /** Consulta la cita por id y muestra motivo, categoría, veterinaria, fecha, hora, GPS y estado. */
    private fun cargarDetalle() {
        val cita = dbHelper.obtenerCitaPorId(citaId)
        if (cita == null) {
            Toast.makeText(this, "No se encontró la cita seleccionada", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        citaActual = cita
        tvMotivo.text = cita.motivo
        tvCategoria.text = cita.categoria
        tvVeterinaria.text = cita.veterinaria
        tvFecha.text = fechaCitaParaMostrar(cita.fechaHora)
        tvHora.text = horaCitaParaMostrar(cita.fechaHora)

        val latitud = cita.latitud
        val longitud = cita.longitud
        if (latitud != null && longitud != null) {
            tvUbicacion.text = String.format(Locale.US, "Latitud: %.6f, Longitud: %.6f", latitud, longitud)
            btnVerMapaCita.visibility = View.VISIBLE
            btnVerMapaCita.setOnClickListener {
                abrirUbicacionCitaEnMapa(this, rootView, latitud, longitud, cita.veterinaria)
            }
        } else {
            tvUbicacion.text = "No registrada"
            btnVerMapaCita.visibility = View.GONE
            btnVerMapaCita.setOnClickListener(null)
        }

        val estado = estadoDeCita(cita.fechaHora)
        tvEstado.text = estado.etiqueta
        tvEstado.setTextColor(estado.color)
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

    /** Borra la cita en SQLite, informa con un Toast/Snackbar y regresa al listado. */
    private fun eliminarCita(cita: Cita) {
        if (dbHelper.eliminarCita(cita.id) > 0) {
            Toast.makeText(this, "Cita cancelada correctamente", Toast.LENGTH_SHORT).show()
            finish() // Regresa a la agenda, que se recarga en onResume().
        } else {
            Snackbar.make(rootView, "No se pudo cancelar la cita", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
