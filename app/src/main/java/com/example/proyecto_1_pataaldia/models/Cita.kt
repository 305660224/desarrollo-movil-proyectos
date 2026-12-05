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
    val categoria: String = "Control",
    val latitud: Double? = null,
    val longitud: Double? = null
) {
    companion object {
        /** Clave del extra de Intent con el id de la cita seleccionada. */
        const val EXTRA_ID = "extra_cita_id"
    }
}
