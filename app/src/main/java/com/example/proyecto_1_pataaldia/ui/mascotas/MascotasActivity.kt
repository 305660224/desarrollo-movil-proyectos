package com.example.proyecto_1_pataaldia.ui.mascotas

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.adapters.MascotaAdapter
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.utils.NavUtils
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema

/**
 * Pantalla principal del Módulo de Mascotas.
 * Consulta y muestra todos los registros de mascotas almacenados en SQLite dentro de un ListView,
 * actualizándose automáticamente en onResume() y permitiendo navegar al detalle o al formulario de registro.
 */
class MascotasActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: MascotaAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mascotas)
        NavUtils.setup(this, R.id.nav_mascotas)
        findViewById<View>(R.id.mascotasRoot).aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        adapter = MascotaAdapter(this, mutableListOf())

        val lvMascotas = findViewById<ListView>(R.id.lvMascotas)
        lvMascotas.adapter = adapter
        lvMascotas.emptyView = findViewById<TextView>(R.id.tvSinMascotas)

        // Evento al hacer clic en un elemento del ListView: abre DetalleMascotaActivity enviando el ID
        lvMascotas.setOnItemClickListener { _, _, position, _ ->
            val mascotaSeleccionada = adapter.getItem(position) ?: return@setOnItemClickListener
            val intent = Intent(this, DetalleMascotaActivity::class.java).apply {
                putExtra("MASCOTA_ID", mascotaSeleccionada.id)
            }
            startActivity(intent)
        }

        // Botón para abrir el formulario de registro de nueva mascota
        findViewById<Button>(R.id.btnIrAgregarMascota).setOnClickListener {
            val intent = Intent(this, AgregarMascotaActivity::class.java)
            startActivity(intent)
        }
    }

    /**
     * Se ejecuta cada vez que la pantalla vuelve a primer plano (por ejemplo,
     * después de agregar, editar o eliminar una mascota), refrescando el ListView.
     */
    override fun onResume() {
        super.onResume()
        cargarListaMascotas()
    }

    /**
     * Consulta las mascotas en SQLite mediante DatabaseHelper y actualiza el adaptador del ListView.
     */
    private fun cargarListaMascotas() {
        adapter.clear()
        adapter.addAll(dbHelper.obtenerMascotas())
        adapter.notifyDataSetChanged()
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
