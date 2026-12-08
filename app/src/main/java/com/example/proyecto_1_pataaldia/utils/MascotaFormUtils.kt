package com.example.proyecto_1_pataaldia.utils

import android.app.Activity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import com.example.proyecto_1_pataaldia.models.Mascota
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout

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

// ---------------------------------------------------------------------------------------------
// Validaciones del formulario (Agregar y Editar usan las mismas reglas)
// ---------------------------------------------------------------------------------------------

/** Límites razonables para detectar datos mal escritos. */
private const val LARGO_MAXIMO_NOMBRE = 40
private const val EDAD_MAXIMA = 40
private const val PESO_MAXIMO_KG = 200.0

/** Datos del formulario ya revisados y convertidos a su tipo (texto, entero, decimal). */
data class DatosMascotaValidados(
    val nombre: String,
    val especie: String,
    val edad: Int,
    val peso: Double
)

/**
 * Revisa los campos del formulario de mascota y marca en rojo los que tengan error:
 * - Nombre: obligatorio, con letras y de máximo 40 caracteres.
 * - Especie: obligatoria (se elige en el menú).
 * - Edad: obligatoria, número entero POSITIVO (mayor que 0) y de máximo 40 años.
 * - Peso: opcional; si se escribe, debe ser un número POSITIVO (mayor que 0) de máximo 200 kg.
 *   Acepta coma o punto decimal (12,5 o 12.5).
 *
 * @return los datos listos para guardar, o null si algún campo tiene error
 *   (en ese caso se pone el cursor en el primer campo con error).
 */
fun validarFormularioMascota(
    tilNombre: TextInputLayout,
    tilEspecie: TextInputLayout,
    tilEdad: TextInputLayout,
    tilPeso: TextInputLayout
): DatosMascotaValidados? {
    val nombre = tilNombre.editText?.text?.toString()?.trim().orEmpty()
    val especie = tilEspecie.editText?.text?.toString()?.trim().orEmpty()
    val edadTexto = tilEdad.editText?.text?.toString()?.trim().orEmpty()
    val pesoTexto = tilPeso.editText?.text?.toString()?.trim().orEmpty().replace(',', '.')

    // Nombre
    tilNombre.error = when {
        nombre.isEmpty() -> "El nombre de la mascota es obligatorio"
        nombre.none { it.isLetter() } -> "El nombre debe contener letras"
        nombre.length > LARGO_MAXIMO_NOMBRE -> "Máximo $LARGO_MAXIMO_NOMBRE caracteres"
        else -> null
    }

    // Especie
    tilEspecie.error = if (especie.isEmpty()) "Elige la especie en el menú" else null

    // Edad: entero positivo
    val edadNumero = edadTexto.toIntOrNull()
    val edad = edadNumero ?: 0
    tilEdad.error = when {
        edadTexto.isEmpty() -> "La edad es obligatoria"
        edadNumero == null -> "Escribe la edad en años, sin decimales"
        edad <= 0 -> "La edad debe ser mayor que 0"
        edad > EDAD_MAXIMA -> "Revisa la edad (máximo $EDAD_MAXIMA años)"
        else -> null
    }

    // Peso: opcional, pero si se escribe debe ser positivo
    // Si no es un número válido queda como NaN ("no es un número").
    val peso = if (pesoTexto.isEmpty()) 0.0 else pesoTexto.toDoubleOrNull() ?: Double.NaN
    tilPeso.error = when {
        pesoTexto.isEmpty() -> null
        peso.isNaN() || peso.isInfinite() -> "Escribe un número, ej. 12.5"
        peso <= 0.0 -> "El peso debe ser mayor que 0"
        peso > PESO_MAXIMO_KG -> "Revisa el peso (máximo ${PESO_MAXIMO_KG.toInt()} kg)"
        else -> null
    }

    // Si hay errores, se enfoca el primer campo marcado y no se guarda.
    val primerError = listOf(tilNombre, tilEspecie, tilEdad, tilPeso).firstOrNull { it.error != null }
    if (primerError != null) {
        primerError.editText?.requestFocus()
        return null
    }

    return DatosMascotaValidados(
        nombre = nombre,
        especie = especie,
        edad = edad,
        peso = peso
    )
}

/** Peso para mostrar o precargar: 12.0 -> "12", 12.5 -> "12.5", 0 -> "" (no registrado). */
fun formatearPesoMascota(peso: Double): String = when {
    peso <= 0.0 -> ""
    peso % 1.0 == 0.0 -> peso.toInt().toString()
    else -> peso.toString()
}

// ---------------------------------------------------------------------------------------------
// Snackbar al guardar, editar o eliminar
// ---------------------------------------------------------------------------------------------

/**
 * Clave del extra del Intent con el mensaje de confirmación.
 * Al guardar, editar o eliminar, la pantalla se cierra; por eso el mensaje se envía
 * a la pantalla a la que se regresa, que lo muestra en un Snackbar.
 */
const val EXTRA_MENSAJE_MASCOTA = "extra_mensaje_mascota"

/**
 * Si el Intent de esta pantalla trae un mensaje de confirmación, lo muestra en un Snackbar
 * y lo borra del Intent para que no se repita.
 *
 * @param vista vista de la pantalla donde se muestra el Snackbar.
 * @param anclaje vista sobre la cual aparece el Snackbar (por ejemplo, el botón inferior), opcional.
 */
fun Activity.mostrarMensajePendiente(vista: View, anclaje: View? = null) {
    val mensaje = intent?.getStringExtra(EXTRA_MENSAJE_MASCOTA) ?: return
    intent.removeExtra(EXTRA_MENSAJE_MASCOTA)
    val snackbar = Snackbar.make(vista, mensaje, Snackbar.LENGTH_LONG)
    if (anclaje != null) snackbar.anchorView = anclaje
    snackbar.show()
}
