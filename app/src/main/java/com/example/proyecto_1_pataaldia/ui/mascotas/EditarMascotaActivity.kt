package com.example.proyecto_1_pataaldia.ui.mascotas

import android.os.Bundle
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.configurarSelectorEspecie
import com.example.proyecto_1_pataaldia.utils.limpiarErrorAlEscribir
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Actividad para editar un registro existente de Mascota en SQLite.
 * Recibe el ID mediante Intent, precarga la información actual en los campos
 * y actualiza únicamente el registro correspondiente sin crear duplicados.
 */
class EditarMascotaActivity : AppCompatActivity() {

    /** Permiso de cámara, captura y archivo de la foto (se crea antes de onCreate). */
    private val capturaFoto = CapturaFotoMascota(this)

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var vistaRaiz: View
    private lateinit var tilEditarNombreMascota: TextInputLayout
    private lateinit var tilEditarEspecieMascota: TextInputLayout
    private lateinit var tilEditarEdadMascota: TextInputLayout
    private lateinit var tilEditarPesoMascota: TextInputLayout
    private lateinit var etEditarNombreMascota: TextInputEditText
    private lateinit var actvEditarEspecieMascota: AutoCompleteTextView
    private lateinit var etEditarEdadMascota: TextInputEditText
    private lateinit var etEditarPesoMascota: TextInputEditText
    private lateinit var etEditarNotasMascota: TextInputEditText
    private lateinit var btnGuardarCambiosMascota: Button
    private lateinit var btnCancelarEditarMascota: Button

