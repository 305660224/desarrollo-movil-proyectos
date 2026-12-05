package com.example.proyecto_1_pataaldia.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.models.Cita
import com.example.proyecto_1_pataaldia.utils.estadoDeCita
import com.example.proyecto_1_pataaldia.utils.fechaCitaParaMostrar
import com.example.proyecto_1_pataaldia.utils.horaCitaParaMostrar

/** Adaptador de RecyclerView para mostrar las citas veterinarias con categoría e indicador GPS. */
class CitaAdapter(
    private var citas: List<Cita> = emptyList(),
    private val onItemClick: (Cita) -> Unit
) : RecyclerView.Adapter<CitaAdapter.CitaViewHolder>() {

    inner class CitaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvMotivo: TextView = itemView.findViewById(R.id.tvItemCitaMotivo)
        private val tvEstado: TextView = itemView.findViewById(R.id.tvItemCitaEstado)
        private val tvCategoria: TextView = itemView.findViewById(R.id.tvItemCitaCategoria)
        private val tvFechaHora: TextView = itemView.findViewById(R.id.tvItemCitaFechaHora)
        private val tvVeterinaria: TextView = itemView.findViewById(R.id.tvItemCitaVeterinaria)
        private val tvGps: TextView = itemView.findViewById(R.id.tvItemCitaGps)

        fun bind(cita: Cita) {
            tvMotivo.text = cita.motivo
            tvCategoria.text = cita.categoria
            tvFechaHora.text =
                "${fechaCitaParaMostrar(cita.fechaHora)} a las ${horaCitaParaMostrar(cita.fechaHora)}"
            tvVeterinaria.text = cita.veterinaria

            val estado = estadoDeCita(cita.fechaHora)
            tvEstado.text = estado.etiqueta
            tvEstado.setTextColor(estado.color)

            val tieneGps = cita.latitud != null && cita.longitud != null
            tvGps.visibility = if (tieneGps) View.VISIBLE else View.GONE

            itemView.setOnClickListener { onItemClick(cita) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CitaViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cita, parent, false)
        return CitaViewHolder(vista)
    }

    override fun onBindViewHolder(holder: CitaViewHolder, position: Int) {
        holder.bind(citas[position])
    }

    override fun getItemCount(): Int = citas.size

    /** Reemplaza los elementos mostrados y refresca el RecyclerView. */
    fun actualizarLista(nuevaLista: List<Cita>) {
        citas = nuevaLista
        notifyDataSetChanged()
    }
}
