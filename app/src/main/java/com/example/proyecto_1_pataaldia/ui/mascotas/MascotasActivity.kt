package com.example.proyecto_1_pataaldia.ui.mascotas

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.adapters.MascotaAdapter
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.utils.NavUtils
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema
import com.example.proyecto_1_pataaldia.utils.mostrarMensajePendiente
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText

/**
 * Pantalla principal del Módulo de Mascotas.
 * Muestra las mascotas guardadas en SQLite en un RecyclerView (tarjetas con foto) y permite
 * filtrarlas con una búsqueda por nombre y un selector de categoría (especie) que trabajan juntos.
 * Se actualiza en onResume() y permite navegar al detalle o al formulario de registro.
 */
class MascotasActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var vistaRaiz: View
    private lateinit var btnIrAgregarMascota: Button
    private lateinit var adapter: MascotaAdapter
    private lateinit var rvMascotas: RecyclerView
    private lateinit var tvResumen: TextView
    private lateinit var etBuscarMascota: TextInputEditText
    private lateinit var chipGroupCategoria: ChipGroup
    private lateinit var layoutSinMascotas: View
    private lateinit var tvSinMascotas: TextView
    private lateinit var btnLimpiarFiltros: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mascotas)
        NavUtils.setup(this, R.id.nav_mascotas)
        vistaRaiz = findViewById(R.id.mascotasRoot)
        vistaRaiz.aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        rvMascotas = findViewById(R.id.rvMascotas)
        tvResumen = findViewById(R.id.tvResumenMascotas)
        etBuscarMascota = findViewById(R.id.etBuscarMascota)
        chipGroupCategoria = findViewById(R.id.chipGroupCategoriaMascota)
        layoutSinMascotas = findViewById(R.id.layoutSinMascotas)
        tvSinMascotas = findViewById(R.id.tvSinMascotas)
        btnLimpiarFiltros = findViewById(R.id.btnLimpiarFiltrosMascota)

        // Al tocar una tarjeta se abre DetalleMascotaActivity enviando el ID de la mascota.
        adapter = MascotaAdapter { mascota ->
            val intent = Intent(this, DetalleMascotaActivity::class.java)
            intent.putExtra(Mascota.EXTRA_ID, mascota.id)
            startActivity(intent)
        }

        // El LayoutManager decide cómo se acomodan las tarjetas: una debajo de otra (lista vertical).
        rvMascotas.layoutManager = LinearLayoutManager(this)
        rvMascotas.adapter = adapter

        // Búsqueda dinámica: cada letra que se escribe (o se borra con la X) vuelve a filtrar.
        etBuscarMascota.doOnTextChanged { _, _, _, _ -> cargarListaMascotas() }

        // La tecla "Buscar" del teclado solo cierra el teclado (la lista ya se filtró mientras se escribía).
        etBuscarMascota.setOnEditorActionListener { vista, accion, _ ->
            if (accion == EditorInfo.IME_ACTION_SEARCH) {
                ocultarTeclado(vista)
                true
            } else {
                false
            }
        }

        // Selector de categoría: filtra junto con el texto de búsqueda actual.
        chipGroupCategoria.setOnCheckedStateChangeListener { _, _ -> cargarListaMascotas() }

        // En el estado vacío por filtros: vuelve a mostrar todas las mascotas.
        btnLimpiarFiltros.setOnClickListener { limpiarFiltros() }

        // Botón para abrir el formulario de registro de nueva mascota
        btnIrAgregarMascota = findViewById(R.id.btnIrAgregarMascota)
        btnIrAgregarMascota.setOnClickListener {
            startActivity(Intent(this, AgregarMascotaActivity::class.java))
        }

        // Si se llegó aquí después de guardar o eliminar (desde Inicio, por ejemplo), se muestra el mensaje.
        if (savedInstanceState == null) mostrarMensajePendiente(vistaRaiz, btnIrAgregarMascota)
    }

    /**
     * Se llama cuando Agregar o Detalle regresan a este listado (que ya estaba abierto)
     * con un mensaje de confirmación ("Mascota registrada", "Mascota eliminada"): se muestra en un Snackbar.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        mostrarMensajePendiente(vistaRaiz, btnIrAgregarMascota)
    }

    /**
     * Se ejecuta cada vez que la pantalla vuelve a primer plano (por ejemplo,
     * después de agregar, editar o eliminar una mascota), refrescando la lista con los filtros actuales.
     */
    override fun onResume() {
        super.onResume()
        cargarListaMascotas()
    }

    /** Texto escrito en el buscador. */
    private fun textoBusqueda(): String = etBuscarMascota.text?.toString().orEmpty().trim()

    /** Categoría del chip seleccionado ("Todas", "Perro", "Gato", "Ave" u "Otro"). */
    private fun categoriaSeleccionada(): String {
        val chip = chipGroupCategoria.findViewById<Chip>(chipGroupCategoria.checkedChipId)
        return chip?.text?.toString() ?: Mascota.CATEGORIA_TODAS
    }

    /**
     * Consulta SQLite aplicando AL MISMO TIEMPO la búsqueda por nombre y la categoría,
     * muestra los resultados y, si no hay ninguno, la vista de estado vacío.
     */
    private fun cargarListaMascotas() {
        val texto = textoBusqueda()
        val categoria = categoriaSeleccionada()
        val mascotas = dbHelper.obtenerMascotasFiltradas(texto, categoria)
        adapter.actualizarLista(mascotas)

        val hayFiltrosActivos = texto.isNotEmpty() || categoria != Mascota.CATEGORIA_TODAS
        tvResumen.text = when {
            hayFiltrosActivos && mascotas.size == 1 -> "1 resultado"
            hayFiltrosActivos -> "${mascotas.size} resultados"
            mascotas.size == 1 -> "1 mascota registrada"
            else -> "${mascotas.size} mascotas registradas"
        }

        if (mascotas.isEmpty()) {
            rvMascotas.visibility = View.GONE
            layoutSinMascotas.visibility = View.VISIBLE
            tvSinMascotas.text = if (hayFiltrosActivos) {
                mensajeSinResultados(texto, categoria)
            } else {
                "Aún no hay mascotas registradas.\nToca «+ Agregar mascota» para crear el primer expediente."
            }
            btnLimpiarFiltros.visibility = if (hayFiltrosActivos) View.VISIBLE else View.GONE
        } else {
            rvMascotas.visibility = View.VISIBLE
            layoutSinMascotas.visibility = View.GONE
        }
    }

    /** Mensaje del estado vacío cuando la búsqueda y/o la categoría no tienen resultados. */
    private fun mensajeSinResultados(texto: String, categoria: String): String {
        val enCategoria = when (categoria) {
            Mascota.CATEGORIA_TODAS -> ""
            Mascota.CATEGORIA_OTRO -> " en la categoría «Otro»"
            else -> " de la especie «$categoria»"
        }
        return if (texto.isNotEmpty()) {
            "No se encontraron mascotas cuyo nombre contenga «$texto»$enCategoria."
        } else {
            "No hay mascotas registradas$enCategoria."
        }
    }

    /** Borra el texto de búsqueda y vuelve a seleccionar "Todas" (cada cambio recarga la lista). */
    private fun limpiarFiltros() {
        etBuscarMascota.text?.clear()
        chipGroupCategoria.check(R.id.chipMascotaTodas)
        ocultarTeclado(etBuscarMascota)
    }

    private fun ocultarTeclado(vista: View) {
        vista.clearFocus()
        getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(vista.windowToken, 0)
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
