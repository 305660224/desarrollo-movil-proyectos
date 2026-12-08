package com.example.proyecto_1_pataaldia.ui.inicio

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.utils.aplicarInsetsSistema

/** Pantalla de bienvenida: muestra logo, nombre y eslogan 2.5 s y abre [InicioActivity]. */
class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private val abrirInicio = Runnable {
        startActivity(Intent(this, InicioActivity::class.java))
        finish()
    }

    /** Momento en que empezó el splash; se guarda para que al rotar no vuelva a contar desde cero. */
    private var inicioSplash = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        findViewById<View>(R.id.splashRoot).aplicarInsetsSistema(incluirTeclado = false)

        inicioSplash = savedInstanceState?.getLong(KEY_INICIO) ?: SystemClock.elapsedRealtime()
        val transcurrido = SystemClock.elapsedRealtime() - inicioSplash
        handler.postDelayed(abrirInicio, (DURACION_MS - transcurrido).coerceAtLeast(0L))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_INICIO, inicioSplash)
    }

    override fun onDestroy() {
        // Al rotar se destruye esta instancia: se cancela su temporizador para no abrir Inicio dos veces
        handler.removeCallbacks(abrirInicio)
        super.onDestroy()
    }

    private companion object {
        const val DURACION_MS = 2500L
        const val KEY_INICIO = "inicio_splash"
    }
}
