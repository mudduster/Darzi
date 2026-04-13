package com.darzi.app.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.darzi.app.R
import com.darzi.app.databinding.ItemOrderBinding
import com.darzi.app.models.Order
import com.darzi.app.utils.Constants
import java.text.SimpleDateFormat
import java.util.*

class OrdersAdapter(
    private var orders: List<Order>,
    private val onClick: (Order) -> Unit
) : RecyclerView.Adapter<OrdersAdapter.ViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    inner class ViewHolder(val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        with(holder.binding) {
            tvOrderNumber.text = order.orderNumber
            tvCustomerName.text = order.customerName
            tvGarmentType.text = order.garmentType
            tvStatus.text = order.status
            tvDate.text = dateFormat.format(Date(order.createdAt))
            tvPrice.text = "Rs. ${order.price.toInt()}"

            tvStatus.setBackgroundColor(getStatusColor(root.context, order.status))

            root.setOnClickListener { onClick(order) }
        }
    }

    override fun getItemCount() = orders.size

    fun updateOrders(newOrders: List<Order>) {
        orders = newOrders
        notifyDataSetChanged()
    }

    private fun getStatusColor(context: Context, status: String): Int {
        return when (status) {
            Constants.STATUS_RECEIVED -> ContextCompat.getColor(context, R.color.status_received)
            Constants.STATUS_CUTTING -> ContextCompat.getColor(context, R.color.status_cutting)
            Constants.STATUS_STITCHING -> ContextCompat.getColor(context, R.color.status_stitching)
            Constants.STATUS_QUALITY_CHECK -> ContextCompat.getColor(context, R.color.status_qc)
            Constants.STATUS_READY -> ContextCompat.getColor(context, R.color.status_ready)
            Constants.STATUS_DELIVERED -> ContextCompat.getColor(context, R.color.status_delivered)
            else -> ContextCompat.getColor(context, R.color.status_received)
        }
    }
}
