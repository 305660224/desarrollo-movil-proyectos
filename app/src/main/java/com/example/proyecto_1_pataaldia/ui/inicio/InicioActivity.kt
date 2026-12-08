package com.example.proyecto_1_pataaldia.ui.inicio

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
 * Tiene dos diseños: layout/activity_inicio.xml (vertical) y layout-land/activity_inicio.xml (horizontal),
 * con los mismos ids, por eso este código sirve para los dos.
 */
class InicioActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inicio)
        NavUtils.setup(this, R.id.nav_inicio)
        findViewById<View>(R.id.inicioRoot).aplicarInsetsSistema(incluirTeclado = false)

        val btnVerMascotas = findViewById<Button>(R.id.btnVerMascotas)
        val btnAgregarMascota = findViewById<Button>(R.id.btnAgregarMascota)
        val btnVerVacunas = findViewById<Button>(R.id.btnVerVacunas)
        val btnAgregarVacuna = findViewById<Button>(R.id.btnAgregarVacuna)
        val btnVerCitas = findViewById<Button>(R.id.btnVerCitas)
        val btnAgregarCita = findViewById<Button>(R.id.btnAgregarCita)

        // Se abre con NavUtils.abrirPantalla para no crear pantallas repetidas con un doble toque

        // Módulo Mascotas
        btnVerMascotas.setOnClickListener {
            NavUtils.abrirPantalla(this, MascotasActivity::class.java)
        }

        btnAgregarMascota.setOnClickListener {
            NavUtils.abrirPantalla(this, AgregarMascotaActivity::class.java)
        }

        // Módulo Vacunas
        btnVerVacunas.setOnClickListener {
            NavUtils.abrirPantalla(this, VacunasActivity::class.java)
        }

        btnAgregarVacuna.setOnClickListener {
            NavUtils.abrirPantalla(this, AgregarVacunaActivity::class.java)
        }

        // Módulo Citas (Agenda)
        btnVerCitas.setOnClickListener {
            NavUtils.abrirPantalla(this, CitasActivity::class.java)
        }

        btnAgregarCita.setOnClickListener {
            NavUtils.abrirPantalla(this, AgregarCitaActivity::class.java)
        }
    }
}
