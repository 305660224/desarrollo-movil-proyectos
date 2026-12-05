package com.example.proyecto_1_pataaldia.utils

import android.app.DatePickerDialog
import android.widget.EditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Formato en que se guarda y se muestra la fecha de aplicación. */
private const val FORMATO_FECHA = "dd/MM/yyyy"

/** Al tocar el campo se abre un selector de fecha y el resultado se escribe como dd/MM/yyyy. */
fun EditText.configurarSelectorFecha() {
    setOnClickListener {
        val formato = SimpleDateFormat(FORMATO_FECHA, Locale.US).apply { isLenient = false }
        val calendario = Calendar.getInstance()
        runCatching { formato.parse(text.toString().trim()) }
            .getOrNull()
            ?.let { calendario.time = it }

        val dialogo = DatePickerDialog(
            context,
            { _, anio, mes, dia ->
                val elegida = Calendar.getInstance().apply { set(anio, mes, dia) }
                setText(formato.format(elegida.time))
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH)
        )
        // Una vacuna ya aplicada no puede tener fecha futura.
        dialogo.datePicker.maxDate = System.currentTimeMillis()
        dialogo.show()
    }
}

/**
 * Valida los campos obligatorios del formulario de vacunas (nombre y fecha).
 * Marca con error los que estén vacíos y devuelve true solo si ambos están completos.
 */
fun validarCamposVacuna(tilNombre: TextInputLayout, tilFecha: TextInputLayout): Boolean {
    var valido = true

    if (tilNombre.editText?.text.isNullOrBlank()) {
        tilNombre.error = "El nombre de la vacuna es obligatorio"
        valido = false
    } else {
        tilNombre.error = null
    }

    if (tilFecha.editText?.text.isNullOrBlank()) {
        tilFecha.error = "La fecha de aplicación es obligatoria"
        valido = false
    } else {
        tilFecha.error = null
    }

    return valido
}
