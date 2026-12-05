package com.example.proyecto_1_pataaldia.utils

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doOnTextChanged
import com.google.android.material.textfield.TextInputLayout

/** Ajusta el padding de la vista para que no quede debajo de las barras del sistema ni del teclado. */
fun View.aplicarInsetsSistema() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { vista, insets ->
        val barras = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        )
        vista.setPadding(barras.left, barras.top, barras.right, barras.bottom)
        insets
    }
}

/** Quita el mensaje de error del TextInputLayout en cuanto el usuario modifica el texto. */
fun TextInputLayout.limpiarErrorAlEscribir() {
    editText?.doOnTextChanged { _, _, _, _ -> error = null }
}
