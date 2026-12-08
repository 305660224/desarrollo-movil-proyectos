package com.example.proyecto_1_pataaldia.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.models.Vacuna
import java.util.Locale

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    companion object {
        private const val DATABASE_NAME = "PataAlDia.db"
        private const val DATABASE_VERSION = 2

        // Tabla Mascotas
        const val TABLE_MASCOTAS = "Mascotas"
        const val COL_MASCOTA_ID = "id"
        const val COL_MASCOTA_NOMBRE = "nombre"
        const val COL_MASCOTA_ESPECIE = "especie"
        const val COL_MASCOTA_EDAD = "edad"
        const val COL_MASCOTA_PESO = "peso"
        const val COL_MASCOTA_NOTAS = "notas"
        const val COL_MASCOTA_FOTO_URI = "foto_uri"

        // Tabla Vacunas
        const val TABLE_VACUNAS = "Vacunas"
        const val COL_VACUNA_ID = "id"
        const val COL_VACUNA_NOMBRE = "nombre_vacuna"
        const val COL_VACUNA_FECHA = "fecha_aplicacion"
        const val COL_VACUNA_NOTAS = "notas"
        const val COL_VACUNA_CATEGORIA = "categoria"

        // Tabla Citas
        const val TABLE_CITAS = "Citas"
        const val COL_CITA_ID = "id"
        const val COL_CITA_MOTIVO = "motivo"
        const val COL_CITA_FECHA_HORA = "fecha_hora"
        const val COL_CITA_VETERINARIA = "veterinaria"
        const val COL_CITA_CATEGORIA = "categoria"
        const val COL_CITA_LATITUD = "latitud"
        const val COL_CITA_LONGITUD = "longitud"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTableMascotas = """
            CREATE TABLE $TABLE_MASCOTAS (
                $COL_MASCOTA_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_MASCOTA_NOMBRE TEXT NOT NULL,
                $COL_MASCOTA_ESPECIE TEXT NOT NULL,
                $COL_MASCOTA_EDAD INTEGER,
                $COL_MASCOTA_PESO REAL,
                $COL_MASCOTA_NOTAS TEXT,
                $COL_MASCOTA_FOTO_URI TEXT
            )
        """.trimIndent()

        val createTableVacunas = """
            CREATE TABLE $TABLE_VACUNAS (
                $COL_VACUNA_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_VACUNA_NOMBRE TEXT NOT NULL,
                $COL_VACUNA_FECHA TEXT NOT NULL,
                $COL_VACUNA_NOTAS TEXT,
                $COL_VACUNA_CATEGORIA TEXT NOT NULL DEFAULT 'Vacuna'
            )
        """.trimIndent()

        val createTableCitas = """
            CREATE TABLE $TABLE_CITAS (
                $COL_CITA_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CITA_MOTIVO TEXT NOT NULL,
                $COL_CITA_FECHA_HORA TEXT NOT NULL,
                $COL_CITA_VETERINARIA TEXT NOT NULL,
                $COL_CITA_CATEGORIA TEXT NOT NULL DEFAULT 'Control',
                $COL_CITA_LATITUD REAL,
                $COL_CITA_LONGITUD REAL
            )
        """.trimIndent()

        db.execSQL(createTableMascotas)
        db.execSQL(createTableVacunas)
        db.execSQL(createTableCitas)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MASCOTAS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_VACUNAS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CITAS")
        onCreate(db)
    }

    // CRUD Mascotas

    private val tagMascotas = "DatabaseHelper.Mascotas"

    /**
     * a) Inserta un nuevo registro de mascota en la tabla Mascotas.
     * @param mascota Objeto Mascota con los datos a registrar.
     * @return true si la inserción fue exitosa, false en caso de error.
     */
    fun insertarMascota(mascota: Mascota): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COL_MASCOTA_NOMBRE, mascota.nombre)
            put(COL_MASCOTA_ESPECIE, mascota.especie)
            put(COL_MASCOTA_EDAD, mascota.edad)
            put(COL_MASCOTA_PESO, mascota.peso)
            put(COL_MASCOTA_NOTAS, mascota.notas)
            if (mascota.fotoUri != null) {
                put(COL_MASCOTA_FOTO_URI, mascota.fotoUri)
            } else {
                putNull(COL_MASCOTA_FOTO_URI)
            }
        }
        val resultado = db.insert(TABLE_MASCOTAS, null, values)
        db.close()
        return resultado != -1L
    }

    /**
     * b) Obtiene todos los registros de mascotas almacenados en la base de datos.
     * @return Lista de objetos Mascota (las más recientes primero).
     */
    fun obtenerMascotas(): List<Mascota> {
        val listaMascotas = mutableListOf<Mascota>()
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_MASCOTAS ORDER BY $COL_MASCOTA_ID DESC", null)

        if (cursor.moveToFirst()) {
            do {
                listaMascotas.add(cursor.aMascota())
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return listaMascotas
    }

    /**
     * b.2) Consulta combinada: aplica AL MISMO TIEMPO la búsqueda por nombre y el filtro por categoría (especie).
     *
     * - Nombre: búsqueda parcial con LIKE e insensible a mayúsculas/minúsculas
     *   ("to" encuentra a "Toby" y a "Pinto"). Si [textoBusqueda] está vacío, no filtra por nombre.
     * - Categoría: "Todas" no filtra; "Perro", "Gato" o "Ave" filtran por esa especie;
     *   "Otro" agrupa todas las especies que no son Perro, Gato ni Ave (conejo, pez, reptil, etc.).
     *   La especie se compara sin importar mayúsculas ni espacios al inicio o al final.
     *
     * Los valores del usuario se pasan como argumentos (?) y no pegados al SQL, para evitar inyección SQL.
     *
     * @param textoBusqueda texto escrito en el buscador.
     * @param categoria categoría elegida en el selector (ver [Mascota.CATEGORIAS]).
     * @return Lista de mascotas que cumplen ambos criterios (las más recientes primero).
     */
    fun obtenerMascotasFiltradas(textoBusqueda: String, categoria: String): List<Mascota> {
        val listaMascotas = mutableListOf<Mascota>()
        val condiciones = mutableListOf<String>()
        val argumentos = mutableListOf<String>()

        // 1. Búsqueda por nombre (LIKE). Se escapan % y _ para que se busquen como texto normal.
        val textoLimpio = textoBusqueda.trim()
        if (textoLimpio.isNotEmpty()) {
            val textoEscapado = textoLimpio.lowercase(Locale.getDefault())
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            condiciones.add("LOWER($COL_MASCOTA_NOMBRE) LIKE ? ESCAPE '\\'")
            argumentos.add("%$textoEscapado%")
        }

        // 2. Filtro por categoría (especie).
        val especieColumna = "LOWER(TRIM($COL_MASCOTA_ESPECIE))"
        when {
            categoria.isBlank() || categoria == Mascota.CATEGORIA_TODAS -> Unit // sin filtro

            categoria == Mascota.CATEGORIA_OTRO -> {
                // Todas las especies que NO son las principales: NOT IN (?, ?, ?)
                val marcadores = Mascota.ESPECIES_PRINCIPALES.joinToString(", ") { "?" }
                condiciones.add("$especieColumna NOT IN ($marcadores)")
                Mascota.ESPECIES_PRINCIPALES.forEach { argumentos.add(it.lowercase(Locale.getDefault())) }
            }

            else -> {
                condiciones.add("$especieColumna = ?")
                argumentos.add(categoria.trim().lowercase(Locale.getDefault()))
            }
        }

        // 3. Se unen las condiciones con AND para que ambos filtros trabajen juntos.
        val selection = if (condiciones.isEmpty()) null else condiciones.joinToString(" AND ")
        val selectionArgs = if (argumentos.isEmpty()) null else argumentos.toTypedArray()

        try {
            readableDatabase.query(
                TABLE_MASCOTAS,
                null,
                selection,
                selectionArgs,
                null,
                null,
                "$COL_MASCOTA_ID DESC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    listaMascotas.add(cursor.aMascota())
                }
            }
        } catch (e: SQLException) {
            Log.e(tagMascotas, "Error al consultar las mascotas filtradas", e)
        }
        return listaMascotas
    }

    /**
     * c) Consulta y retorna una mascota específica según su ID primario.
     * @param id Identificador único de la mascota.
     * @return Objeto Mascota si se encuentra, o null si no existe.
     */
    fun obtenerMascotaPorId(id: Int): Mascota? {
        val db = this.readableDatabase
        val cursor = db.query(
            TABLE_MASCOTAS,
            null,
            "$COL_MASCOTA_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        )

        var mascota: Mascota? = null
        if (cursor.moveToFirst()) {
            mascota = cursor.aMascota()
        }
        cursor.close()
        db.close()
        return mascota
    }

    /**
     * d) Actualiza los datos de una mascota existente sin duplicar el registro.
     * @param mascota Objeto Mascota con el ID original y los datos actualizados.
     * @return Número de filas afectadas (1 si se actualizó correctamente, 0 si no).
     */
    fun actualizarMascota(mascota: Mascota): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COL_MASCOTA_NOMBRE, mascota.nombre)
            put(COL_MASCOTA_ESPECIE, mascota.especie)
            put(COL_MASCOTA_EDAD, mascota.edad)
            put(COL_MASCOTA_PESO, mascota.peso)
            put(COL_MASCOTA_NOTAS, mascota.notas)
            if (mascota.fotoUri != null) {
                put(COL_MASCOTA_FOTO_URI, mascota.fotoUri)
            } else {
                putNull(COL_MASCOTA_FOTO_URI)
            }
        }
        val filasAfectadas = db.update(
            TABLE_MASCOTAS,
            values,
            "$COL_MASCOTA_ID = ?",
            arrayOf(mascota.id.toString())
        )
        db.close()
        return filasAfectadas
    }

    /**
     * e) Elimina físicamente un registro de mascota de la base de datos por su ID.
     * @param id Identificador único de la mascota a eliminar.
     * @return Número de filas eliminadas (1 si fue exitoso, 0 si no se encontró).
     */
    fun eliminarMascota(id: Int): Int {
        val db = this.writableDatabase
        val filasEliminadas = db.delete(
            TABLE_MASCOTAS,
            "$COL_MASCOTA_ID = ?",
            arrayOf(id.toString())
        )
        db.close()
        return filasEliminadas
    }

    /**
     * Convierte la fila actual del cursor en un objeto Mascota (incluida la ruta de la foto).
     * Lo usan todas las consultas de mascotas para no repetir el mismo código.
     */
    private fun Cursor.aMascota(): Mascota {
        val idxFoto = getColumnIndexOrThrow(COL_MASCOTA_FOTO_URI)
        return Mascota(
            id = getInt(getColumnIndexOrThrow(COL_MASCOTA_ID)),
            nombre = getString(getColumnIndexOrThrow(COL_MASCOTA_NOMBRE)),
            especie = getString(getColumnIndexOrThrow(COL_MASCOTA_ESPECIE)),
            edad = getInt(getColumnIndexOrThrow(COL_MASCOTA_EDAD)),
            peso = getDouble(getColumnIndexOrThrow(COL_MASCOTA_PESO)),
            notas = getString(getColumnIndexOrThrow(COL_MASCOTA_NOTAS)) ?: "",
            fotoUri = if (isNull(idxFoto)) null else getString(idxFoto)
        )
    }

    // CRUD Vacunas

    private val tagVacunas = "DatabaseHelper.Vacunas"

    /** CREATE: inserta una vacuna. Devuelve el id generado, o -1 si ocurrió un error. */
    fun insertarVacuna(vacuna: Vacuna): Long {
        return try {
            val valores = ContentValues().apply {
                put(COL_VACUNA_NOMBRE, vacuna.nombre)
                put(COL_VACUNA_FECHA, vacuna.fechaAplicacion)
                put(COL_VACUNA_NOTAS, vacuna.notas)
                put(COL_VACUNA_CATEGORIA, vacuna.categoria)
            }
            writableDatabase.insertOrThrow(TABLE_VACUNAS, null, valores)
        } catch (e: SQLException) {
            Log.e(tagVacunas, "Error al insertar la vacuna", e)
            -1L
        }
    }

    /** READ (lista): devuelve todas las vacunas, las más recientes primero. */
    fun obtenerVacunas(): List<Vacuna> {
        val vacunas = mutableListOf<Vacuna>()
        try {
            readableDatabase.query(
                TABLE_VACUNAS, null, null, null, null, null, "$COL_VACUNA_ID DESC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    vacunas.add(cursor.aVacuna())
                }
            }
        } catch (e: SQLException) {
            Log.e(tagVacunas, "Error al consultar las vacunas", e)
        }
        return vacunas
    }

    /** READ (detalle): devuelve la vacuna con ese id, o null si no existe o hubo un error. */
    fun obtenerVacunaPorId(id: Int): Vacuna? {
        return try {
            readableDatabase.query(
                TABLE_VACUNAS, null, "$COL_VACUNA_ID = ?", arrayOf(id.toString()),
                null, null, null
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.aVacuna() else null
            }
        } catch (e: SQLException) {
            Log.e(tagVacunas, "Error al consultar la vacuna $id", e)
            null
        }
    }

    /** UPDATE: modifica la vacuna con el mismo id. Devuelve filas afectadas (0 si no existe, -1 si hubo error). */
    fun actualizarVacuna(vacuna: Vacuna): Int {
        return try {
            val valores = ContentValues().apply {
                put(COL_VACUNA_NOMBRE, vacuna.nombre)
                put(COL_VACUNA_FECHA, vacuna.fechaAplicacion)
                put(COL_VACUNA_NOTAS, vacuna.notas)
                put(COL_VACUNA_CATEGORIA, vacuna.categoria)
            }
            writableDatabase.update(
                TABLE_VACUNAS, valores, "$COL_VACUNA_ID = ?", arrayOf(vacuna.id.toString())
            )
        } catch (e: SQLException) {
            Log.e(tagVacunas, "Error al actualizar la vacuna ${vacuna.id}", e)
            -1
        }
    }

    /** DELETE: elimina la vacuna con ese id. Devuelve filas afectadas (0 si no existe, -1 si hubo error). */
    fun eliminarVacuna(id: Int): Int {
        return try {
            writableDatabase.delete(TABLE_VACUNAS, "$COL_VACUNA_ID = ?", arrayOf(id.toString()))
        } catch (e: SQLException) {
            Log.e(tagVacunas, "Error al eliminar la vacuna $id", e)
            -1
        }
    }

    /** Convierte la fila actual del cursor en un objeto Vacuna. */
    private fun Cursor.aVacuna(): Vacuna = Vacuna(
        id = getInt(getColumnIndexOrThrow(COL_VACUNA_ID)),
        nombre = getString(getColumnIndexOrThrow(COL_VACUNA_NOMBRE)),
        fechaAplicacion = getString(getColumnIndexOrThrow(COL_VACUNA_FECHA)),
        notas = getString(getColumnIndexOrThrow(COL_VACUNA_NOTAS)) ?: "",
        categoria = getString(getColumnIndexOrThrow(COL_VACUNA_CATEGORIA)) ?: "Vacuna"
    )

    // CRUD Citas

    private val tagCitas = "DatabaseHelper.Citas"

    /** CREATE: inserta una cita. Devuelve el id generado, o -1 si ocurrió un error. */
    fun insertarCita(cita: Cita): Long {
        return try {
            val valores = ContentValues().apply {
                put(COL_CITA_MOTIVO, cita.motivo)
                put(COL_CITA_FECHA_HORA, cita.fechaHora)
                put(COL_CITA_VETERINARIA, cita.veterinaria)
                put(COL_CITA_CATEGORIA, cita.categoria)
                if (cita.latitud != null) put(COL_CITA_LATITUD, cita.latitud) else putNull(COL_CITA_LATITUD)
                if (cita.longitud != null) put(COL_CITA_LONGITUD, cita.longitud) else putNull(COL_CITA_LONGITUD)
            }
            writableDatabase.insertOrThrow(TABLE_CITAS, null, valores)
        } catch (e: SQLException) {
            Log.e(tagCitas, "Error al insertar la cita", e)
            -1L
        }
    }

    /** READ (lista): devuelve todas las citas ordenadas por fecha y hora (de la más antigua a la más lejana). */
    fun obtenerCitas(): List<Cita> {
        val citas = mutableListOf<Cita>()
        try {
            readableDatabase.query(
                TABLE_CITAS, null, null, null, null, null, "$COL_CITA_FECHA_HORA ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    citas.add(cursor.aCita())
                }
            }
        } catch (e: SQLException) {
            Log.e(tagCitas, "Error al consultar las citas", e)
        }
        return citas
    }

    /**
     * READ (filtrada): consulta en SQLite aplicando simultáneamente búsqueda parcial
     * insensible a mayúsculas/minúsculas (en motivo o veterinaria) y filtro por categoría.
     */
    fun obtenerCitasFiltradas(textoBusqueda: String, categoria: String): List<Cita> {
        val citas = mutableListOf<Cita>()
        val condiciones = mutableListOf<String>()
        val argumentos = mutableListOf<String>()

        val textoLimpio = textoBusqueda.trim()
        if (textoLimpio.isNotEmpty()) {
            condiciones.add("(LOWER($COL_CITA_MOTIVO) LIKE ? OR LOWER($COL_CITA_VETERINARIA) LIKE ?)")
            val patron = "%${textoLimpio.lowercase(java.util.Locale.getDefault())}%"
            argumentos.add(patron)
            argumentos.add(patron)
        }

        if (categoria.isNotBlank() && categoria != "Todas") {
            condiciones.add("$COL_CITA_CATEGORIA = ?")
            argumentos.add(categoria)
        }

        val selection = if (condiciones.isEmpty()) null else condiciones.joinToString(" AND ")
        val selectionArgs = if (argumentos.isEmpty()) null else argumentos.toTypedArray()

        try {
            readableDatabase.query(
                TABLE_CITAS,
                null,
                selection,
                selectionArgs,
                null,
                null,
                "$COL_CITA_FECHA_HORA ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    citas.add(cursor.aCita())
                }
            }
        } catch (e: SQLException) {
            Log.e(tagCitas, "Error al consultar las citas filtradas", e)
        }
        return citas
    }

    /** READ (detalle): devuelve la cita con ese id, o null si no existe o hubo un error. */
    fun obtenerCitaPorId(id: Int): Cita? {
        return try {
            readableDatabase.query(
                TABLE_CITAS, null, "$COL_CITA_ID = ?", arrayOf(id.toString()),
                null, null, null
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.aCita() else null
            }
        } catch (e: SQLException) {
            Log.e(tagCitas, "Error al consultar la cita $id", e)
            null
        }
    }

    /** UPDATE: modifica la cita con el mismo id. Devuelve filas afectadas (0 si no existe, -1 si hubo error). */
    fun actualizarCita(cita: Cita): Int {
        return try {
            val valores = ContentValues().apply {
                put(COL_CITA_MOTIVO, cita.motivo)
                put(COL_CITA_FECHA_HORA, cita.fechaHora)
                put(COL_CITA_VETERINARIA, cita.veterinaria)
                put(COL_CITA_CATEGORIA, cita.categoria)
                if (cita.latitud != null) put(COL_CITA_LATITUD, cita.latitud) else putNull(COL_CITA_LATITUD)
                if (cita.longitud != null) put(COL_CITA_LONGITUD, cita.longitud) else putNull(COL_CITA_LONGITUD)
            }
            writableDatabase.update(
                TABLE_CITAS, valores, "$COL_CITA_ID = ?", arrayOf(cita.id.toString())
            )
        } catch (e: SQLException) {
            Log.e(tagCitas, "Error al actualizar la cita ${cita.id}", e)
            -1
        }
    }

    /** DELETE: elimina (cancela) la cita con ese id. Devuelve filas afectadas (0 si no existe, -1 si hubo error). */
    fun eliminarCita(id: Int): Int {
        return try {
            writableDatabase.delete(TABLE_CITAS, "$COL_CITA_ID = ?", arrayOf(id.toString()))
        } catch (e: SQLException) {
            Log.e(tagCitas, "Error al eliminar la cita $id", e)
            -1
        }
    }

    /**
     * Regla de negocio: no puede haber dos citas en la misma fecha y hora.
     * Devuelve true si ya existe otra cita en [fechaHora] (formato yyyy-MM-dd HH:mm).
     *
     * @param excluirId id de la cita que se está editando, para que no choque consigo misma (0 al agregar).
     */
    fun existeCitaEnFechaHora(fechaHora: String, excluirId: Int = 0): Boolean {
        return try {
            readableDatabase.query(
                TABLE_CITAS, arrayOf(COL_CITA_ID),
                "$COL_CITA_FECHA_HORA = ? AND $COL_CITA_ID != ?",
                arrayOf(fechaHora, excluirId.toString()),
                null, null, null, "1"
            ).use { cursor -> cursor.moveToFirst() }
        } catch (e: SQLException) {
            Log.e(tagCitas, "Error al verificar el horario $fechaHora", e)
            false
        }
    }

    /** Convierte la fila actual del cursor en un objeto Cita. */
    private fun Cursor.aCita(): Cita {
        val idxLat = getColumnIndexOrThrow(COL_CITA_LATITUD)
        val idxLon = getColumnIndexOrThrow(COL_CITA_LONGITUD)
        return Cita(
            id = getInt(getColumnIndexOrThrow(COL_CITA_ID)),
            motivo = getString(getColumnIndexOrThrow(COL_CITA_MOTIVO)),
            fechaHora = getString(getColumnIndexOrThrow(COL_CITA_FECHA_HORA)),
            veterinaria = getString(getColumnIndexOrThrow(COL_CITA_VETERINARIA)),
            categoria = getString(getColumnIndexOrThrow(COL_CITA_CATEGORIA)) ?: "Control",
            latitud = if (isNull(idxLat)) null else getDouble(idxLat),
            longitud = if (isNull(idxLon)) null else getDouble(idxLon)
        )
    }
}
