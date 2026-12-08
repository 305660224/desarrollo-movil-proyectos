package com.example.proyecto_1_pataaldia.ui.mascotas

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.adapters.MascotaAdapter
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.utils.NavUtils
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema

/**
 * Pantalla principal del Módulo de Mascotas.
 * Consulta las mascotas guardadas en SQLite y las muestra en un RecyclerView (tarjetas con foto),
 * actualizándose automáticamente en onResume() y permitiendo navegar al detalle o al formulario de registro.
 */
class MascotasActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: MascotaAdapter
    private lateinit var rvMascotas: RecyclerView
    private lateinit var tvSinMascotas: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mascotas)
        NavUtils.setup(this, R.id.nav_mascotas)
        findViewById<View>(R.id.mascotasRoot).aplicarInsetsSistema()

        dbHelper = DatabaseHelper(this)
        rvMascotas = findViewById(R.id.rvMascotas)
        tvSinMascotas = findViewById(R.id.tvSinMascotas)

        // Al tocar una tarjeta se abre DetalleMascotaActivity enviando el ID de la mascota.
        adapter = MascotaAdapter { mascota ->
            val intent = Intent(this, DetalleMascotaActivity::class.java)
            intent.putExtra(Mascota.EXTRA_ID, mascota.id)
            startActivity(intent)
        }

        // El LayoutManager decide cómo se acomodan las tarjetas: una debajo de otra (lista vertical).
        rvMascotas.layoutManager = LinearLayoutManager(this)
        rvMascotas.adapter = adapter

        // Botón para abrir el formulario de registro de nueva mascota
        findViewById<Button>(R.id.btnIrAgregarMascota).setOnClickListener {
            startActivity(Intent(this, AgregarMascotaActivity::class.java))
        }
    }

    /**
     * Se ejecuta cada vez que la pantalla vuelve a primer plano (por ejemplo,
     * después de agregar, editar o eliminar una mascota), refrescando el RecyclerView.
     */
    override fun onResume() {
        super.onResume()
        cargarListaMascotas()
    }

    /**
     * Consulta las mascotas en SQLite, las entrega al adaptador y,
     * si no hay ninguna, muestra el mensaje de lista vacía en lugar del RecyclerView.
     */
    private fun cargarListaMascotas() {
        val mascotas = dbHelper.obtenerMascotas()
        adapter.actualizarLista(mascotas)

        val hayMascotas = mascotas.isNotEmpty()
        rvMascotas.visibility = if (hayMascotas) View.VISIBLE else View.GONE
        tvSinMascotas.visibility = if (hayMascotas) View.GONE else View.VISIBLE
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
