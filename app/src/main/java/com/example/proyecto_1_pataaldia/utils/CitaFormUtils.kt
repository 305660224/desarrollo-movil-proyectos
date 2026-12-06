package com.example.proyecto_1_pataaldia.utils

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.data.DatabaseHelper
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Categorías disponibles para clasificar una cita veterinaria. */
val CATEGORIAS_CITA = listOf("Control", "Vacunación", "Emergencia")

/** Modelo ligero de una clínica veterinaria cercana obtenida mediante geocodificación/OpenStreetMap. */
data class VeterinariaCercana(
    val nombre: String,
    val latitud: Double,
    val longitud: Double,
    val distanciaMetros: Float,
    val referencia: String = ""
)

/** Formato en que se guarda la fecha y hora de la cita en SQLite (se ordena bien como texto). */
private const val FORMATO_FECHA_HORA_BD = "yyyy-MM-dd HH:mm"

/** Formatos en que se muestran la fecha y la hora en pantalla. */
private const val FORMATO_FECHA_CITA = "dd/MM/yyyy"
private const val FORMATO_HORA_CITA = "hh:mm a" // Ej. 02:30 PM

/** Minutos que se pueden elegir en el selector de hora (de 5 en 5). */
private const val PASO_MINUTOS = 5

/** Minutos entre un horario sugerido y el siguiente cuando la hora elegida ya está ocupada. */
private const val INTERVALO_SUGERENCIA_MINUTOS = 30

/** Cantidad máxima de horarios que se revisan al buscar uno libre (48 × 30 min = 24 horas). */
private const val MAX_INTENTOS_SUGERENCIA = 48

/** Tiempo máximo de espera (ms) por una lectura activa de GPS antes de recurrir a la última conocida. */
private const val TIMEOUT_GPS_MS = 8000L

private fun formato(patron: String) = SimpleDateFormat(patron, Locale.US).apply { isLenient = false }

// ---------------------------------------------------------------------------------------------
// Categorías y formato de ubicación GPS
// ---------------------------------------------------------------------------------------------

/** Configura el menú desplegable de categorías de cita y opcionalmente precarga un valor inicial. */
fun AutoCompleteTextView.configurarSelectorCategoriaCita(valorInicial: String? = null) {
    val adaptador = ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, CATEGORIAS_CITA)
    setAdapter(adaptador)
    if (!valorInicial.isNullOrBlank()) {
        setText(valorInicial, false)
    }
}

/** Formatea las coordenadas GPS para mostrarlas en los formularios de citas. */
fun formatearCoordenadasCita(latitud: Double?, longitud: Double?): String {
    return if (latitud != null && longitud != null) {
        String.format(Locale.US, "Lat: %.6f, Lon: %.6f", latitud, longitud)
    } else {
        "Ubicación: No registrada"
    }
}

/**
 * Solicita una lectura real de ubicación usando [LocationManager] nativo (GPS y/o Red),
 * con respaldo automático a [LocationManager.getLastKnownLocation] tras el timeout.
 * Debe llamarse únicamente después de verificar permisos de ubicación en tiempo de ejecución.
 *
 * @return función de limpieza para cancelar escuchas pendientes (llamar en `onDestroy`).
 */
