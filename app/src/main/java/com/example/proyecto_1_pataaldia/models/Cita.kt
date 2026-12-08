package com.example.proyecto_1_pataaldia.models

/**
 * Modelo de una cita veterinaria.
 * Se corresponde con la tabla [com.example.proyecto_1_pataaldia.data.DatabaseHelper.TABLE_CITAS].
 *
 * @property id identificador único (0 mientras la cita aún no se ha guardado en SQLite).
 * @property motivo motivo de la cita, por ejemplo "Control anual" (columna motivo).
 * @property fechaHora fecha y hora en formato yyyy-MM-dd HH:mm (columna fecha_hora).
 *   Se guarda así porque, como texto, se ordena igual que en el calendario;
 *   en pantalla se muestra como dd/MM/yyyy y hh:mm AM/PM (ver CitaFormUtils.kt).
 * @property veterinaria nombre de la veterinaria o clínica (columna veterinaria).
 * @property categoria categoría de la cita (por defecto "Control").
 * @property latitud latitud GPS opcional de la clínica veterinaria.
 * @property longitud longitud GPS opcional de la clínica veterinaria.
 */
data class Cita(
    val id: Int = 0,
    val motivo: String,
    val fechaHora: String,
    val veterinaria: String,
    val categoria: String = CATEGORIA_CONTROL,
    val latitud: Double? = null,
    val longitud: Double? = null
) {
    /** True si la cita tiene coordenadas GPS guardadas. */
    val tieneUbicacion: Boolean get() = latitud != null && longitud != null

    companion object {
        /** Clave del extra de Intent con el id de la cita seleccionada. */
        const val EXTRA_ID = "extra_cita_id"

        /** Clave del extra de Intent con un mensaje a mostrar en un Snackbar en la agenda. */
        const val EXTRA_MENSAJE = "extra_mensaje"

        const val CATEGORIA_CONTROL = "Control"
        const val CATEGORIA_VACUNACION = "Vacunación"
        const val CATEGORIA_EMERGENCIA = "Emergencia"

        /** Opción del filtro que no restringe por categoría (no se guarda en la base de datos). */
        const val FILTRO_TODAS = "Todas"

        /** Categorías que se pueden asignar a una cita. */
        val CATEGORIAS = listOf(CATEGORIA_CONTROL, CATEGORIA_VACUNACION, CATEGORIA_EMERGENCIA)
    }
}
