package com.example.proyecto_1_pataaldia.ui.inicio

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.ui.citas.AgregarCitaActivity
import com.example.proyecto_1_pataaldia.ui.citas.CitasActivity
import com.example.proyecto_1_pataaldia.ui.mascotas.AgregarMascotaActivity
import com.example.proyecto_1_pataaldia.ui.mascotas.MascotasActivity
import com.example.proyecto_1_pataaldia.ui.vacunas.AgregarVacunaActivity
import com.example.proyecto_1_pataaldia.ui.vacunas.VacunasActivity
import com.example.proyecto_1_pataaldia.utils.NavUtils
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema

/**
 * Menú principal: descripción de la app y accesos directos (ver/agregar) a los módulos Mascotas, Vacunas y Citas.
 * Incluye la barra de navegación inferior (ver [NavUtils]).
 */
class InicioActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)
        NavUtils.setup(this, R.id.nav_inicio)
        findViewById<View>(R.id.inicioRoot).aplicarInsetsSistema()

        val btnVerMascotas = findViewById<Button>(R.id.btnVerMascotas)
        val btnAgregarMascota = findViewById<Button>(R.id.btnAgregarMascota)
        val btnVerVacunas = findViewById<Button>(R.id.btnVerVacunas)
        val btnAgregarVacuna = findViewById<Button>(R.id.btnAgregarVacuna)
        val btnVerCitas = findViewById<Button>(R.id.btnVerCitas)
        val btnAgregarCita = findViewById<Button>(R.id.btnAgregarCita)

        // Módulo Mascotas
        btnVerMascotas.setOnClickListener {
            val intent = Intent(this, MascotasActivity::class.java)
            startActivity(intent)
        }

        btnAgregarMascota.setOnClickListener {
            val intent = Intent(this, AgregarMascotaActivity::class.java)
            startActivity(intent)
        }

        // Módulo Vacunas
        btnVerVacunas.setOnClickListener {
            val intent = Intent(this, VacunasActivity::class.java)
            startActivity(intent)
        }

        btnAgregarVacuna.setOnClickListener {
            val intent = Intent(this, AgregarVacunaActivity::class.java)
            startActivity(intent)
        }

        // Módulo Citas (Agenda)
        btnVerCitas.setOnClickListener {
            val intent = Intent(this, CitasActivity::class.java)
            startActivity(intent)
        }

        btnAgregarCita.setOnClickListener {
            val intent = Intent(this, AgregarCitaActivity::class.java)
            startActivity(intent)
        }
    }
}
