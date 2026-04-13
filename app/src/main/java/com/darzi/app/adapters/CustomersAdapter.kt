package com.darzi.app.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.darzi.app.databinding.ItemCustomerBinding
import com.darzi.app.models.Customer

class CustomersAdapter(
    private var customers: List<Customer>,
    private val onClick: (Customer) -> Unit
) : RecyclerView.Adapter<CustomersAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemCustomerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemCustomerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val customer = customers[position]
        with(holder.binding) {
            tvCustomerName.text = customer.name
            tvCustomerPhone.text = customer.phone
            tvCustomerEmail.text = customer.email.ifEmpty { "No email" }
            root.setOnClickListener { onClick(customer) }
        }
    }

    override fun getItemCount() = customers.size

    fun updateCustomers(newCustomers: List<Customer>) {
        customers = newCustomers
        notifyDataSetChanged()
    }
}
