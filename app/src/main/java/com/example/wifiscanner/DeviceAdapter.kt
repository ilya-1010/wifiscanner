package com.example.wifiscanner

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DeviceAdapter(private val source: MutableList<Device>) :
    RecyclerView.Adapter<DeviceAdapter.VH>() {

    private val shown = mutableListOf<Device>()
    private var query = ""

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.title)
        val subtitle: TextView = v.findViewById(R.id.subtitle)
        val state: TextView = v.findViewById(R.id.state)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_device, parent, false))

    override fun getItemCount() = shown.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val d = shown[pos]
        // только text = ..., никакого HTML — XSS невозможен
        h.title.text = if (d.hostname.isNotBlank()) d.hostname
                       else "Устройство ${d.ip.substringAfterLast('.')}"
        h.subtitle.text = "${d.ip}  •  ${d.mac}${if (d.vendor.isEmpty()) "" else "  •  ${d.vendor}"}${if (d.model.isEmpty()) "" else "  •  ${d.model}"}"
        h.state.text = if (d.reachable) "${d.kind} • онлайн" else "${d.kind} • давно не отвечал"
        h.itemView.setOnClickListener {
            val c = h.itemView.context
            val pad = (20 * c.resources.displayMetrics.density).toInt()
            val box = android.widget.LinearLayout(c)
            box.orientation = android.widget.LinearLayout.VERTICAL
            box.setPadding(pad, pad, pad, pad)
            fun row(l: String, v: String) {
                if (v.isNotBlank()) {
                    val t = android.widget.TextView(c)
                    t.text = l + ": " + v
                    t.textSize = 15f
                    box.addView(t)
                }
            }
            row("Имя", d.hostname)
            row("IP", d.ip)
            row("MAC", d.mac)
            row("Производитель", d.vendor)
            row("Модель", d.model)
            row("Тип", d.kind)
            row("Статус", if (d.reachable) "онлайн" else "давно не отвечал")
            androidx.appcompat.app.AlertDialog.Builder(c).setTitle(if (d.hostname.isNotBlank()) d.hostname else "Устройство " + d.ip).setView(box).setPositiveButton("Закрыть", null).show()
        }
    }

    fun filter(q: String) {
        query = q.trim()
        refilter()
    }

    fun refilter() {
        val q = query
        shown.clear()
        if (q.isEmpty()) shown.addAll(source)
        else shown.addAll(source.filter {
            it.ip.contains(q, true) || it.mac.contains(q, true) ||
                it.hostname.contains(q, true) || it.vendor.contains(q, true) ||
                it.kind.contains(q, true)
        })
        notifyDataSetChanged()
    }
}
