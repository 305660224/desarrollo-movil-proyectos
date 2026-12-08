package com.example.proyecto_1_pataaldia.utils

import android.app.Activity
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doOnTextChanged
import com.example.proyecto_1_pataaldia.R
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout

/*
 * Funciones de interfaz reutilizables por todos los módulos (Mascotas, Vacunas, Citas e Inicio).
 * La idea es no repetir el mismo código en cada Activity: insets del sistema,
 * limpieza de errores en los formularios y mensajes con Snackbar.
 */

// ---------------------------------------------------------------------------------------------
// Insets del sistema (barra de estado, barra de navegación, recorte de cámara y teclado)
// ---------------------------------------------------------------------------------------------

/**
 * Ajusta el padding de la vista para que el contenido no quede debajo de las barras del sistema,
 * del recorte de la cámara (al rotar el teléfono) ni del teclado.
 * Se suma al padding que la vista ya trae en el XML, así no se pierde el espaciado del diseño.
 *
 * @param incluirTeclado si es true también deja espacio para el teclado (formularios).
 */
fun View.aplicarInsetsSistema(incluirTeclado: Boolean = true) {
    val paddingInicial = intArrayOf(paddingLeft, paddingTop, paddingRight, paddingBottom)
    ViewCompat.setOnApplyWindowInsetsListener(this) { vista, insets ->
        var tipos = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        if (incluirTeclado) tipos = tipos or WindowInsetsCompat.Type.ime()
        val barras = insets.getInsets(tipos)
        vista.setPadding(
            paddingInicial[0] + barras.left,
            paddingInicial[1] + barras.top,
            paddingInicial[2] + barras.right,
            paddingInicial[3] + barras.bottom
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

// ---------------------------------------------------------------------------------------------
// Errores en formularios (TextInputLayout)
// ---------------------------------------------------------------------------------------------

/** Quita el mensaje de error del TextInputLayout en cuanto el usuario modifica el texto. */
fun TextInputLayout.limpiarErrorAlEscribir() {
    editText?.doOnTextChanged { _, _, _, _ -> error = null }
}

/** Aplica [limpiarErrorAlEscribir] a varios campos de una sola vez. */
fun limpiarErroresAlEscribir(vararg campos: TextInputLayout) {
    campos.forEach { it.limpiarErrorAlEscribir() }
}

/** Quita de inmediato el error de todos los campos (por ejemplo, antes de volver a validar). */
fun limpiarErrores(vararg campos: TextInputLayout) {
    campos.forEach { it.error = null }
}

// ---------------------------------------------------------------------------------------------
// Snackbar estándar
// ---------------------------------------------------------------------------------------------

/**
 * Muestra un Snackbar con el mismo estilo en toda la app.
 * Si la pantalla tiene la barra de navegación inferior, el mensaje aparece encima de ella
 * para que no la tape.
 */
fun View.mostrarSnackbar(mensaje: CharSequence, duracion: Int = Snackbar.LENGTH_LONG) {
    val snackbar = Snackbar.make(this, mensaje, duracion)
    rootView.findViewById<View>(R.id.bottomNav)?.let { snackbar.anchorView = it }
    snackbar.show()
}

/** Atajo para usar el Snackbar estándar directamente desde una Activity. */
fun Activity.mostrarSnackbar(mensaje: CharSequence, duracion: Int = Snackbar.LENGTH_LONG) {
    findViewById<View>(android.R.id.content).mostrarSnackbar(mensaje, duracion)
}
