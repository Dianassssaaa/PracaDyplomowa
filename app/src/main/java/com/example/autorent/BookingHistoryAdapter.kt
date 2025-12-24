package com.example.autorent

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.autorent.data.local.entity.BookingWithCar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class BookingHistoryAdapter(
    private val onDeleteClick: (BookingWithCar) -> Unit
) : RecyclerView.Adapter<BookingHistoryAdapter.VH>() {

    private var items: List<BookingWithCar> = emptyList()

    fun submit(newItems: List<BookingWithCar>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val ivPhoto: ImageView = itemView.findViewById(R.id.ivHistoryCarPhoto)
        private val tvName: TextView = itemView.findViewById(R.id.tvHistoryCarName)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvHistoryCarPrice)
        private val tvDates: TextView = itemView.findViewById(R.id.tvHistoryDates)
        private val btnDeleteArea: View = itemView.findViewById(R.id.btnHistoryDelete)

        fun bind(item: BookingWithCar, onDeleteClick: (BookingWithCar) -> Unit) {
            val car = item.car
            val booking = item.booking

            tvName.text = car.name
            tvPrice.text = String.format("$%.0f/day", car.pricePerDay)

            // Форматируем даты
            val df = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val start = df.format(Date(booking.startUtc))
            val end = df.format(Date(booking.endUtc))
            tvDates.text = "$start – $end"

            // Картинка из image_name
            val imageName = car.imageName
            if (!imageName.isNullOrBlank()) {
                val resId = itemView.context.resources.getIdentifier(
                    imageName,
                    "drawable",
                    itemView.context.packageName
                )
                if (resId != 0) {
                    ivPhoto.setImageResource(resId)
                } else {
                    ivPhoto.setImageDrawable(null)
                }
            } else {
                ivPhoto.setImageDrawable(null)
            }

            // Клик по корзине
            btnDeleteArea.setOnClickListener {
                onDeleteClick(item)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_booking_history, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position], onDeleteClick)
    }

    override fun getItemCount(): Int = items.size
}
