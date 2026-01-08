package com.example.autorent

import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

class ImagePagerAdapter(
    private val images: List<Int>,
    private val cropIds: Set<Int> = emptySet()
) : RecyclerView.Adapter<ImagePagerAdapter.VH>() {

    class VH(val iv: ImageView) : RecyclerView.ViewHolder(iv)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val iv = ImageView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // Базово пусть будет FIT_CENTER (как у вас «норм» на 1-2 фотке)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
        }
        return VH(iv)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val id = images[position]
        if (cropIds.contains(id)) {
            holder.iv.scaleType = ImageView.ScaleType.CENTER_CROP
            holder.iv.adjustViewBounds = false
        } else {
            holder.iv.scaleType = ImageView.ScaleType.FIT_CENTER
            holder.iv.adjustViewBounds = true
        }
        holder.iv.setImageResource(id)
    }

    override fun getItemCount() = images.size
}
