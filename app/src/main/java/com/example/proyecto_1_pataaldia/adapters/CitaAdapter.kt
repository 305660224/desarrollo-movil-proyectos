package com.example.proyecto_1_pataaldia.adapters

import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.estadoDeCita
import com.example.proyecto_1_pataaldia.utils.fechaCitaParaMostrar
import com.example.proyecto_1_pataaldia.utils.horaCitaParaMostrar
import androidx.core.content.ContextCompat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * Adaptador de RecyclerView para la agenda de citas veterinarias.
 * Usa el patrón ViewHolder: cada fila reutiliza las vistas ya infladasas de [item_cita].
 *
 * @param onCitaClick se llama con la cita tocada (abre su detalle).
 */
class CitaAdapter(
    private val onCitaClick: (Cita) -> Unit
) : RecyclerView.Adapter<CitaAdapter.CitaViewHolder>() {

    private val citas = mutableListOf<Cita>()

    /** Reemplaza el contenido de la lista y refresca la pantalla. */
    fun actualizar(nuevas: List<Cita>) {
        citas.clear()
        citas.addAll(nuevas)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = citas.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CitaViewHolder {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.item_cita, parent, false)
        return CitaViewHolder(vista)
    }

    override fun onBindViewHolder(holder: CitaViewHolder, position: Int) {
        holder.enlazar(citas[position], onCitaClick)
    }

    class CitaViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        private val tvMotivo: TextView = vista.findViewById(R.id.tvItemCitaMotivo)
        private val tvEstado: TextView = vista.findViewById(R.id.tvItemCitaEstado)
        private val tvFechaHora: TextView = vista.findViewById(R.id.tvItemCitaFechaHora)
        private val tvVeterinaria: TextView = vista.findViewById(R.id.tvItemCitaVeterinaria)
        private val tvCategoria: TextView = vista.findViewById(R.id.tvItemCitaCategoria)
        private val tvUbicacion: TextView = vista.findViewById(R.id.tvItemCitaUbicacion)

        fun enlazar(cita: Cita, onClick: (Cita) -> Unit) {
            tvMotivo.text = cita.motivo
            tvFechaHora.text =
                "${fechaCitaParaMostrar(cita.fechaHora)} a las ${horaCitaParaMostrar(cita.fechaHora)}"
            tvVeterinaria.text = cita.veterinaria

            val estado = estadoDeCita(cita.fechaHora)
            tvEstado.text = estado.etiqueta
            tvEstado.setTextColor(ContextCompat.getColor(itemView.context, estado.color))

            tvCategoria.text = cita.categoria
            tvCategoria.background.mutate().setTint(colorCategoria(cita.categoria))

            // Indicador de ubicación: solo se ve si la cita tiene coordenadas guardadas.
            tvUbicacion.visibility = if (cita.tieneUbicacion) View.VISIBLE else View.GONE

            itemView.setOnClickListener { onClick(cita) }
        }

        private fun colorCategoria(categoria: String): Int {
            val color = when (categoria) {
                Cita.CATEGORIA_VACUNACION -> R.color.pata_primary
                Cita.CATEGORIA_EMERGENCIA -> R.color.pata_danger
                else -> R.color.pata_primary_dark
            }
            return ContextCompat.getColor(itemView.context, color)
        }
    }
}
