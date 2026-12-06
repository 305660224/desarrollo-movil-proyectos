package com.example.proyecto_1_pataaldia.ui.citas

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.adapters.CitaAdapter
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.NavUtils
import com.example.proyecto_1_pataaldia.utils.abrirVeterinariasCercanasEnMapa
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.citaYaPaso
import com.example.proyecto_1_pataaldia.utils.obtenerUbicacionGpsActual
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

/** Pantalla de agenda: muestra en un RecyclerView las citas veterinarias con búsqueda, filtros y acceso a Google Maps. */
class CitasActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var rootView: View
    private lateinit var adapter: CitaAdapter
    private lateinit var rvCitas: RecyclerView
    private lateinit var tvResumen: TextView
    private lateinit var tvCitasVacio: TextView
    private lateinit var etBuscarCita: TextInputEditText
    private lateinit var chipGroupCategoria: ChipGroup

    private var textoBusqueda: String = ""
    private var categoriaSeleccionada: String = "Todas"
    private var cancelarSolicitudGps: (() -> Unit)? = null

    private val solicitarPermisosUbicacion =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permisos ->
            val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (concedido) {
                buscarVeterinariasCercanas()
            } else {
                Snackbar.make(
                    rootView,
                    "Permiso de ubicación denegado. Actívalo para buscar veterinarias cercanas.",
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_citas)
        NavUtils.setup(this, R.id.nav_citas)
        rootView = findViewById(R.id.citasRoot)
        rootView.aplicarInsetsSistema()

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

        findViewById<Button>(R.id.btnVeterinariasCercanas).setOnClickListener {
            verificarPermisosYBuscarVeterinarias()
        }

        findViewById<Button>(R.id.btnAgregarCitaLista).setOnClickListener {
            startActivity(Intent(this, AgregarCitaActivity::class.java))
        }
    }

    /** Verifica permisos de ubicación en tiempo de ejecución antes de abrir veterinarias cercanas en Maps. */
    private fun verificarPermisosYBuscarVeterinarias() {
        val permisoFino = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val permisoAproximado = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (permisoFino || permisoAproximado) {
            buscarVeterinariasCercanas()
        } else {
            solicitarPermisosUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    /** Obtiene las coordenadas GPS reales del dispositivo y abre Google Maps buscando veterinarias cercanas. */
    private fun buscarVeterinariasCercanas() {
        cancelarSolicitudGps?.invoke()
        cancelarSolicitudGps = obtenerUbicacionGpsActual(this, rootView) { latitud, longitud ->
            abrirVeterinariasCercanasEnMapa(this, rootView, latitud, longitud)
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
        cancelarSolicitudGps?.invoke()
        dbHelper.close()
        super.onDestroy()
    }
}
