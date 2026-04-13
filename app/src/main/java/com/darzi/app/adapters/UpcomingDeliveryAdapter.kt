package com.darzi.app.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.darzi.app.R
import com.darzi.app.databinding.ItemUpcomingDeliveryBinding
import com.darzi.app.models.Order
import java.util.concurrent.TimeUnit

class UpcomingDeliveryAdapter(
    private var orders: List<Order>,
    private val onClick: (Order) -> Unit
) : RecyclerView.Adapter<UpcomingDeliveryAdapter.VH>() {

    inner class VH(val binding: ItemUpcomingDeliveryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemUpcomingDeliveryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val order = orders[position]
        val now = System.currentTimeMillis()
        val daysLeft = TimeUnit.MILLISECONDS.toDays(order.estimatedDelivery - now)

        with(holder.binding) {
            tvCustomerName.text = order.customerName
            tvGarmentType.text = order.garmentType
            tvOrderNumber.text = order.orderNumber

            val (label, colorRes) = when {
                daysLeft < 0  -> "Overdue"  to R.color.status_cutting
                daysLeft == 0L -> "Today"   to R.color.status_cutting
                daysLeft == 1L -> "Tomorrow" to R.color.status_stitching
                else           -> "In $daysLeft days" to R.color.status_ready
            }
            tvDaysLeft.text = label
            tvDaysLeft.backgroundTintList =
                ContextCompat.getColorStateList(root.context, colorRes)

            root.setOnClickListener { onClick(order) }
        }
    }

    override fun getItemCount() = orders.size

    fun update(list: List<Order>) { orders = list; notifyDataSetChanged() }
}
