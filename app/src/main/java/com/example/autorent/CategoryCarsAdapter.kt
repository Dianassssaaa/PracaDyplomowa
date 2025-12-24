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

class CategoryCarsAdapter(
    private val onItemClick: (Car) -> Unit,
    private val onFavClick: (Car) -> Unit
) : ListAdapter<Car, CategoryCarsAdapter.CarViewHolder>(DiffCallback) {

    object DiffCallback : DiffUtil.ItemCallback<Car>() {
        override fun areItemsTheSame(oldItem: Car, newItem: Car): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Car, newItem: Car): Boolean =
            oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_car, parent, false)
        return CarViewHolder(view, onItemClick, onFavClick)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class CarViewHolder(
        itemView: View,
        private val onClick: (Car) -> Unit,
        private val onFavClick: (Car) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvInfo: TextView = itemView.findViewById(R.id.tvInfo)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val ivPhoto: ImageView = itemView.findViewById(R.id.ivPhoto)
        private val ivFav: ImageView = itemView.findViewById(R.id.ivFav)

        fun bind(car: Car) {
            tvTitle.text = car.name
            tvPrice.text = "${car.pricePerDay.toInt()}$/day"
            tvInfo.text = "${car.category} / ${if (car.hasAC) "AC" else "no AC"}"

            val resId = itemView.context.resources.getIdentifier(
                car.imageName ?: "",
                "drawable",
                itemView.context.packageName
            )
            if (resId != 0) {
                ivPhoto.setImageResource(resId)
            } else {
                ivPhoto.setImageDrawable(null)
            }

            val ctx = itemView.context
            val activeColor =
                ContextCompat.getColor(ctx, R.color.bottom_nav_icon_active)
            val inactiveColor =
                ContextCompat.getColor(ctx, R.color.bottom_nav_icon_inactive)

            ivFav.setColorFilter(if (car.isFavorite) activeColor else inactiveColor)

            itemView.setOnClickListener { onClick(car) }
            ivFav.setOnClickListener { onFavClick(car) }
        }
    }
}
