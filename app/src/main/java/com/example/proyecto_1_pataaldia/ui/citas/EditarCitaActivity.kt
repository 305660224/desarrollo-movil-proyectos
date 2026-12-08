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
import com.example.proyecto_1_pataaldia.utils.fechaCitaParaMostrar
import com.example.proyecto_1_pataaldia.utils.horaCitaParaMostrar
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/** Formulario para modificar una cita existente (precarga sus datos actuales). */
class EditarCitaActivity : AppCompatActivity() {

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

    /** Coordenadas de la cita (las guardadas o las nuevas obtenidas con el GPS). */
    private var latitud: Double? = null
    private var longitud: Double? = null

    private var citaId: Int = -1

    /** Fecha y hora con que se abrió la cita, para saber si el usuario la cambió. */
    private var fechaHoraOriginal: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editar_cita)
        findViewById<View>(R.id.editarCitaRoot).aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        citaId = intent.getIntExtra(Cita.EXTRA_ID, -1)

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

        // El lanzador de permisos debe registrarse en onCreate, antes de salir por cita no encontrada.
        ubicacionClinica = UbicacionClinica(
            activity = this,
            anchor = findViewById(R.id.editarCitaRoot),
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

        val cita = dbHelper.obtenerCitaPorId(citaId)
        if (cita == null) {
            Toast.makeText(this, "No se encontró la cita seleccionada", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Precarga de los datos actuales en el formulario.
        fechaHoraOriginal = cita.fechaHora
        etMotivo.setText(cita.motivo)
        etVeterinaria.setText(cita.veterinaria)
        etFecha.setText(fechaCitaParaMostrar(cita.fechaHora))
        etHora.setText(horaCitaParaMostrar(cita.fechaHora))
        actvCategoria.configurarCategoriaCita(cita.categoria)
        latitud = cita.latitud
        longitud = cita.longitud
        tvCoordenadas.text = coordenadasParaMostrar(latitud, longitud)

        etFecha.configurarSelectorFechaCita()
        etHora.configurarSelectorHoraCita()
        tilMotivo.limpiarErrorAlEscribir()
        tilVeterinaria.limpiarErrorAlEscribir()
        tilFecha.limpiarErrorAlEscribir()
        tilHora.limpiarErrorAlEscribir()

        findViewById<Button>(R.id.btnGuardarCambiosCita).setOnClickListener { guardarCambios() }
        findViewById<Button>(R.id.btnCancelarEditarCita).setOnClickListener { finish() }
    }

    /** Valida y hace UPDATE de la cita (mismo id, no se duplica el registro). */
    private fun guardarCambios() {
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

        // Solo se valida la fecha y hora si el usuario la cambió
        // (así se puede corregir el motivo o la veterinaria de una cita que ya pasó).
        if (fechaHora != fechaHoraOriginal) {
            if (citaYaPaso(fechaHora)) {
                tilHora.error = "La cita debe ser en una fecha y hora futura"
                mostrarSnackbar("La cita debe ser en una fecha y hora futura")
                return
            }
            // Regla de negocio: no puede haber dos citas en la misma fecha y hora.
            if (dbHelper.existeCitaEnFechaHora(fechaHora, excluirId = citaId)) {
                mostrarHorarioOcupado(
                    dbHelper.sugerirHorarioLibre(fechaHora, excluirId = citaId),
                    etFecha, etHora, tilHora
                )
                return
            }
        }

        val cita = Cita(
            id = citaId,
            motivo = etMotivo.text.toString().trim(),
            fechaHora = fechaHora,
            veterinaria = etVeterinaria.text.toString().trim(),
            categoria = actvCategoria.text.toString().ifBlank { Cita.CATEGORIA_CONTROL },
            latitud = latitud,
            longitud = longitud
        )

        if (dbHelper.actualizarCita(cita) > 0) {
            // El Snackbar de éxito lo muestra el detalle, porque esta pantalla se cierra.
            setResult(Activity.RESULT_OK, Intent().putExtra(Cita.EXTRA_MENSAJE, "Cita actualizada correctamente"))
            finish() // Vuelve al detalle, que se recarga en onResume().
        } else {
            mostrarSnackbar("No se pudo actualizar la cita")
        }
    }

    private fun mostrarSnackbar(mensaje: String) {
        Snackbar.make(findViewById(R.id.editarCitaRoot), mensaje, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        ubicacionClinica.liberar()
        dbHelper.close()
        super.onDestroy()
    }
}
