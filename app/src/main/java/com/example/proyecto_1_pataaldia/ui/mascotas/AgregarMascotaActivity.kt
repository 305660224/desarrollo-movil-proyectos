package com.example.proyecto_1_pataaldia.ui.mascotas

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.EXTRA_MENSAJE_MASCOTA
import com.example.proyecto_1_pataaldia.utils.configurarSelectorEspecie
import com.example.proyecto_1_pataaldia.utils.limpiarErrorAlEscribir
import com.example.proyecto_1_pataaldia.utils.validarFormularioMascota
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Actividad con el formulario para registrar una nueva mascota en SQLite.
 * Incluye validaciones de campos obligatorios y numéricos positivos (ver validarFormularioMascota),
 * menú desplegable de especie y foto opcional tomada con la cámara (Hardware 1).
 */
class AgregarMascotaActivity : AppCompatActivity() {

    /** Permiso de cámara, captura y archivo de la foto (se crea antes de onCreate). */
    private val capturaFoto = CapturaFotoMascota(this)

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var vistaRaiz: View
    private lateinit var tilNombreMascota: TextInputLayout
    private lateinit var tilEspecieMascota: TextInputLayout
    private lateinit var tilEdadMascota: TextInputLayout
    private lateinit var tilPesoMascota: TextInputLayout
    private lateinit var etNombreMascota: TextInputEditText
    private lateinit var actvEspecieMascota: AutoCompleteTextView
    private lateinit var etEdadMascota: TextInputEditText
    private lateinit var etPesoMascota: TextInputEditText
    private lateinit var etNotasMascota: TextInputEditText
    private lateinit var btnGuardarMascota: Button
    private lateinit var btnCancelarAgregarMascota: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agregar_mascota)
        vistaRaiz = findViewById(R.id.agregarMascotaRoot)
        vistaRaiz.aplicarInsetsSistema()

        // Inicialización del helper de base de datos y componentes del formulario
        dbHelper = DatabaseHelper(this)
        tilNombreMascota = findViewById(R.id.tilNombreMascota)
        tilEspecieMascota = findViewById(R.id.tilEspecieMascota)
        tilEdadMascota = findViewById(R.id.tilEdadMascota)
        tilPesoMascota = findViewById(R.id.tilPesoMascota)
        etNombreMascota = findViewById(R.id.etNombreMascota)
        actvEspecieMascota = findViewById(R.id.actvEspecieMascota)
        etEdadMascota = findViewById(R.id.etEdadMascota)
        etPesoMascota = findViewById(R.id.etPesoMascota)
        etNotasMascota = findViewById(R.id.etNotasMascota)
        btnGuardarMascota = findViewById(R.id.btnGuardarMascota)
        btnCancelarAgregarMascota = findViewById(R.id.btnCancelarAgregarMascota)

        // Menú desplegable de especie y foto (cámara).
        actvEspecieMascota.configurarSelectorEspecie()
        capturaFoto.vincular(
            ivFoto = findViewById<ImageView>(R.id.ivFotoMascota),
            btnTomarFoto = findViewById(R.id.btnTomarFotoMascota),
            btnQuitarFoto = findViewById(R.id.btnQuitarFotoMascota),
            vistaRaiz = vistaRaiz,
            fotoGuardada = null,
            estadoGuardado = savedInstanceState
        )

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
     * Valida el formulario y, si todo está bien, inserta la mascota (con la ruta de su foto) en SQLite.
     * Al terminar regresa al listado, donde se muestra el Snackbar de confirmación.
     */
    private fun guardarMascota() {
        val datos = validarFormularioMascota(
            tilNombre = tilNombreMascota,
            tilEspecie = tilEspecieMascota,
            tilEdad = tilEdadMascota,
            tilPeso = tilPesoMascota
        )
        if (datos == null) {
            Snackbar.make(vistaRaiz, "Revisa los campos marcados en rojo.", Snackbar.LENGTH_SHORT).show()
            return
        }

        // Creación del objeto Mascota
        val nuevaMascota = Mascota(
            nombre = datos.nombre,
            especie = datos.especie,
            edad = datos.edad,
            peso = datos.peso,
            notas = etNotasMascota.text.toString().trim(),
            fotoUri = capturaFoto.rutaActual // ruta del archivo en filesDir (o null si no tiene foto)
        )

        // Inserción en SQLite a través de DatabaseHelper
        if (dbHelper.insertarMascota(nuevaMascota)) {
            capturaFoto.confirmarGuardado()
            volverAlListado("Mascota «${datos.nombre}» registrada correctamente.")
        } else {
            Snackbar.make(vistaRaiz, "No se pudo guardar la mascota. Intenta de nuevo.", Snackbar.LENGTH_LONG).show()
        }
    }

    /**
     * Regresa al listado de mascotas enviándole el mensaje para el Snackbar.
     * CLEAR_TOP + SINGLE_TOP reutiliza el listado si ya estaba abierto (y lo recarga en onResume).
     */
    private fun volverAlListado(mensaje: String) {
        val intent = Intent(this, MascotasActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        intent.putExtra(EXTRA_MENSAJE_MASCOTA, mensaje)
        startActivity(intent)
        finish()
    }

    // Guarda qué foto se tomó, por si la pantalla se recrea (girar el teléfono, cámara abierta, etc.).
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        capturaFoto.guardarEstado(outState)
    }

    override fun onDestroy() {
        // Si se salió sin guardar, se borra la foto que se había tomado.
        capturaFoto.descartarSiNoSeGuardo()
        dbHelper.close()
        super.onDestroy()
    }
}
