package com.example.proyecto_1_pataaldia.ui.citas

import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.UbicacionClinica
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.coordenadasParaMostrar
import com.example.proyecto_1_pataaldia.utils.configurarCategoriaCita
import com.example.proyecto_1_pataaldia.utils.citaYaPaso
import com.example.proyecto_1_pataaldia.utils.configurarSelectorFechaCita
import com.example.proyecto_1_pataaldia.utils.configurarSelectorHoraCita
import com.example.proyecto_1_pataaldia.utils.limpiarErrorAlEscribir
import com.example.proyecto_1_pataaldia.utils.mostrarHorarioOcupado
import com.example.proyecto_1_pataaldia.utils.sugerirHorarioLibre
import com.example.proyecto_1_pataaldia.utils.unirFechaHoraCita
import com.example.proyecto_1_pataaldia.utils.validarCamposCita
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/** Formulario para agendar una nueva cita veterinaria. */
class AgregarCitaActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var tilMotivo: TextInputLayout
    private lateinit var tilVeterinaria: TextInputLayout
    private lateinit var tilFecha: TextInputLayout
    private lateinit var tilHora: TextInputLayout
    private lateinit var etMotivo: TextInputEditText
    private lateinit var etVeterinaria: TextInputEditText
    private lateinit var etFecha: TextInputEditText
    private lateinit var etHora: TextInputEditText
    private lateinit var actvCategoria: MaterialAutoCompleteTextView
    private lateinit var tvCoordenadas: TextView
    private lateinit var btnUbicacion: Button
    private lateinit var ubicacionClinica: UbicacionClinica

    /** Coordenadas obtenidas con el GPS (null mientras no se obtenga ninguna). */
    private var latitud: Double? = null
    private var longitud: Double? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agregar_cita)
        findViewById<View>(R.id.agregarCitaRoot).aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)

        tilMotivo = findViewById(R.id.tilMotivoCita)
        tilVeterinaria = findViewById(R.id.tilVeterinariaCita)
        tilFecha = findViewById(R.id.tilFechaCita)
        tilHora = findViewById(R.id.tilHoraCita)
        etMotivo = findViewById(R.id.etMotivoCita)
        etVeterinaria = findViewById(R.id.etVeterinariaCita)
        etFecha = findViewById(R.id.etFechaCita)
        etHora = findViewById(R.id.etHoraCita)

        actvCategoria = findViewById(R.id.actvCategoriaCita)
        tvCoordenadas = findViewById(R.id.tvCoordenadasCita)
        btnUbicacion = findViewById(R.id.btnObtenerUbicacion)
        actvCategoria.configurarCategoriaCita()

        // Hardware 2: GPS. Pide permisos, revisa que la ubicación esté activa y lee latitud/longitud reales.
        ubicacionClinica = UbicacionClinica(
            activity = this,
            anchor = findViewById(R.id.agregarCitaRoot),
            onBuscando = { buscando ->
                btnUbicacion.isEnabled = !buscando
                btnUbicacion.text = if (buscando) "Buscando ubicación..." else "Obtener ubicación de clínica"
            },
            onUbicacion = { lat, lon ->
                latitud = lat
                longitud = lon
                tvCoordenadas.text = coordenadasParaMostrar(lat, lon)
            }
        )
        btnUbicacion.setOnClickListener { ubicacionClinica.solicitar() }

        etFecha.configurarSelectorFechaCita()
        etHora.configurarSelectorHoraCita()
        tilMotivo.limpiarErrorAlEscribir()
        tilVeterinaria.limpiarErrorAlEscribir()
        tilFecha.limpiarErrorAlEscribir()
        tilHora.limpiarErrorAlEscribir()

        findViewById<Button>(R.id.btnGuardarCita).setOnClickListener { guardarCita() }
        findViewById<Button>(R.id.btnCancelarAgregarCita).setOnClickListener { finish() }
    }

    /** Valida el formulario, inserta la cita en SQLite, muestra un Toast y regresa al listado. */
    private fun guardarCita() {
        if (!validarCamposCita(tilMotivo, tilVeterinaria, tilFecha, tilHora)) {
            mostrarSnackbar("Completa los campos obligatorios marcados en rojo")
            return
        }

        val fechaHora = unirFechaHoraCita(
            etFecha.text.toString().trim(),
            etHora.text.toString().trim()
        )
        if (fechaHora == null) {
            tilFecha.error = "La fecha o la hora no son válidas"
            mostrarSnackbar("La fecha o la hora no son válidas")
            return
        }

        // Una cita nueva debe quedar en el futuro.
        if (citaYaPaso(fechaHora)) {
            tilHora.error = "La cita debe ser en una fecha y hora futura"
            mostrarSnackbar("La cita debe ser en una fecha y hora futura")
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
            categoria = actvCategoria.text.toString().ifBlank { Cita.CATEGORIA_CONTROL },
            latitud = latitud,
            longitud = longitud
        )

        if (dbHelper.insertarCita(cita) == -1L) {
            mostrarSnackbar("No se pudo guardar la cita. Intenta de nuevo.")
            return
        }

        // El Snackbar de éxito se muestra en la agenda, porque esta pantalla se cierra.
        volverAlListado("Cita agendada correctamente")
    }

    /** Regresa al listado (reutiliza la instancia existente si ya está en la pila y la recarga en onResume). */
    private fun volverAlListado(mensaje: String) {
        val intent = Intent(this, CitasActivity::class.java)
        intent.putExtra(Cita.EXTRA_MENSAJE, mensaje)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        finish()
    }

    private fun mostrarSnackbar(mensaje: String) {
        Snackbar.make(findViewById(R.id.agregarCitaRoot), mensaje, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        ubicacionClinica.liberar()
        dbHelper.close()
        super.onDestroy()
    }
}
