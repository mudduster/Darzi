package com.darzi.app.customer

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darzi.app.R
import com.darzi.app.adapters.OrdersAdapter
import com.darzi.app.admin.AdminDashboardActivity
import com.darzi.app.auth.LoginActivity
import com.darzi.app.databinding.ActivityCustomerDashboardBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.utils.Constants
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class CustomerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerDashboardBinding
    private lateinit var adapter: OrdersAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "My Orders"

        adapter = OrdersAdapter(emptyList()) { order ->
            startActivity(Intent(this, OrderDetailActivity::class.java).apply {
                putExtra(Constants.KEY_ORDER_ID, order.id)
            })
        }
        binding.recyclerOrders.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.recyclerOrders.adapter = adapter

        loadOrders()
    }

    override fun onResume() {
        super.onResume()
        loadOrders()
    }

    private fun loadOrders() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                val user = FirestoreService.getUser(uid)
                val phone = user?.phone ?: return@launch

                val orders = FirestoreService.getOrdersByCustomerPhone(phone)
                adapter.updateOrders(orders)

                binding.tvEmpty.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
                binding.tvWelcome.text = "Welcome, ${user.name}"

                // Summary
                binding.tvTotal.text = orders.size.toString()
                binding.tvActive.text = orders.count { it.status != Constants.STATUS_DELIVERED }.toString()
                binding.tvReady.text = orders.count { it.status == Constants.STATUS_READY }.toString()

            } catch (e: Exception) {
                Snackbar.make(binding.root, "Failed to load orders", Snackbar.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.menu_customer, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_become_admin -> {
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (uid != null) {
                    lifecycleScope.launch {
                        try {
                            FirestoreService.setUserRole(uid, Constants.ROLE_ADMIN)
                            startActivity(Intent(this@CustomerDashboardActivity, AdminDashboardActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            })
                        } catch (e: Exception) {
                            Snackbar.make(binding.root, "Failed: ${e.message}", Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
                true
            }
            R.id.action_logout -> {
                FirebaseAuth.getInstance().signOut()
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