@SuppressLint("MissingPermission")
fun obtenerUbicacionGpsActual(
    context: Context,
    anchorView: View,
    onCoordenadasObtenidas: (Double, Double) -> Unit
): () -> Unit {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val gpsHabilitado = runCatching {
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }.getOrDefault(false)
    val redHabilitada = runCatching {
        locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)

    if (!gpsHabilitado && !redHabilitada) {
        Snackbar.make(
            anchorView,
            "El GPS y la ubicación por red están desactivados. Actívalos en el dispositivo.",
            Snackbar.LENGTH_LONG
        ).show()
        return {}
    }

    Snackbar.make(anchorView, "Obteniendo ubicación GPS...", Snackbar.LENGTH_SHORT).show()

    val handler = Handler(Looper.getMainLooper())
    var finalizado = false

    lateinit var listener: LocationListener
    lateinit var timeoutRunnable: Runnable

    val cancelar = {
        if (!finalizado) {
            finalizado = true
            handler.removeCallbacks(timeoutRunnable)
            runCatching { locationManager.removeUpdates(listener) }
        }
    }

    val entregarUbicacion: (Location) -> Unit = { location ->
        cancelar()
        onCoordenadasObtenidas(location.latitude, location.longitude)
        Snackbar.make(anchorView, "Ubicación GPS obtenida correctamente", Snackbar.LENGTH_SHORT).show()
    }

    listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (!finalizado) {
                entregarUbicacion(location)
            }
        }
    }

    timeoutRunnable = Runnable {
        if (finalizado) return@Runnable
        val ultimaGps = if (gpsHabilitado) {
            runCatching { locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
        } else null
        val ultimaRed = if (redHabilitada) {
            runCatching { locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        } else null
        val respaldo = ultimaGps ?: ultimaRed

        if (respaldo != null) {
            entregarUbicacion(respaldo)
        } else {
            cancelar()
            Snackbar.make(
                anchorView,
                "No se pudo obtener la ubicación GPS. Intenta de nuevo en un lugar despejado.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    if (gpsHabilitado) {
        runCatching {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                0L,
                0f,
                listener,
                Looper.getMainLooper()
            )
        }
    }
    if (redHabilitada) {
        runCatching {
            locationManager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER,
                0L,
                0f,
                listener,
                Looper.getMainLooper()
            )
        }
    }

    handler.postDelayed(timeoutRunnable, TIMEOUT_GPS_MS)
    return cancelar
}

// ---------------------------------------------------------------------------------------------
// Apertura de Google Maps mediante Intent (con respaldo en navegador web)
// ---------------------------------------------------------------------------------------------

/**
 * Abre Google Maps buscando veterinarias cercanas a las coordenadas dadas.
 * Si Google Maps no está instalado, abre automáticamente la búsqueda en el navegador web.
 */
fun abrirVeterinariasCercanasEnMapa(
    context: Context,
    anchorView: View,
    latitud: Double,
    longitud: Double
) {
    val uriMaps = Uri.parse("geo:$latitud,$longitud?q=veterinaria")
    val intentMaps = Intent(Intent.ACTION_VIEW, uriMaps).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(intentMaps)
    } catch (_: ActivityNotFoundException) {
        val uriWeb = Uri.parse("https://www.google.com/maps/search/veterinaria/@$latitud,$longitud,15z")
        val intentWeb = Intent(Intent.ACTION_VIEW, uriWeb)
        try {
            context.startActivity(intentWeb)
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(
                anchorView,
                "No se encontró Google Maps ni un navegador disponible para abrir el mapa.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }
}

/**
 * Abre Google Maps marcando con un pin la ubicación exacta de la clínica veterinaria de la cita.
 * Si Google Maps no está instalado, abre la ubicación en el navegador web.
 */
fun abrirUbicacionCitaEnMapa(
    context: Context,
    anchorView: View,
    latitud: Double,
    longitud: Double,
    nombreClinica: String
) {
    val etiqueta = Uri.encode(nombreClinica)
    val uriMaps = Uri.parse("geo:$latitud,$longitud?q=$latitud,$longitud($etiqueta)")
    val intentMaps = Intent(Intent.ACTION_VIEW, uriMaps).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(intentMaps)
    } catch (_: ActivityNotFoundException) {
        val uriWeb = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitud,$longitud")
        val intentWeb = Intent(Intent.ACTION_VIEW, uriWeb)
        try {
            context.startActivity(intentWeb)
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(
                anchorView,
                "No se encontró Google Maps ni un navegador disponible para abrir el mapa.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }
}

/** Formatea una distancia en metros a texto legible (ej. "850 m" o "2.4 km"). */
private fun formatearDistancia(distanciaMetros: Float): String {
    return if (distanciaMetros < 1000f) {
        "${distanciaMetros.toInt()} m"
    } else {
        String.format(Locale.US, "%.1f km", distanciaMetros / 1000f)
    }
}

/** Radio máximo (en metros) para considerar resultados cercanos al usuario (40 km). */
private const val RADIO_MAXIMO_METROS = 40_000f

/** Distancia mínima (en metros) para evitar resultados duplicados en la misma ubicación. */
private const val DISTANCIA_DUPLICADO_METROS = 50f

/** Realiza una petición HTTP GET ligera y devuelve el cuerpo de respuesta si el código es 200 OK. */
private fun ejecutarHttpGet(urlStr: String): String? {
    val connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("User-Agent", "PataAlDiaAndroidApp/1.0")
    }
    return try {
        if (connection.responseCode == HttpURLConnection.HTTP_OK) {
            connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            null
        }
    } finally {
        connection.disconnect()
    }
}

/** Fuente 1: Photon API (OpenStreetMap, rápida y estable). */
private fun buscarEnPhoton(query: String, latUsuario: Double, lonUsuario: Double): List<VeterinariaCercana> {
    val resultados = mutableListOf<VeterinariaCercana>()
    val encoded = URLEncoder.encode(query, "UTF-8")
    val url = "https://photon.komoot.io/api/?q=$encoded&lat=$latUsuario&lon=$lonUsuario&limit=15"
    val body = runCatching { ejecutarHttpGet(url) }.getOrNull() ?: return emptyList()

    val features = runCatching { JSONObject(body).optJSONArray("features") }.getOrNull()
        ?: return emptyList()
    val distanciaBuffer = FloatArray(1)

    for (i in 0 until features.length()) {
        val feature = features.optJSONObject(i) ?: continue
        val coords = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
        if (coords.length() < 2) continue
        // GeoJSON usa orden [longitud, latitud]
        val lon = coords.optDouble(0, Double.NaN)
        val lat = coords.optDouble(1, Double.NaN)
        if (lat.isNaN() || lon.isNaN()) continue

        Location.distanceBetween(latUsuario, lonUsuario, lat, lon, distanciaBuffer)
        if (distanciaBuffer[0] > RADIO_MAXIMO_METROS) continue

        val props = feature.optJSONObject("properties")
        val nombreRaw = props?.optString("name")?.trim().orEmpty()
        val street = props?.optString("street")?.trim().orEmpty()
        val city = props?.optString("city")?.trim().orEmpty()
        val nombre = nombreRaw.ifBlank { street.ifBlank { "Clínica veterinaria" } }
        val referencia = when {
            city.isNotBlank() && !nombre.equals(city, ignoreCase = true) -> city
            street.isNotBlank() && !nombre.equals(street, ignoreCase = true) -> street
            else -> ""
        }

        resultados.add(
            VeterinariaCercana(
                nombre = nombre,
                latitud = lat,
                longitud = lon,
                distanciaMetros = distanciaBuffer[0],
                referencia = referencia
            )
        )
    }
    return resultados
}

/** Fuente 2: Nominatim API (respaldo HTTP acotado al área cercana). */
private fun buscarEnNominatim(query: String, latUsuario: Double, lonUsuario: Double): List<VeterinariaCercana> {
    val resultados = mutableListOf<VeterinariaCercana>()
    val encoded = URLEncoder.encode(query, "UTF-8")
    val viewbox = String.format(
        Locale.US,
        "%.6f,%.6f,%.6f,%.6f",
        lonUsuario - 0.3,
        latUsuario + 0.3,
        lonUsuario + 0.3,
        latUsuario - 0.3
    )
    val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=15" +
        "&lat=$latUsuario&lon=$lonUsuario&viewbox=$viewbox&bounded=1"
    val body = runCatching { ejecutarHttpGet(url) }.getOrNull() ?: return emptyList()

    val array = runCatching { JSONArray(body) }.getOrNull() ?: return emptyList()
    val distanciaBuffer = FloatArray(1)

    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
        val lon = obj.optString("lon").toDoubleOrNull() ?: continue

        Location.distanceBetween(latUsuario, lonUsuario, lat, lon, distanciaBuffer)
        if (distanciaBuffer[0] > RADIO_MAXIMO_METROS) continue

        val displayName = obj.optString("display_name").trim()
        val partes = displayName.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val nombre = partes.firstOrNull()?.ifBlank { "Clínica veterinaria" } ?: "Clínica veterinaria"
        val referencia = partes.getOrNull(1).orEmpty()

        resultados.add(
            VeterinariaCercana(
                nombre = nombre,
                latitud = lat,
                longitud = lon,
                distanciaMetros = distanciaBuffer[0],
                referencia = referencia
            )
        )
    }
    return resultados
}

/** Fuente 3: Geocoder nativo del dispositivo (respaldo final compatible con API 24..37). */
private fun buscarEnGeocoder(
    context: Context,
    query: String,
    latUsuario: Double,
    lonUsuario: Double
): List<VeterinariaCercana> {
    if (!Geocoder.isPresent()) return emptyList()
    val geocoder = Geocoder(context, Locale.getDefault())
    val direcciones: List<Address> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val latch = CountDownLatch(1)
            var lista: List<Address> = emptyList()
            geocoder.getFromLocationName(
                query,
                10,
                latUsuario - 0.3,
                lonUsuario - 0.3,
                latUsuario + 0.3,
                lonUsuario + 0.3
            ) { result ->
                lista = result
                latch.countDown()
            }
            latch.await(5, TimeUnit.SECONDS)
            lista
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(
                query,
                10,
                latUsuario - 0.3,
                lonUsuario - 0.3,
                latUsuario + 0.3,
                lonUsuario + 0.3
            ).orEmpty()
        }
    }.getOrDefault(emptyList())

    val distanciaBuffer = FloatArray(1)
    return direcciones.mapNotNull { dir ->
        val lat = dir.latitude
        val lon = dir.longitude
        Location.distanceBetween(latUsuario, lonUsuario, lat, lon, distanciaBuffer)
        if (distanciaBuffer[0] > RADIO_MAXIMO_METROS) return@mapNotNull null

        val linea0 = dir.getAddressLine(0)?.substringBefore(",")?.trim().orEmpty()
        val nombre = dir.featureName?.trim().orEmpty()
            .ifBlank { linea0 }
            .ifBlank { "Clínica veterinaria" }
        val referencia = dir.locality?.trim().orEmpty()

        VeterinariaCercana(
            nombre = nombre,
            latitud = lat,
            longitud = lon,
            distanciaMetros = distanciaBuffer[0],
            referencia = referencia
        )
    }
}

/** Elimina duplicados (mismo nombre o distancia < 50 m), ordena por distancia y limita a 15 resultados. */
private fun depurarYOrdenarVeterinarias(lista: List<VeterinariaCercana>): List<VeterinariaCercana> {
    val ordenadas = lista.sortedBy { it.distanciaMetros }
    val unicas = mutableListOf<VeterinariaCercana>()
    val distEntre = FloatArray(1)

    for (candidata in ordenadas) {
        val esDuplicada = unicas.any { existente ->
            if (existente.nombre.equals(candidata.nombre, ignoreCase = true)) {
                true
            } else {
                Location.distanceBetween(
                    existente.latitud, existente.longitud,
                    candidata.latitud, candidata.longitud,
                    distEntre
                )
                distEntre[0] < DISTANCIA_DUPLICADO_METROS
            }
        }
        if (!esDuplicada) {
            unicas.add(candidata)
            if (unicas.size >= 15) break
        }
    }
    return unicas
}

/**
 * Busca veterinarias cercanas en cadena (Photon → Nominatim → Geocoder) desde un hilo secundario.
 * Si [nombreEscrito] no está vacío, prioriza la búsqueda por ese nombre; de lo contrario busca "veterinaria".
 * Muestra un [AlertDialog] con el botón "Cancelar" siempre al final.
 */
fun buscarVeterinariasCercanas(
    context: Context,
    anchorView: View,
    latUsuario: Double,
    lonUsuario: Double,
    nombreEscrito: String = "",
    onSeleccionada: (nombre: String?, latitud: Double, longitud: Double) -> Unit
) {
    val query = if (nombreEscrito.isNotBlank()) nombreEscrito.trim() else "veterinaria"
    Snackbar.make(anchorView, "Buscando veterinarias cercanas...", Snackbar.LENGTH_SHORT).show()

    Thread {
        var resultados = buscarEnPhoton(query, latUsuario, lonUsuario)
        if (resultados.isEmpty()) {
            resultados = buscarEnNominatim(query, latUsuario, lonUsuario)
        }
        if (resultados.isEmpty()) {
            resultados = buscarEnGeocoder(context, query, latUsuario, lonUsuario)
        }

        val veterinariasOrdenadas = depurarYOrdenarVeterinarias(resultados)

        Handler(Looper.getMainLooper()).post {
            if (context is Activity && (context.isFinishing || context.isDestroyed)) return@post

            if (veterinariasOrdenadas.isNotEmpty()) {
                val inflater = LayoutInflater.from(context)
                val vistaDialogo = inflater.inflate(R.layout.dialog_veterinarias_cercanas, null as ViewGroup?)
                val llContenedor = vistaDialogo.findViewById<LinearLayout>(R.id.llContenedorVeterinarias)

                val dialogo = AlertDialog.Builder(context)
                    .setTitle("Selecciona la veterinaria")
                    .setView(vistaDialogo)
                    .setNegativeButton("Cancelar", null)
                    .create()

                for (vet in veterinariasOrdenadas) {
                    val tarjeta = inflater.inflate(R.layout.item_veterinaria_cercana, llContenedor, false)
                    tarjeta.findViewById<TextView>(R.id.tvCardVetNombre).text = vet.nombre
                    tarjeta.findViewById<TextView>(R.id.tvCardVetDetalle).text =
                        "Distancia aproximada: ${formatearDistancia(vet.distanciaMetros)}"
                    tarjeta.setOnClickListener {
                        dialogo.dismiss()
                        onSeleccionada(vet.nombre, vet.latitud, vet.longitud)
                        Snackbar.make(
                            anchorView,
                            "Clínica seleccionada: ${vet.nombre}",
                            Snackbar.LENGTH_SHORT
                        ).show()
                    }
                    llContenedor.addView(tarjeta)
                }

                // Tarjeta adicional al final para usar la ubicación actual del usuario.
                val tarjetaUbicacionActual = inflater.inflate(
                    R.layout.item_veterinaria_cercana,
                    llContenedor,
                    false
                )
                tarjetaUbicacionActual.findViewById<TextView>(R.id.tvCardVetNombre).text =
                    "📍 Usar mi ubicación actual"
                tarjetaUbicacionActual.findViewById<TextView>(R.id.tvCardVetDetalle).text =
                    "Visita a domicilio o ya estoy en la clínica"
                tarjetaUbicacionActual.setOnClickListener {
                    dialogo.dismiss()
                    onSeleccionada(null, latUsuario, lonUsuario)
                    Snackbar.make(
                        anchorView,
                        "Se guardó tu ubicación GPS actual",
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
                llContenedor.addView(tarjetaUbicacionActual)

                dialogo.show()
            } else {
                val opcionesRespaldo = arrayOf(
                    "Usar mi ubicación GPS actual",
                    "Abrir Google Maps como referencia"
                )
                AlertDialog.Builder(context)
                    .setTitle("No se encontraron veterinarias")
                    .setItems(opcionesRespaldo) { _, which ->
                        when (which) {
                            0 -> {
                                onSeleccionada(null, latUsuario, lonUsuario)
                                Snackbar.make(
                                    anchorView,
                                    "Se guardó tu ubicación GPS actual",
                                    Snackbar.LENGTH_SHORT
                                ).show()
                            }
                            1 -> abrirVeterinariasCercanasEnMapa(context, anchorView, latUsuario, lonUsuario)
                        }
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }.start()
}

// ---------------------------------------------------------------------------------------------
// Conversión entre el formato de la base de datos y el de la pantalla
// ---------------------------------------------------------------------------------------------

/**
 * Une la fecha (dd/MM/yyyy) y la hora (hh:mm AM/PM) del formulario en el formato de la base de datos.
 * Devuelve null si alguna de las dos no es válida.
 */
fun unirFechaHoraCita(fecha: String, hora: String): String? {
    val fechaHora = runCatching {
        formato("$FORMATO_FECHA_CITA $FORMATO_HORA_CITA").parse("$fecha $hora")
    }.getOrNull() ?: return null
    return formato(FORMATO_FECHA_HORA_BD).format(fechaHora)
}

/** Convierte un Date al formato de la base de datos (yyyy-MM-dd HH:mm). */
fun fechaHoraCitaParaBd(fecha: Date): String = formato(FORMATO_FECHA_HORA_BD).format(fecha)

/** Convierte la fecha y hora guardada (yyyy-MM-dd HH:mm) en Date, o null si no es válida. */
fun fechaHoraCitaADate(fechaHora: String): Date? =
    runCatching { formato(FORMATO_FECHA_HORA_BD).parse(fechaHora) }.getOrNull()

/** Devuelve solo la fecha de la cita en formato dd/MM/yyyy para mostrarla. */
fun fechaCitaParaMostrar(fechaHora: String): String =
    fechaHoraCitaADate(fechaHora)?.let { formato(FORMATO_FECHA_CITA).format(it) } ?: fechaHora

/** Devuelve solo la hora de la cita en formato hh:mm AM/PM para mostrarla. */
fun horaCitaParaMostrar(fechaHora: String): String =
    fechaHoraCitaADate(fechaHora)?.let { formato(FORMATO_HORA_CITA).format(it) } ?: ""

// ---------------------------------------------------------------------------------------------
// Estado de la cita (Hoy, Próxima o Pasada)
// ---------------------------------------------------------------------------------------------

/** Estado de una cita según su fecha y hora respecto al momento actual. */
enum class EstadoCita(val etiqueta: String, val color: Int) {
    HOY("Hoy", 0xFFE65100.toInt()),
    PROXIMA("Próxima", 0xFF2E7D32.toInt()),
    PASADA("Pasada", 0xFF616161.toInt())
}

/** Calcula si la cita es hoy, más adelante o si ya pasó. */
fun estadoDeCita(fechaHora: String): EstadoCita {
    val fechaCita = fechaHoraCitaADate(fechaHora) ?: return EstadoCita.PROXIMA
    val ahora = Calendar.getInstance()
    if (fechaCita.before(ahora.time)) return EstadoCita.PASADA

    val calendarioCita = Calendar.getInstance().apply { time = fechaCita }
    val esHoy = calendarioCita.get(Calendar.YEAR) == ahora.get(Calendar.YEAR) &&
        calendarioCita.get(Calendar.DAY_OF_YEAR) == ahora.get(Calendar.DAY_OF_YEAR)
    return if (esHoy) EstadoCita.HOY else EstadoCita.PROXIMA
}

/** Indica si la fecha y hora (formato de la base de datos) ya pasó. */
fun citaYaPaso(fechaHora: String): Boolean =
    fechaHoraCitaADate(fechaHora)?.before(Date()) ?: false

// ---------------------------------------------------------------------------------------------
// Selectores de fecha y hora
// ---------------------------------------------------------------------------------------------

/**
 * Al tocar el campo se abre un selector de fecha y el resultado se escribe como dd/MM/yyyy.
 * Las citas se agendan a futuro, por eso no se permiten días anteriores a hoy.
 */
fun EditText.configurarSelectorFechaCita() {
    setOnClickListener {
        val formatoFecha = formato(FORMATO_FECHA_CITA)
        val calendario = Calendar.getInstance()
        runCatching { formatoFecha.parse(text.toString().trim()) }
            .getOrNull()
            ?.let { calendario.time = it }

        val dialogo = DatePickerDialog(
            context,
            { _, anio, mes, dia ->
                val elegida = Calendar.getInstance().apply { set(anio, mes, dia) }
                setText(formatoFecha.format(elegida.time))
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH)
        )
        val inicioDeHoy = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        dialogo.datePicker.minDate = inicioDeHoy.timeInMillis
        dialogo.show()
    }
}

/**
 * Al tocar el campo se abre un selector de hora con ruedas (hora, minutos y AM/PM)
 * y el resultado se escribe como hh:mm AM/PM, por ejemplo "02:30 PM".
 * Los minutos van de 5 en 5, que es lo normal para una cita.
 */
fun EditText.configurarSelectorHoraCita() {
    setOnClickListener {
        // Hora inicial: la que ya tiene el campo o, si está vacío, la hora actual.
        val calendario = Calendar.getInstance()
        runCatching { formato(FORMATO_HORA_CITA).parse(text.toString().trim()) }
            .getOrNull()
            ?.let { horaGuardada ->
                val aux = Calendar.getInstance().apply { time = horaGuardada }
                calendario.set(Calendar.HOUR_OF_DAY, aux.get(Calendar.HOUR_OF_DAY))
                calendario.set(Calendar.MINUTE, aux.get(Calendar.MINUTE))
            }

        val vista = LayoutInflater.from(context)
            .inflate(R.layout.dialog_hora_cita, null as ViewGroup?)
        val npHora = vista.findViewById<NumberPicker>(R.id.npHoraCita)
        val npMinuto = vista.findViewById<NumberPicker>(R.id.npMinutoCita)
        val npPeriodo = vista.findViewById<NumberPicker>(R.id.npPeriodoCita)

        // Rueda de horas: 1 a 12.
        npHora.minValue = 1
        npHora.maxValue = 12

        // Rueda de minutos: 00, 05, 10, ... 55 (el valor interno es la posición 0..11).
        val minutos = (0 until 60 step PASO_MINUTOS).map { String.format(Locale.US, "%02d", it) }
        npMinuto.minValue = 0
        npMinuto.maxValue = minutos.size - 1
        npMinuto.displayedValues = minutos.toTypedArray()

        // Rueda AM / PM (no da la vuelta).
        npPeriodo.minValue = 0
        npPeriodo.maxValue = 1
        npPeriodo.displayedValues = arrayOf("AM", "PM")
        npPeriodo.wrapSelectorWheel = false

        // Evita que al tocar un número se abra el teclado: solo se gira la rueda.
        listOf(npHora, npMinuto, npPeriodo).forEach {
            it.descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS
        }

        // Valores iniciales (de 24 h a 12 h).
        val hora24 = calendario.get(Calendar.HOUR_OF_DAY)
        npHora.value = if (hora24 % 12 == 0) 12 else hora24 % 12
        npMinuto.value = calendario.get(Calendar.MINUTE) / PASO_MINUTOS
        npPeriodo.value = if (hora24 < 12) 0 else 1

        AlertDialog.Builder(context)
            .setTitle("Elige la hora")
            .setView(vista)
            .setPositiveButton("Aceptar") { _, _ ->
                val hora = npHora.value
                val minuto = npMinuto.value * PASO_MINUTOS
                val periodo = if (npPeriodo.value == 0) "AM" else "PM"
                setText(String.format(Locale.US, "%02d:%02d %s", hora, minuto, periodo))
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}

// ---------------------------------------------------------------------------------------------
// Validaciones del formulario
// ---------------------------------------------------------------------------------------------

/**
 * Valida los campos obligatorios del formulario de citas (motivo, categoría, veterinaria, fecha y hora).
 * Marca con error los que estén vacíos y devuelve true solo si todos están completos.
 */
fun validarCamposCita(
    tilMotivo: TextInputLayout,
    tilVeterinaria: TextInputLayout,
    tilFecha: TextInputLayout,
    tilHora: TextInputLayout,
    tilCategoria: TextInputLayout? = null
): Boolean {
    val campos = buildList {
        add(tilMotivo to "El motivo de la cita es obligatorio")
        if (tilCategoria != null) {
            add(tilCategoria to "La categoría de la cita es obligatoria")
        }
        add(tilVeterinaria to "La veterinaria es obligatoria")
        add(tilFecha to "La fecha es obligatoria")
        add(tilHora to "La hora es obligatoria")
    }

    var valido = true
    for ((campo, mensaje) in campos) {
        if (campo.editText?.text.isNullOrBlank()) {
            campo.error = mensaje
            valido = false
        } else {
            campo.error = null
        }
    }
    return valido
}

// ---------------------------------------------------------------------------------------------
// Regla de negocio: no puede haber dos citas en la misma fecha y hora (RF-08)
// ---------------------------------------------------------------------------------------------

/**
 * Busca el siguiente horario libre a partir de [fechaHora], en saltos de 30 minutos,
 * revisando como máximo las siguientes 24 horas.
 *
 * @param excluirId id de la cita que se está editando (para no chocar consigo misma); 0 al agregar.
 * @return el horario libre en formato de la base de datos, o null si no se encontró ninguno.
 */
fun DatabaseHelper.sugerirHorarioLibre(fechaHora: String, excluirId: Int = 0): String? {
    val inicio = fechaHoraCitaADate(fechaHora) ?: return null
    val calendario = Calendar.getInstance().apply { time = inicio }

    repeat(MAX_INTENTOS_SUGERENCIA) {
        calendario.add(Calendar.MINUTE, INTERVALO_SUGERENCIA_MINUTOS)
        val candidato = fechaHoraCitaParaBd(calendario.time)
        if (!citaYaPaso(candidato) && !existeCitaEnFechaHora(candidato, excluirId)) {
            return candidato
        }
    }
    return null
}

/**
 * Avisa que el horario elegido ya está ocupado y, si hay un horario libre, ofrece usarlo.
 * Al aceptar la sugerencia se escriben la nueva fecha y hora en el formulario.
 */
fun Context.mostrarHorarioOcupado(
    sugerencia: String?,
    etFecha: EditText,
    etHora: EditText,
    tilHora: TextInputLayout
) {
    tilHora.error = "Ya hay una cita en esa fecha y hora"

    val dialogo = AlertDialog.Builder(this).setTitle("Horario ocupado")
    if (sugerencia == null) {
        dialogo.setMessage("Ya hay una cita agendada en esa fecha y hora. Elige otro horario.")
            .setPositiveButton("Entendido", null)
    } else {
        val fecha = fechaCitaParaMostrar(sugerencia)
        val hora = horaCitaParaMostrar(sugerencia)
        dialogo.setMessage(
            "Ya hay una cita agendada en esa fecha y hora.\n\n" +
                "El siguiente horario libre es el $fecha a las $hora. ¿Deseas usarlo?"
        )
            .setPositiveButton("Usar $hora") { _, _ ->
                etFecha.setText(fecha)
                etHora.setText(hora)
            }
            .setNegativeButton("Elegir otro", null)
    }
    dialogo.show()
}
