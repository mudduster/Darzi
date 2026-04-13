package com.darzi.app.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darzi.app.adapters.CustomersAdapter
import com.darzi.app.databinding.ActivityCustomerListBinding
import com.darzi.app.utils.Constants
import com.darzi.app.firebase.FirestoreService
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class CustomerListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerListBinding
    private lateinit var adapter: CustomersAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.apply {
            title = "Customers"
            setDisplayHomeAsUpEnabled(true)
        }

        adapter = CustomersAdapter(emptyList()) { customer ->
            startActivity(Intent(this, CustomerDetailActivity::class.java).apply {
                putExtra(Constants.KEY_CUSTOMER_ID, customer.id)
            })
        }
        binding.recyclerCustomers.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.recyclerCustomers.adapter = adapter

        binding.fabNewCustomer.setOnClickListener {
            startActivity(Intent(this, CustomerDetailActivity::class.java))
        }

        loadCustomers()
    }

    override fun onResume() {
        super.onResume()
        loadCustomers()
    }

    private fun loadCustomers() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val customers = FirestoreService.getAllCustomers()
                adapter.updateCustomers(customers)
                binding.tvEmpty.visibility = if (customers.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Failed to load customers", Snackbar.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
