package com.example.proyecto_1_pataaldia.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.example.proyecto_1_pataaldia.R
import com.example.proyecto_1_pataaldia.models.Mascota

/** Adaptador sencillo para mostrar las mascotas en un ListView con tarjetas limpias. */
class MascotaAdapter(
    context: Context,
    mascotas: MutableList<Mascota>
) : ArrayAdapter<Mascota>(context, 0, mascotas) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val vista = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.item_mascota, parent, false)
        val mascota = getItem(position) ?: return vista

        vista.findViewById<TextView>(R.id.tvItemMascotaNombre).text = mascota.nombre
        vista.findViewById<TextView>(R.id.tvItemMascotaDetalle).text =
            "${mascota.especie} · ${mascota.edad} años · ${mascota.peso} kg"
        return vista
    }
}
