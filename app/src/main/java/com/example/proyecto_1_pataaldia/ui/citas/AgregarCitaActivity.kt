package com.example.proyecto_1_pataaldia.ui.citas

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.buscarVeterinariasCercanas
import com.example.proyecto_1_pataaldia.utils.citaYaPaso
import com.example.proyecto_1_pataaldia.utils.configurarSelectorCategoriaCita
import com.example.proyecto_1_pataaldia.utils.configurarSelectorFechaCita
import com.example.proyecto_1_pataaldia.utils.configurarSelectorHoraCita
import com.example.proyecto_1_pataaldia.utils.formatearCoordenadasCita
import com.example.proyecto_1_pataaldia.utils.limpiarErrorAlEscribir
import com.example.proyecto_1_pataaldia.utils.mostrarHorarioOcupado
import com.example.proyecto_1_pataaldia.utils.obtenerUbicacionGpsActual
import com.example.proyecto_1_pataaldia.utils.sugerirHorarioLibre
import com.example.proyecto_1_pataaldia.utils.unirFechaHoraCita
import com.example.proyecto_1_pataaldia.utils.validarCamposCita
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/** Formulario para agendar una nueva cita veterinaria con categoría y ubicación GPS opcional. */
class AgregarCitaActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var rootView: View
    private lateinit var tilMotivo: TextInputLayout
    private lateinit var tilCategoria: TextInputLayout
    private lateinit var tilVeterinaria: TextInputLayout
    private lateinit var tilFecha: TextInputLayout
    private lateinit var tilHora: TextInputLayout
    private lateinit var etMotivo: TextInputEditText
    private lateinit var actvCategoria: AutoCompleteTextView
    private lateinit var etVeterinaria: TextInputEditText
    private lateinit var etFecha: TextInputEditText
    private lateinit var etHora: TextInputEditText
    private lateinit var tvCoordenadas: TextView

    private var latitudActual: Double? = null
    private var longitudActual: Double? = null
    private var cancelarSolicitudGps: (() -> Unit)? = null

    private val solicitarPermisosUbicacion =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permisos ->
            val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (concedido) {
                obtenerUbicacionGps()
            } else {
                Snackbar.make(
                    rootView,
                    "Permiso de ubicación denegado. Puedes guardar la cita sin coordenadas GPS.",
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agregar_cita)
        rootView = findViewById(R.id.agregarCitaRoot)
        rootView.aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)

        tilMotivo = findViewById(R.id.tilMotivoCita)
        tilCategoria = findViewById(R.id.tilCategoriaCita)
        tilVeterinaria = findViewById(R.id.tilVeterinariaCita)
        tilFecha = findViewById(R.id.tilFechaCita)
        tilHora = findViewById(R.id.tilHoraCita)
        etMotivo = findViewById(R.id.etMotivoCita)
        actvCategoria = findViewById(R.id.actvCategoriaCita)
        etVeterinaria = findViewById(R.id.etVeterinariaCita)
        etFecha = findViewById(R.id.etFechaCita)
        etHora = findViewById(R.id.etHoraCita)
        tvCoordenadas = findViewById(R.id.tvCoordenadasCita)

        actvCategoria.configurarSelectorCategoriaCita("Control")
        tvCoordenadas.text = formatearCoordenadasCita(latitudActual, longitudActual)

        etFecha.configurarSelectorFechaCita()
        etHora.configurarSelectorHoraCita()
        tilMotivo.limpiarErrorAlEscribir()
        tilCategoria.limpiarErrorAlEscribir()
        tilVeterinaria.limpiarErrorAlEscribir()
        tilFecha.limpiarErrorAlEscribir()
        tilHora.limpiarErrorAlEscribir()

        findViewById<Button>(R.id.btnObtenerGpsCita).setOnClickListener { verificarPermisosYObtenerGps() }
        findViewById<Button>(R.id.btnGuardarCita).setOnClickListener { guardarCita() }
        findViewById<Button>(R.id.btnCancelarAgregarCita).setOnClickListener { finish() }
    }

    /** Verifica permisos de ubicación en tiempo de ejecución y dispara la lectura de GPS. */
    private fun verificarPermisosYObtenerGps() {
        val permisoFino = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val permisoAproximado = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (permisoFino || permisoAproximado) {
            obtenerUbicacionGps()
        } else {
            solicitarPermisosUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    /** Obtiene la ubicación GPS real del dispositivo y busca veterinarias cercanas para seleccionar la clínica. */
    private fun obtenerUbicacionGps() {
        cancelarSolicitudGps?.invoke()
        val nombreEscrito = etVeterinaria.text?.toString().orEmpty().trim()
        cancelarSolicitudGps = obtenerUbicacionGpsActual(this, rootView) { latUsuario, lonUsuario ->
            buscarVeterinariasCercanas(
                this,
                rootView,
                latUsuario,
                lonUsuario,
                nombreEscrito
            ) { nombreClinica, latClinica, lonClinica ->
                if (nombreClinica != null) {
                    etVeterinaria.setText(nombreClinica)
                    tilVeterinaria.error = null
                }
                latitudActual = latClinica
                longitudActual = lonClinica
                tvCoordenadas.text = formatearCoordenadasCita(latClinica, lonClinica)
            }
        }
    }

    /** Valida el formulario, inserta la cita en SQLite, muestra un Toast y regresa al listado. */
    private fun guardarCita() {
        if (!validarCamposCita(tilMotivo, tilVeterinaria, tilFecha, tilHora, tilCategoria)) return

        val fechaHora = unirFechaHoraCita(
            etFecha.text.toString().trim(),
            etHora.text.toString().trim()
        )
        if (fechaHora == null) {
            tilFecha.error = "La fecha o la hora no son válidas"
            return
        }

        // Una cita nueva debe quedar en el futuro.
        if (citaYaPaso(fechaHora)) {
            tilHora.error = "La cita debe ser en una fecha y hora futura"
            return
        }

        // Regla de negocio: no puede haber dos citas en la misma fecha y hora.
        if (dbHelper.existeCitaEnFechaHora(fechaHora)) {
            mostrarHorarioOcupado(dbHelper.sugerirHorarioLibre(fechaHora), etFecha, etHora, tilHora)
            return
        }

        val cita = Cita(
            motivo = etMotivo.text.toString().trim(),
            fechaHora = fechaHora,
            veterinaria = etVeterinaria.text.toString().trim(),
            categoria = actvCategoria.text.toString().trim().ifBlank { "Control" },
            latitud = latitudActual,
            longitud = longitudActual
        )

        if (dbHelper.insertarCita(cita) == -1L) {
            Toast.makeText(this, "No se pudo guardar la cita. Intenta de nuevo.", Toast.LENGTH_LONG).show()
            return
        }

        Toast.makeText(this, "Cita agendada correctamente", Toast.LENGTH_SHORT).show()
        volverAlListado()
    }

    /** Regresa al listado (reutiliza la instancia existente si ya está en la pila y la recarga en onResume). */
    private fun volverAlListado() {
        val intent = Intent(this, CitasActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        cancelarSolicitudGps?.invoke()
        dbHelper.close()
        super.onDestroy()
    }
}
