package com.example.proyecto_1_pataaldia.ui.citas

import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.adapters.CitaAdapter
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.NavUtils
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.citaYaPaso
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

/**
 * Pantalla de agenda: muestra en un RecyclerView las citas veterinarias guardadas en SQLite.
 * La búsqueda por motivo/clínica y el filtro por categoría funcionan al mismo tiempo.
 */
class CitasActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: CitaAdapter
    private lateinit var tvResumen: TextView
    private lateinit var tvVacio: TextView
    private lateinit var rvCitas: RecyclerView
    private lateinit var etBuscar: TextInputEditText
    private lateinit var chipsCategoria: ChipGroup

    private var textoBusqueda = ""
    private var categoriaFiltro = Cita.FILTRO_TODAS

    /** Detalle de cita: al volver puede traer un mensaje (por ejemplo, "Cita cancelada"). */
    private val lanzadorDetalle = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        resultado.data?.getStringExtra(Cita.EXTRA_MENSAJE)?.let { mostrarMensaje(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_citas)
        NavUtils.setup(this, R.id.nav_citas)
        findViewById<View>(R.id.citasRoot).aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        tvResumen = findViewById(R.id.tvResumenCitas)
        tvVacio = findViewById(R.id.tvCitasVacio)
        etBuscar = findViewById(R.id.etBuscarCitas)
        chipsCategoria = findViewById(R.id.chipsCategoria)

        // Seleccionar una cita abre su detalle.
        adapter = CitaAdapter { cita ->
            val intent = Intent(this, DetalleCitaActivity::class.java)
            intent.putExtra(Cita.EXTRA_ID, cita.id)
            lanzadorDetalle.launch(intent)
        }
        rvCitas = findViewById(R.id.rvCitas)
        rvCitas.layoutManager = LinearLayoutManager(this)
        rvCitas.adapter = adapter

        configurarFiltros()

        findViewById<Button>(R.id.btnAgregarCitaLista).setOnClickListener {
            startActivity(Intent(this, AgregarCitaActivity::class.java))
        }

        mostrarMensajeDelIntent(intent)
    }

    /** Búsqueda dinámica (cada letra) + chips de categoría; ambos vuelven a consultar la lista. */
    private fun configurarFiltros() {
        etBuscar.doAfterTextChanged {
            textoBusqueda = it?.toString().orEmpty()
            cargarCitas()
        }

        chipsCategoria.setOnCheckedStateChangeListener { grupo, ids ->
            val elegido = ids.firstOrNull()?.let { grupo.findViewById<Chip>(it)?.text?.toString() }
            categoriaFiltro = elegido ?: Cita.FILTRO_TODAS
            cargarCitas()
        }
    }

    // Se recarga cada vez que la pantalla vuelve a primer plano (tras agregar, editar o cancelar).
    override fun onResume() {
        super.onResume()
        cargarCitas()
    }

    // Llega aquí cuando se agrega una cita y se reutiliza esta misma pantalla (SINGLE_TOP).
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        mostrarMensajeDelIntent(intent)
    }

    private fun mostrarMensajeDelIntent(intent: Intent) {
        intent.getStringExtra(Cita.EXTRA_MENSAJE)?.let {
            intent.removeExtra(Cita.EXTRA_MENSAJE)
            mostrarMensaje(it)
        }
    }

    private fun mostrarMensaje(mensaje: String) {
        Snackbar.make(findViewById(R.id.citasRoot), mensaje, Snackbar.LENGTH_LONG).show()
    }

    /**
     * Consulta en SQLite aplicando búsqueda + categoría a la vez. Muestra primero las citas
     * próximas (de la más cercana a la más lejana) y al final las que ya pasaron.
     */
    private fun cargarCitas() {
        val encontradas = dbHelper.buscarCitas(textoBusqueda, categoriaFiltro)
        val (pasadas, proximas) = encontradas.partition { citaYaPaso(it.fechaHora) }
        adapter.actualizar(proximas + pasadas.reversed())

        val hayFiltros = textoBusqueda.isNotBlank() || categoriaFiltro != Cita.FILTRO_TODAS
        tvResumen.text = when {
            hayFiltros -> when (encontradas.size) {
                0 -> "Sin resultados."
                1 -> "1 cita encontrada."
                else -> "${encontradas.size} citas encontradas."
            }
            proximas.isEmpty() -> "No tienes citas próximas."
            proximas.size == 1 -> "Tienes 1 cita próxima."
            else -> "Tienes ${proximas.size} citas próximas."
        }

        // Estado vacío: el mensaje cambia si hay filtros activos o si simplemente no hay citas.
        if (encontradas.isEmpty()) {
            tvVacio.text = if (hayFiltros) {
                "No se encontraron citas que coincidan con tu búsqueda o filtro.\nPrueba con otro texto o elige «Todas»."
            } else {
                "Aún no hay citas agendadas.\nToca «Agendar cita» para registrar la primera."
            }
            tvVacio.visibility = View.VISIBLE
            rvCitas.visibility = View.GONE
        } else {
            tvVacio.visibility = View.GONE
            rvCitas.visibility = View.VISIBLE
        }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
