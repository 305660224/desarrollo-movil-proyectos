package com.example.proyecto_1_pataaldia.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.google.android.material.snackbar.Snackbar

/**
 * Obtiene la ubicación real del dispositivo con el hardware GPS (LocationManager).
 *
 * Se encarga de todo el flujo:
 *  1. Pedir en tiempo de ejecución ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION.
 *  2. Manejar permisos denegados (mensaje + acceso directo a Ajustes).
 *  3. Manejar GPS/ubicación desactivados (mensaje + acceso directo a Ajustes de ubicación).
 *  4. Pedir una lectura nueva y entregarla en [onUbicacion].
 *
 * Debe crearse durante onCreate de la Activity (registra el lanzador de permisos).
 *
 * @param anchor vista sobre la que se muestran los Snackbar.
 * @param onBuscando se llama cuando empieza y cuando termina la búsqueda (true/false).
 * @param onUbicacion recibe latitud y longitud reales.
 */
class UbicacionClinica(
    private val activity: AppCompatActivity,
    private val anchor: View,
    private val onBuscando: (Boolean) -> Unit,
    private val onUbicacion: (latitud: Double, longitud: Double) -> Unit
) {
    private val locationManager =
        activity.getSystemService(AppCompatActivity.LOCATION_SERVICE) as LocationManager
    private val handler = Handler(Looper.getMainLooper())
    private var cancelacion: CancellationSignal? = null
    private var buscando = false

    private val lanzadorPermisos = activity.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        val concedido = resultado[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultado[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            iniciarBusqueda()
        } else {
            mostrarPermisoDenegado()
        }
    }

    /** Punto de entrada: lo llama el botón «Obtener ubicación de clínica». */
    fun solicitar() {
        if (buscando) return
        if (tienePermiso()) {
            iniciarBusqueda()
        } else {
            lanzadorPermisos.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    /** Cancela cualquier búsqueda pendiente (se llama en onDestroy). */
    fun liberar() {
        handler.removeCallbacksAndMessages(null)
        cancelacion?.cancel()
        cancelacion = null
    }

    private fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun mostrarPermisoDenegado() {
        Snackbar.make(
            anchor,
            "Permiso de ubicación denegado. No se puede obtener la ubicación de la clínica.",
            Snackbar.LENGTH_LONG
        ).setAction("Ajustes") {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = Uri.fromParts("package", activity.packageName, null)
            activity.startActivity(intent)
        }.show()
    }

    @SuppressLint("MissingPermission") // El permiso se verifica en tienePermiso() antes de llegar aquí.
    private fun iniciarBusqueda() {
        val gpsActivo = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val redActiva = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        if (!gpsActivo && !redActiva) {
            Snackbar.make(
                anchor,
                "La ubicación del dispositivo está desactivada. Actívala para continuar.",
                Snackbar.LENGTH_LONG
            ).setAction("Activar") {
                activity.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }.show()
            return
        }

        // Se prefiere el GPS; si está apagado se usa la red como alternativa.
        val proveedor = if (gpsActivo) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER

        buscando = true
        onBuscando(true)
        val senal = CancellationSignal()
        cancelacion = senal

        // Si en 25 segundos no llega una lectura, se avisa y se cancela.
        handler.postDelayed({
            if (buscando) {
                senal.cancel()
                terminarBusqueda()
                Snackbar.make(
                    anchor,
                    "No se pudo obtener la ubicación. Verifica la señal GPS e intenta de nuevo.",
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }, TIEMPO_ESPERA_MS)

        LocationManagerCompat.getCurrentLocation(
            locationManager,
            proveedor,
            senal,
            ContextCompat.getMainExecutor(activity)
        ) { ubicacion: Location? ->
            if (!buscando) return@getCurrentLocation
            terminarBusqueda()
            if (ubicacion == null) {
                Snackbar.make(
                    anchor,
                    "No se pudo obtener la ubicación. Verifica la señal GPS e intenta de nuevo.",
                    Snackbar.LENGTH_LONG
                ).show()
            } else {
                onUbicacion(ubicacion.latitude, ubicacion.longitude)
                Snackbar.make(anchor, "Ubicación de la clínica obtenida", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun terminarBusqueda() {
        buscando = false
        handler.removeCallbacksAndMessages(null)
        cancelacion = null
        onBuscando(false)
    }

    private companion object {
        const val TIEMPO_ESPERA_MS = 25_000L
    }
}

/** Texto para mostrar las coordenadas en pantalla (6 decimales), o un aviso si no hay ubicación. */
fun coordenadasParaMostrar(latitud: Double?, longitud: Double?): String =
    if (latitud == null || longitud == null) {
        "Sin ubicación guardada"
    } else {
        String.format(java.util.Locale.US, "Latitud: %.6f\nLongitud: %.6f", latitud, longitud)
    }
