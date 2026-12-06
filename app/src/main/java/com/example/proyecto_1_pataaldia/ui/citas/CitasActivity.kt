package com.example.proyecto_1_pataaldia.ui.citas

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.adapters.CitaAdapter
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.NavUtils
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.citaYaPaso
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText

/** Pantalla de agenda: muestra en un RecyclerView las citas veterinarias con búsqueda y filtros. */
class CitasActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: CitaAdapter
    private lateinit var rvCitas: RecyclerView
    private lateinit var tvResumen: TextView
    private lateinit var tvCitasVacio: TextView
    private lateinit var etBuscarCita: TextInputEditText
    private lateinit var chipGroupCategoria: ChipGroup

    private var textoBusqueda: String = ""
    private var categoriaSeleccionada: String = "Todas"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_citas)
        NavUtils.setup(this, R.id.nav_citas)
        findViewById<View>(R.id.citasRoot).aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        tvResumen = findViewById(R.id.tvResumenCitas)
        tvCitasVacio = findViewById(R.id.tvCitasVacio)
        etBuscarCita = findViewById(R.id.etBuscarCita)
        chipGroupCategoria = findViewById(R.id.chipGroupCategoriaCita)
        rvCitas = findViewById(R.id.rvCitas)

        adapter = CitaAdapter { cita ->
            val intent = Intent(this, DetalleCitaActivity::class.java)
            intent.putExtra(Cita.EXTRA_ID, cita.id)
            startActivity(intent)
        }

        rvCitas.layoutManager = LinearLayoutManager(this)
        rvCitas.adapter = adapter

        // Búsqueda dinámica en tiempo real combinada con el filtro de categoría.
        etBuscarCita.doOnTextChanged { texto, _, _, _ ->
            textoBusqueda = texto?.toString().orEmpty()
            cargarCitas()
        }

        // Filtro por categoría combinado con la búsqueda actual.
        chipGroupCategoria.setOnCheckedStateChangeListener { _, checkedIds ->
            categoriaSeleccionada = when (checkedIds.firstOrNull()) {
                R.id.chipCategoriaControl -> "Control"
                R.id.chipCategoriaVacunacion -> "Vacunación"
                R.id.chipCategoriaEmergencia -> "Emergencia"
                else -> "Todas"
            }
            cargarCitas()
        }

        findViewById<Button>(R.id.btnAgregarCitaLista).setOnClickListener {
            startActivity(Intent(this, AgregarCitaActivity::class.java))
        }
    }

    // Se recarga cada vez que la pantalla vuelve a primer plano (tras agregar, editar o cancelar).
    override fun onResume() {
        super.onResume()
        cargarCitas()
    }

    /**
     * Consulta SQLite con los filtros actuales, muestra primero las citas próximas
     * (de la más cercana a la más lejana) y al final las que ya pasaron (la más reciente primero).
     */
    private fun cargarCitas() {
        val citasFiltradas = dbHelper.obtenerCitasFiltradas(textoBusqueda, categoriaSeleccionada)
        val (pasadas, proximas) = citasFiltradas.partition { citaYaPaso(it.fechaHora) }
        val listaOrdenada = proximas + pasadas.reversed()

        adapter.actualizarLista(listaOrdenada)

        tvResumen.text = when (proximas.size) {
            0 -> "No tienes citas próximas."
            1 -> "Tienes 1 cita próxima."
            else -> "Tienes ${proximas.size} citas próximas."
        }

        if (listaOrdenada.isEmpty()) {
            rvCitas.visibility = View.GONE
            tvCitasVacio.visibility = View.VISIBLE
            val hayFiltrosActivos = textoBusqueda.isNotBlank() || categoriaSeleccionada != "Todas"
            tvCitasVacio.text = if (hayFiltrosActivos) {
                "No se encontraron citas con los criterios aplicados."
            } else {
                "Aún no hay citas agendadas.\nToca «+ Agendar cita» para registrar la primera."
            }
        } else {
            rvCitas.visibility = View.VISIBLE
            tvCitasVacio.visibility = View.GONE
        }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
