package com.example.autorent

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.autorent.data.local.entity.Car

class CarListAdapter(
    private val onCarClick: (Car) -> Unit,
    private val onFavClick: (Car) -> Unit
) : ListAdapter<Car, CarListAdapter.CarViewHolder>(DiffCallback) {

    object DiffCallback : DiffUtil.ItemCallback<Car>() {
        override fun areItemsTheSame(old: Car, new: Car): Boolean = old.id == new.id
        override fun areContentsTheSame(old: Car, new: Car): Boolean = old == new
    }

    inner class CarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvInfo: TextView = itemView.findViewById(R.id.tvInfo)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val ivPhoto: ImageView = itemView.findViewById(R.id.ivPhoto)
        private val ivFav: ImageView = itemView.findViewById(R.id.ivFav)

        fun bind(car: Car) {
            tvTitle.text = car.name
            tvPrice.text = "${car.pricePerDay.toInt()}$/day"
            tvInfo.text = "${car.category} / ${if (car.hasAC) "AC" else "no AC"}"

            // картинка
            val imageNameSafe = car.imageName ?: ""
            val resId = if (imageNameSafe.isNotBlank()) {
                itemView.context.resources.getIdentifier(
                    imageNameSafe,
                    "drawable",
                    itemView.context.packageName
                )
            } else 0

            if (resId != 0) {
                ivPhoto.setImageResource(resId)
            } else {
                ivPhoto.setImageDrawable(null)
            }

            // цвет сердечка по isFavorite
            val ctx = itemView.context
            val activeColor = ContextCompat.getColor(ctx, R.color.bottom_nav_icon_active)   // красный
            val inactiveColor = ContextCompat.getColor(ctx, R.color.bottom_nav_icon_inactive)

            ivFav.setColorFilter(if (car.isFavorite) activeColor else inactiveColor)

            // клик по всей карточке → детали авто
            itemView.setOnClickListener {
                onCarClick(car)
            }

            // клик по сердечку → избранное
            ivFav.setOnClickListener {
                onFavClick(car)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_car, parent, false)
        return CarViewHolder(view)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
