package com.example.proyecto_1_pataaldia.utils

import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import com.example.proyecto_1_pataaldia.models.Mascota

/**
 * Configura el menú desplegable de especies (Perro, Gato, Ave, Conejo, Pez, Otro)
 * y, si se indica, precarga un valor inicial (al editar una mascota).
 */
fun AutoCompleteTextView.configurarSelectorEspecie(valorInicial: String? = null) {
    val adaptador = ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, Mascota.ESPECIES_FORMULARIO)
    setAdapter(adaptador)
    val especie = especieDelMenu(valorInicial)
    if (especie != null) {
        // false = no filtrar la lista del menú con este texto (así siempre se ven todas las opciones).
        setText(especie, false)
    }
}

/**
 * Devuelve la especie tal como aparece en el menú, sin importar mayúsculas ("perro" -> "Perro").
 * Si es una especie escrita antes de existir el menú (por ejemplo "Hámster"), se conserva tal cual
 * para no perder el dato. Devuelve null si está vacía.
 */
fun especieDelMenu(especie: String?): String? {
    val limpia = especie?.trim().orEmpty()
    if (limpia.isEmpty()) return null
    return Mascota.ESPECIES_FORMULARIO.firstOrNull { it.equals(limpia, ignoreCase = true) } ?: limpia
}
