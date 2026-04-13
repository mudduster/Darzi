package com.darzi.app.admin

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.*
import com.darzi.app.R
import com.darzi.app.adapters.OrdersAdapter
import com.darzi.app.adapters.UpcomingDeliveryAdapter
import com.darzi.app.auth.LoginActivity
import com.darzi.app.databinding.ActivityAdminDashboardBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.utils.Constants
import com.darzi.app.workers.DeliveryReminderWorker
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding
    private lateinit var adapter: OrdersAdapter
    private lateinit var upcomingAdapter: UpcomingDeliveryAdapter
    private var currentFilter = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Darzi Admin"

        setupOrdersList()
        setupUpcomingList()
        requestNotificationPermission()
        scheduleDeliveryReminder()
        loadOrders()

        binding.fabNewOrder.setOnClickListener {
            startActivity(Intent(this, CreateOrderActivity::class.java))
        }

        binding.chipAll.setOnClickListener { applyFilter("All") }
        binding.chipReceived.setOnClickListener { applyFilter(Constants.STATUS_RECEIVED) }
        binding.chipReady.setOnClickListener { applyFilter(Constants.STATUS_READY) }
        binding.chipDelivered.setOnClickListener { applyFilter(Constants.STATUS_DELIVERED) }
    }

    override fun onResume() {
        super.onResume()
        loadOrders()
    }

    private fun setupOrdersList() {
        adapter = OrdersAdapter(emptyList()) { order ->
            startActivity(Intent(this, OrderDetailAdminActivity::class.java).apply {
                putExtra(Constants.KEY_ORDER_ID, order.id)
            })
        }
        binding.recyclerOrders.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.recyclerOrders.adapter = adapter
    }

    private fun setupUpcomingList() {
        upcomingAdapter = UpcomingDeliveryAdapter(emptyList()) { order ->
            startActivity(Intent(this, OrderDetailAdminActivity::class.java).apply {
                putExtra(Constants.KEY_ORDER_ID, order.id)
            })
        }
        binding.recyclerUpcoming.adapter = upcomingAdapter
    }

    private fun loadOrders() {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val orders = FirestoreService.getAllOrders()
                val filtered = if (currentFilter == "All") orders
                else orders.filter { it.status == currentFilter }

                adapter.updateOrders(filtered)
                binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
                updateStats(orders)
                updateUpcomingDeliveries(orders)
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Failed to load orders: ${e.message}", Snackbar.LENGTH_LONG).show()
            } finally {
                setLoading(false)
            }
        }
    }

    private fun updateUpcomingDeliveries(orders: List<com.darzi.app.models.Order>) {
        val now = System.currentTimeMillis()
        val sevenDays = TimeUnit.DAYS.toMillis(7)
        val upcoming = orders
            .filter { it.estimatedDelivery > 0 && it.status != Constants.STATUS_DELIVERED && it.estimatedDelivery <= now + sevenDays }
            .sortedBy { it.estimatedDelivery }

        if (upcoming.isEmpty()) {
            binding.sectionUpcoming.visibility = View.GONE
        } else {
            binding.sectionUpcoming.visibility = View.VISIBLE
            upcomingAdapter.update(upcoming)
        }
    }

    private fun applyFilter(filter: String) {
        currentFilter = filter
        loadOrders()
    }

    private fun updateStats(orders: List<com.darzi.app.models.Order>) {
        binding.tvTotalOrders.text = orders.size.toString()
        binding.tvActiveOrders.text = orders.count { it.status != Constants.STATUS_DELIVERED }.toString()
        binding.tvReadyOrders.text = orders.count { it.status == Constants.STATUS_READY }.toString()
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun scheduleDeliveryReminder() {
        val request = PeriodicWorkRequestBuilder<DeliveryReminderWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            DeliveryReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_admin, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_customers -> {
                startActivity(Intent(this, CustomerListActivity::class.java))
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
