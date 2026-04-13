package com.darzi.app.customer

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darzi.app.databinding.ActivityOrderDetailBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.models.Order
import com.darzi.app.utils.Constants
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class OrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailBinding
    private var orderId: String = ""
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.apply {
            title = "Order Details"
            setDisplayHomeAsUpEnabled(true)
        }

        orderId = intent.getStringExtra(Constants.KEY_ORDER_ID) ?: run { finish(); return }
        loadOrder()
    }

    private fun loadOrder() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val order = FirestoreService.getOrder(orderId)
                order?.let { displayOrder(it) } ?: run {
                    Snackbar.make(binding.root, "Order not found", Snackbar.LENGTH_LONG).show()
                    finish()
                }
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Failed to load order", Snackbar.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun displayOrder(o: Order) {
        binding.tvOrderNumber.text = o.orderNumber
        binding.tvGarmentType.text = o.garmentType
        binding.tvFabric.text = "${o.fabric} — ${o.fabricColor}"
        binding.tvStyle.text = o.style.ifEmpty { "Not specified" }
        binding.tvCurrentStatus.text = o.status
        binding.tvPrice.text = "Rs. ${o.price.toInt()}"
        binding.tvAdvance.text = "Rs. ${o.advancePaid.toInt()}"
        binding.tvBalance.text = "Rs. ${(o.price - o.advancePaid).toInt()}"
        binding.tvCreatedAt.text = dateFormat.format(Date(o.createdAt))

        // Progress indicators for status stages
        val statuses = Constants.ORDER_STATUSES
        val currentIndex = statuses.indexOf(o.status)
        binding.statusProgressBar.max = statuses.size - 1
        binding.statusProgressBar.progress = if (currentIndex >= 0) currentIndex else 0

        // Status history
        val historyText = o.statusHistory.joinToString("\n\n") {
            "✓ ${it.status}${if (it.note.isNotEmpty()) "\n   ${it.note}" else ""}\n   ${dateFormat.format(Date(it.timestamp))}"
        }
        binding.tvStatusHistory.text = historyText.ifEmpty { "No updates yet" }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
