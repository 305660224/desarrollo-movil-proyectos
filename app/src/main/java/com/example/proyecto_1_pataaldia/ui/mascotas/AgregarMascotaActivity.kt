package com.example.proyecto_1_pataaldia.ui.mascotas

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.limpiarErrorAlEscribir
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Actividad con el formulario para registrar una nueva mascota en SQLite.
 * Incluye validaciones estrictas de campos obligatorios (Nombre, Especie y Edad).
 */
class AgregarMascotaActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var tilNombreMascota: TextInputLayout
    private lateinit var tilEspecieMascota: TextInputLayout
    private lateinit var tilEdadMascota: TextInputLayout
    private lateinit var tilPesoMascota: TextInputLayout
    private lateinit var etNombreMascota: TextInputEditText
    private lateinit var etEspecieMascota: TextInputEditText
    private lateinit var etEdadMascota: TextInputEditText
    private lateinit var etPesoMascota: TextInputEditText
    private lateinit var etNotasMascota: TextInputEditText
    private lateinit var btnGuardarMascota: Button
    private lateinit var btnCancelarAgregarMascota: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agregar_mascota)
        findViewById<View>(R.id.agregarMascotaRoot).aplicarInsetsSistema()

        // Inicialización del helper de base de datos y componentes del formulario
        dbHelper = DatabaseHelper(this)
        tilNombreMascota = findViewById(R.id.tilNombreMascota)
        tilEspecieMascota = findViewById(R.id.tilEspecieMascota)
        tilEdadMascota = findViewById(R.id.tilEdadMascota)
        tilPesoMascota = findViewById(R.id.tilPesoMascota)
        etNombreMascota = findViewById(R.id.etNombreMascota)
        etEspecieMascota = findViewById(R.id.etEspecieMascota)
        etEdadMascota = findViewById(R.id.etEdadMascota)
        etPesoMascota = findViewById(R.id.etPesoMascota)
        etNotasMascota = findViewById(R.id.etNotasMascota)
        btnGuardarMascota = findViewById(R.id.btnGuardarMascota)
        btnCancelarAgregarMascota = findViewById(R.id.btnCancelarAgregarMascota)

        tilNombreMascota.limpiarErrorAlEscribir()
        tilEspecieMascota.limpiarErrorAlEscribir()
        tilEdadMascota.limpiarErrorAlEscribir()
        tilPesoMascota.limpiarErrorAlEscribir()

        // Acción del botón Guardar
        btnGuardarMascota.setOnClickListener {
            guardarMascota()
        }

        // Acción del botón Cancelar para regresar sin guardar
        btnCancelarAgregarMascota.setOnClickListener {
            finish()
        }
    }

    /**
     * Captura los datos ingresados, valida los campos obligatorios e inserta el registro en SQLite.
     */
    private fun guardarMascota() {
        val nombre = etNombreMascota.text.toString().trim()
        val especie = etEspecieMascota.text.toString().trim()
        val edadStr = etEdadMascota.text.toString().trim()
        val pesoStr = etPesoMascota.text.toString().trim()
        val notas = etNotasMascota.text.toString().trim()

        var valido = true

        if (nombre.isEmpty()) {
            tilNombreMascota.error = "El nombre de la mascota es obligatorio"
            valido = false
        } else {
            tilNombreMascota.error = null
        }

        if (especie.isEmpty()) {
            tilEspecieMascota.error = "La especie es obligatoria"
            valido = false
        } else {
            tilEspecieMascota.error = null
        }

        val edad = edadStr.toIntOrNull()
        if (edadStr.isEmpty()) {
            tilEdadMascota.error = "La edad es obligatoria"
            valido = false
        } else if (edad == null || edad < 0) {
            tilEdadMascota.error = "Ingresa una edad válida en años"
            valido = false
        } else {
            tilEdadMascota.error = null
        }

        val peso = if (pesoStr.isEmpty()) {
            tilPesoMascota.error = null
            0.0
        } else {
            val pesoConvertido = pesoStr.toDoubleOrNull()
            if (pesoConvertido == null || pesoConvertido < 0.0) {
                tilPesoMascota.error = "Ingresa un peso válido en kilogramos"
                valido = false
                0.0
            } else {
                tilPesoMascota.error = null
                pesoConvertido
            }
        }

        if (!valido || edad == null) return

        // Creación del objeto Mascota
        val nuevaMascota = Mascota(
            nombre = nombre,
            especie = especie,
            edad = edad,
            peso = peso,
            notas = notas
        )

        // Inserción en SQLite a través de DatabaseHelper
        val exito = dbHelper.insertarMascota(nuevaMascota)
        if (exito) {
            Toast.makeText(
                this,
                "Mascota registrada exitosamente.",
                Toast.LENGTH_SHORT
            ).show()
            finish() // Cierra la actividad y regresa al listado
        } else {
            Toast.makeText(
                this,
                "Error al guardar la mascota en la base de datos.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