    private var mascotaId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editar_mascota)
        vistaRaiz = findViewById(R.id.editarMascotaRoot)
        vistaRaiz.aplicarInsetsSistema()

        // Inicialización de base de datos y componentes del formulario
        dbHelper = DatabaseHelper(this)
        tilEditarNombreMascota = findViewById(R.id.tilEditarNombreMascota)
        tilEditarEspecieMascota = findViewById(R.id.tilEditarEspecieMascota)
        tilEditarEdadMascota = findViewById(R.id.tilEditarEdadMascota)
        tilEditarPesoMascota = findViewById(R.id.tilEditarPesoMascota)
        etEditarNombreMascota = findViewById(R.id.etEditarNombreMascota)
        actvEditarEspecieMascota = findViewById(R.id.actvEditarEspecieMascota)
        etEditarEdadMascota = findViewById(R.id.etEditarEdadMascota)
        etEditarPesoMascota = findViewById(R.id.etEditarPesoMascota)
        etEditarNotasMascota = findViewById(R.id.etEditarNotasMascota)
        btnGuardarCambiosMascota = findViewById(R.id.btnGuardarCambiosMascota)
        btnCancelarEditarMascota = findViewById(R.id.btnCancelarEditarMascota)

        tilEditarNombreMascota.limpiarErrorAlEscribir()
        tilEditarEspecieMascota.limpiarErrorAlEscribir()
        tilEditarEdadMascota.limpiarErrorAlEscribir()
        tilEditarPesoMascota.limpiarErrorAlEscribir()

        // Recepción del ID de la mascota a editar
        mascotaId = intent.getIntExtra(Mascota.EXTRA_ID, -1)
        if (mascotaId == -1) {
            Toast.makeText(this, "Error: ID de mascota no válido.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Precargar datos actuales desde SQLite (incluida la foto)
        precargarDatosMascota(savedInstanceState)

        // Acción para guardar los cambios realizados
        btnGuardarCambiosMascota.setOnClickListener {
            actualizarDatosMascota()
        }

        // Acción para cancelar y volver sin guardar cambios
        btnCancelarEditarMascota.setOnClickListener {
            finish()
        }
    }

    /**
     * Consulta la mascota actual en SQLite y rellena los campos del formulario.
     */
    private fun precargarDatosMascota(savedInstanceState: Bundle?) {
        val mascota = dbHelper.obtenerMascotaPorId(mascotaId)
        if (mascota == null) {
            Toast.makeText(this, "Error: No se encontró el registro de la mascota.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        etEditarNombreMascota.setText(mascota.nombre)
        actvEditarEspecieMascota.configurarSelectorEspecie(mascota.especie)
        etEditarEdadMascota.setText(mascota.edad.toString())
        etEditarPesoMascota.setText(mascota.peso.toString())
        etEditarNotasMascota.setText(mascota.notas)

        // La foto actual se muestra en el formulario y se puede cambiar o quitar.
        capturaFoto.vincular(
            ivFoto = findViewById<ImageView>(R.id.ivFotoMascota),
            btnTomarFoto = findViewById(R.id.btnTomarFotoMascota),
            btnQuitarFoto = findViewById(R.id.btnQuitarFotoMascota),
            vistaRaiz = vistaRaiz,
            fotoGuardada = mascota.fotoUri,
            estadoGuardado = savedInstanceState
        )
    }

    /**
     * Valida los datos modificados y ejecuta el UPDATE en SQLite sobre el ID correspondiente.
     */
    private fun actualizarDatosMascota() {
        val nombre = etEditarNombreMascota.text.toString().trim()
        val especie = actvEditarEspecieMascota.text.toString().trim()
        val edadStr = etEditarEdadMascota.text.toString().trim()
        val pesoStr = etEditarPesoMascota.text.toString().trim()
        val notas = etEditarNotasMascota.text.toString().trim()

        var valido = true

        if (nombre.isEmpty()) {
            tilEditarNombreMascota.error = "El nombre de la mascota es obligatorio"
            valido = false
        } else {
            tilEditarNombreMascota.error = null
        }

        if (especie.isEmpty()) {
            tilEditarEspecieMascota.error = "Elige la especie en el menú"
            valido = false
        } else {
            tilEditarEspecieMascota.error = null
        }

        val edad = edadStr.toIntOrNull()
        if (edadStr.isEmpty()) {
            tilEditarEdadMascota.error = "La edad es obligatoria"
            valido = false
        } else if (edad == null || edad < 0) {
            tilEditarEdadMascota.error = "Ingresa una edad válida en años"
            valido = false
        } else {
            tilEditarEdadMascota.error = null
        }

        val peso = if (pesoStr.isEmpty()) {
            tilEditarPesoMascota.error = null
            0.0
        } else {
            val pesoConvertido = pesoStr.toDoubleOrNull()
            if (pesoConvertido == null || pesoConvertido < 0.0) {
                tilEditarPesoMascota.error = "Ingresa un peso válido en kilogramos"
                valido = false
                0.0
            } else {
                tilEditarPesoMascota.error = null
                pesoConvertido
            }
        }

        if (!valido || edad == null) return

        // Creación del objeto Mascota conservando el ID original para no duplicar registros
        val mascotaActualizada = Mascota(
            id = mascotaId,
            nombre = nombre,
            especie = especie,
            edad = edad,
            peso = peso,
            notas = notas,
            fotoUri = capturaFoto.rutaActual // nueva foto, la misma de antes o null si se quitó
        )

        val filasAfectadas = dbHelper.actualizarMascota(mascotaActualizada)
        if (filasAfectadas > 0) {
            capturaFoto.confirmarGuardado() // borra la foto anterior si se cambió o se quitó
            Toast.makeText(
                this,
                "Cambios guardados exitosamente.",
                Toast.LENGTH_SHORT
            ).show()
            finish() // Regresa a la pantalla de detalle/listado
        } else {
            Toast.makeText(
                this,
                "Error al actualizar los datos de la mascota.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Guarda qué foto se tomó, por si la pantalla se recrea (girar el teléfono, cámara abierta, etc.).
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        capturaFoto.guardarEstado(outState)
    }

    override fun onDestroy() {
        // Si se salió sin guardar, se borra la foto nueva y se conserva la anterior.
        capturaFoto.descartarSiNoSeGuardo()
        dbHelper.close()
        super.onDestroy()
    }
}
