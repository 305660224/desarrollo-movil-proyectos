package com.example.proyecto_1_pataaldia.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.models.Mascota
import com.example.proyecto_1_pataaldia.utils.mostrarFotoMascota

/**
 * Adaptador de RecyclerView para mostrar las mascotas en tarjetas con su foto en miniatura.
 *
 * @param mascotas lista inicial de mascotas a mostrar.
 * @param onItemClick acción al tocar una tarjeta (abre el detalle de esa mascota).
 */
class MascotaAdapter(
    private var mascotas: List<Mascota> = emptyList(),
    private val onItemClick: (Mascota) -> Unit
) : RecyclerView.Adapter<MascotaAdapter.MascotaViewHolder>() {

    /**
     * ViewHolder: guarda las referencias a las vistas de UNA tarjeta (item_mascota.xml),
     * para no tener que buscarlas con findViewById cada vez que la tarjeta se reutiliza al hacer scroll.
     */
    inner class MascotaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivFoto: ImageView = itemView.findViewById(R.id.ivItemMascotaFoto)
        private val tvNombre: TextView = itemView.findViewById(R.id.tvItemMascotaNombre)
        private val tvEspecie: TextView = itemView.findViewById(R.id.tvItemMascotaEspecie)
        private val tvDetalle: TextView = itemView.findViewById(R.id.tvItemMascotaDetalle)

        /** Tamaño de la miniatura en píxeles (64dp convertidos según la pantalla). */
        private val tamanoFotoPx =
            itemView.resources.getDimensionPixelSize(R.dimen.mascota_miniatura)

        /** Llena la tarjeta con los datos de [mascota]. */
        fun bind(mascota: Mascota) {
            tvNombre.text = mascota.nombre
            tvEspecie.text = mascota.especie
            tvDetalle.text = textoEdadYPeso(mascota)

            // Foto en miniatura (centerCrop) o ícono de huella si la mascota no tiene foto.
            ivFoto.mostrarFotoMascota(mascota.fotoUri, tamanoFotoPx)
            ivFoto.contentDescription = if (mascota.tieneFoto) {
                "Foto de ${mascota.nombre}"
            } else {
                "${mascota.nombre} no tiene foto"
            }

            itemView.setOnClickListener { onItemClick(mascota) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MascotaViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mascota, parent, false)
        return MascotaViewHolder(vista)
    }

    override fun onBindViewHolder(holder: MascotaViewHolder, position: Int) {
        holder.bind(mascotas[position])
    }

    override fun getItemCount(): Int = mascotas.size

    /** Reemplaza los elementos mostrados y refresca el RecyclerView. */
    fun actualizarLista(nuevaLista: List<Mascota>) {
        mascotas = nuevaLista
        notifyDataSetChanged()
    }

    /** Texto "3 años · 12.5 kg" (el peso se omite si no se registró). */
    private fun textoEdadYPeso(mascota: Mascota): String {
        val edad = if (mascota.edad == 1) "1 año" else "${mascota.edad} años"
        if (mascota.peso <= 0.0) return edad
        val peso = if (mascota.peso % 1.0 == 0.0) {
            mascota.peso.toInt().toString()   // 12.0 -> "12"
        } else {
            mascota.peso.toString()           // 12.5 -> "12.5"
        }
        return "$edad · $peso kg"
    }
}
