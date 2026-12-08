package com.example.proyecto_1_pataaldia.utils

import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.ui.citas.CitasActivity
import com.example.proyecto_1_pataaldia.ui.inicio.InicioActivity
import com.example.proyecto_1_pataaldia.ui.mascotas.MascotasActivity
import com.example.proyecto_1_pataaldia.ui.vacunas.VacunasActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * Configura la barra de navegación inferior (Inicio / Mascotas / Vacunas / Citas).
 * Cada pantalla principal la incluye con `<include layout="@layout/include_bottom_nav"/>`
 * y llama a [setup] indicando cuál pestaña le corresponde.
 *
 * Para no crear pantallas repetidas al alternar pestañas:
 * - Se usan FLAG_ACTIVITY_CLEAR_TOP + FLAG_ACTIVITY_SINGLE_TOP: si la pantalla ya existe
 *   en la pila se reutiliza en lugar de abrir otra copia.
 * - Se ignoran los toques repetidos muy seguidos (doble toque).
 * - Tocar la pestaña en la que ya se está no hace nada.
 */
object NavUtils {

    /** Tiempo mínimo entre dos navegaciones, para que un doble toque no abra dos pantallas. */
    private const val TIEMPO_MINIMO_MS = 500L
    private var ultimaNavegacion = 0L

    /** Marca [selectedId] como pestaña activa y navega a la pantalla elegida al tocar otra. */
    fun setup(activity: Activity, selectedId: Int) {
        val nav = activity.findViewById<BottomNavigationView>(R.id.bottomNav) ?: return
        nav.selectedItemId = selectedId

        // Tocar de nuevo la pestaña actual no abre nada
        nav.setOnItemReselectedListener { }

        nav.setOnItemSelectedListener { item ->
            if (item.itemId == selectedId) return@setOnItemSelectedListener true
            val destino = when (item.itemId) {
                R.id.nav_mascotas -> MascotasActivity::class.java
                R.id.nav_vacunas -> VacunasActivity::class.java
                R.id.nav_citas -> CitasActivity::class.java
                else -> InicioActivity::class.java
            }
            if (!abrirPantalla(activity, destino)) return@setOnItemSelectedListener false

            // Entre pestañas que no son Inicio se reemplaza la pantalla, así "Atrás" regresa a Inicio
            if (selectedId != R.id.nav_inicio && item.itemId != R.id.nav_inicio) activity.finish()
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(0, 0)

            // Se devuelve false para que esta pantalla conserve su pestaña marcada;
            // la pantalla de destino marca la suya al abrirse.
            false
        }
    }

    /**
     * Abre [destino] reutilizando la instancia si ya está en la pila (no crea duplicados).
     * También lo usan los botones de Inicio ("Ver mascotas", "Ver vacunas", etc.).
     *
     * @return false si se ignoró por ser un toque repetido.
     */
    fun abrirPantalla(activity: Activity, destino: Class<out Activity>): Boolean {
        val ahora = SystemClock.elapsedRealtime()
        if (ahora - ultimaNavegacion < TIEMPO_MINIMO_MS) return false
        ultimaNavegacion = ahora

        val intent = Intent(activity, destino)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        activity.startActivity(intent)
        return true
    }
}
