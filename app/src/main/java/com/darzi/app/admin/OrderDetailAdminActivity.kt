package com.darzi.app.admin

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.darzi.app.databinding.ActivityOrderDetailAdminBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.models.Order
import com.darzi.app.utils.Constants
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class OrderDetailAdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailAdminBinding
    private var orderId: String = ""
    private var order: Order? = null
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderDetailAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.apply {
            title = "Order Details"
            setDisplayHomeAsUpEnabled(true)
        }

        orderId = intent.getStringExtra(Constants.KEY_ORDER_ID) ?: run { finish(); return }
        loadOrder()

        binding.btnUpdateStatus.setOnClickListener { showStatusDialog() }
        binding.btnDeleteOrder.setOnClickListener { confirmDelete() }
    }

    private fun loadOrder() {
        setLoading(true)
        lifecycleScope.launch {
            try {
                order = FirestoreService.getOrder(orderId)
                order?.let { displayOrder(it) } ?: run {
                    showError("Order not found")
                    finish()
                }
            } catch (e: Exception) {
                showError("Failed to load order")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun displayOrder(o: Order) {
        binding.tvOrderNumber.text = o.orderNumber
        binding.tvCustomerName.text = o.customerName
        binding.tvCustomerPhone.text = o.customerPhone
        binding.tvGarmentType.text = o.garmentType
        binding.tvFabric.text = "${o.fabric} — ${o.fabricColor}"
        binding.tvStyle.text = o.style.ifEmpty { "Not specified" }
        binding.tvSpecialInstructions.text = o.specialInstructions.ifEmpty { "None" }
        binding.tvCurrentStatus.text = o.status
        binding.tvPrice.text = "Rs. ${o.price.toInt()}"
        binding.tvAdvance.text = "Rs. ${o.advancePaid.toInt()}"
        binding.tvBalance.text = "Rs. ${(o.price - o.advancePaid).toInt()}"
        binding.tvCreatedAt.text = dateFormat.format(Date(o.createdAt))
        if (o.estimatedDelivery > 0) {
            binding.tvDeliveryDate.text = "Delivery: ${SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(Date(o.estimatedDelivery))}"
            binding.tvDeliveryDate.visibility = View.VISIBLE
        }

        // Measurements — upper body
        binding.tvChest.text = o.chest.display()
        binding.tvWaist.text = o.waist.display()
        binding.tvHips.text = o.hips.display()
        binding.tvShoulder.text = o.shoulder.display()
        binding.tvSleeveLength.text = o.sleeveLength.display()
        binding.tvShirtLength.text = o.shirtLength.display()
        // Lower body
        binding.tvTrouserWaist.text = o.trouserWaist.display()
        binding.tvTrouserLength.text = o.trouserLength.display()
        binding.tvInseam.text = o.inseam.display()
        binding.tvCollar.text = o.collar.display()
        binding.tvThigh.text = o.thigh.display()
        binding.tvKnee.text = o.knee.display()
        binding.tvBottom.text = o.bottom.display()
        // Blouse
        binding.tvBlouseChest.text = o.blouseChest.display()
        binding.tvBlouseShoulder.text = o.blouseShoulder.display()
        binding.tvBlouseSleeveLength.text = o.blouseSleeveLength.display()
        binding.tvBlouseBack.text = o.blouseBack.display()
        // Lehnga
        binding.tvLehngaWaist.text = o.lehngaWaist.display()
        binding.tvLehngaHips.text = o.lehngaHips.display()
        binding.tvLehngaLength.text = o.lehngaLength.display()

        // Cloth photo
        if (o.clothPhotoUrl.isNotEmpty()) {
            binding.cardClothPhoto.visibility = View.VISIBLE
            Glide.with(this).load(o.clothPhotoUrl).centerCrop().into(binding.ivClothPhoto)
        }

        // Hide measurement cards that have no data
        val hasUpper = listOf(o.collar, o.chest, o.waist, o.shoulder, o.sleeveLength, o.shirtLength).any { it.isNotEmpty() }
        val hasLower = listOf(o.trouserWaist, o.hips, o.thigh, o.knee, o.inseam, o.trouserLength, o.bottom).any { it.isNotEmpty() }
        val hasBlouse = listOf(o.blouseChest, o.blouseShoulder, o.blouseSleeveLength, o.blouseBack).any { it.isNotEmpty() }
        val hasSkirt = listOf(o.lehngaWaist, o.lehngaHips, o.lehngaLength).any { it.isNotEmpty() }
        binding.cardUpperBody.visibility = if (hasUpper) View.VISIBLE else View.GONE
        binding.cardLowerBody.visibility = if (hasLower) View.VISIBLE else View.GONE
        binding.cardBlouse.visibility = if (hasBlouse) View.VISIBLE else View.GONE
        binding.cardSkirt.visibility = if (hasSkirt) View.VISIBLE else View.GONE

        // Status history
        val historyText = o.statusHistory.joinToString("\n") {
            "• ${it.status}${if (it.note.isNotEmpty()) " — ${it.note}" else ""}\n  ${dateFormat.format(Date(it.timestamp))}"
        }
        binding.tvStatusHistory.text = historyText.ifEmpty { "No history" }
    }

    private fun showStatusDialog() {
        val currentOrder = order ?: return
        val statuses = Constants.ORDER_STATUSES.toTypedArray()

        var noteText = ""
        val dialogView = layoutInflater.inflate(android.R.layout.select_dialog_singlechoice, null)

        AlertDialog.Builder(this)
            .setTitle("Update Order Status")
            .setSingleChoiceItems(statuses, statuses.indexOf(currentOrder.status)) { _, _ -> }
            .setView(android.widget.EditText(this).also {
                it.hint = "Add a note (optional)"
                it.setPadding(48, 16, 48, 16)
                it.addTextChangedListener(object : android.text.TextWatcher {
                    override fun afterTextChanged(s: android.text.Editable?) { noteText = s.toString() }
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                })
            })
            .setPositiveButton("Update") { dialog, _ ->
                val listView = (dialog as AlertDialog).listView
                val selectedIndex = listView.checkedItemPosition
                if (selectedIndex >= 0) {
                    updateStatus(statuses[selectedIndex], noteText)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateStatus(newStatus: String, note: String) {
        setLoading(true)
        lifecycleScope.launch {
            try {
                FirestoreService.updateOrderStatus(orderId, newStatus, note)
                Snackbar.make(binding.root, "Status updated to: $newStatus", Snackbar.LENGTH_SHORT).show()
                loadOrder()
                offerSmsNotification(newStatus)
            } catch (e: Exception) {
                showError("Failed to update status")
                setLoading(false)
            }
        }
    }

    private fun offerSmsNotification(newStatus: String) {
        val o = order ?: return
        val phone = o.customerPhone.ifEmpty { return }

        AlertDialog.Builder(this)
            .setTitle("Send SMS to Customer?")
            .setMessage("Notify ${o.customerName} that their ${o.garmentType} is now: $newStatus")
            .setPositiveButton("Send SMS") { _, _ -> sendSms(phone, o, newStatus) }
            .setNegativeButton("Skip", null)
            .show()
    }

    private fun sendSms(phone: String, o: Order, status: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), 200)
            return
        }
        try {
            val msg = "Dear ${o.customerName}, your ${o.garmentType} order (${o.orderNumber}) is now: $status. - Darzi"
            @Suppress("DEPRECATION")
            SmsManager.getDefault().sendTextMessage(phone, null, msg, null, null)
            Snackbar.make(binding.root, "SMS sent to $phone", Snackbar.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Snackbar.make(binding.root, "SMS failed: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Delete Order")
            .setMessage("Are you sure you want to delete this order? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        FirestoreService.deleteOrder(orderId)
                        finish()
                    } catch (e: Exception) {
                        showError("Failed to delete order")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun showError(msg: String) {
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
    }

    private fun String.display() = if (isEmpty()) "—" else "$this\""

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
