package com.example.proyecto_1_pataaldia.models

/**
 * Clase de datos (Data Class) que modela el registro de una Mascota
 * dentro del sistema PataAlDía.
 * Se corresponde con la tabla [com.example.proyecto_1_pataaldia.data.DatabaseHelper.TABLE_MASCOTAS].
 *
 * @property id Identificador único autogenerado en SQLite (por defecto 0 antes de insertar).
 * @property nombre Nombre de la mascota (obligatorio).
 * @property especie Especie de la mascota, ej. Perro, Gato, Ave (obligatorio).
 * @property edad Edad de la mascota en años (obligatorio).
 * @property peso Peso de la mascota en kilogramos.
 * @property notas Observaciones o notas adicionales sobre la mascota.
 * @property fotoUri Ruta opcional de la fotografía capturada con la cámara
 *   (archivo guardado en el almacenamiento interno de la app, columna foto_uri).
 *   Es null cuando la mascota no tiene foto.
 */
data class Mascota(
    val id: Int = 0,
    val nombre: String,
    val especie: String,
    val edad: Int,
    val peso: Double,
    val notas: String,
    val fotoUri: String? = null
) {
    /** true si la mascota tiene una fotografía asociada. */
    val tieneFoto: Boolean
        get() = !fotoUri.isNullOrBlank()

    companion object {
        /** Clave del extra de Intent con el id de la mascota seleccionada. */
        const val EXTRA_ID = "MASCOTA_ID"

        /** Categoría del filtro que muestra todas las mascotas (no filtra por especie). */
        const val CATEGORIA_TODAS = "Todas"

        /** Categoría del filtro que agrupa las especies que no son Perro, Gato ni Ave. */
        const val CATEGORIA_OTRO = "Otro"

        /** Especies con categoría propia en el filtro. */
        val ESPECIES_PRINCIPALES = listOf("Perro", "Gato", "Ave")

        /** Opciones del selector de categorías, en el orden en que se muestran. */
        val CATEGORIAS = listOf(CATEGORIA_TODAS) + ESPECIES_PRINCIPALES + CATEGORIA_OTRO

        /**
         * Opciones del menú desplegable "Especie" en Agregar y Editar.
         * Conejo, Pez y Otro aparecen en la categoría "Otro" del filtro del listado.
         */
        val ESPECIES_FORMULARIO = ESPECIES_PRINCIPALES + listOf("Conejo", "Pez", CATEGORIA_OTRO)
    }
}
