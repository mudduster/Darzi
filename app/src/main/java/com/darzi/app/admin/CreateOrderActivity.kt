package com.darzi.app.admin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.darzi.app.databinding.ActivityCreateOrderBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.firebase.StorageService
import com.darzi.app.models.Customer
import com.darzi.app.models.Order
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class CreateOrderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateOrderBinding
    private var customers: List<Customer> = emptyList()
    private var selectedCustomer: Customer? = null
    private var selectedDeliveryDate: Long = 0L
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private var pendingClothPhotoUri: Uri? = null
    private var cameraClothUri: Uri? = null

    companion object {
        private const val REQ_CLOTH_CAMERA = 201
        private const val REQ_CLOTH_GALLERY = 202
        private const val REQ_CAMERA_PERMISSION = 203
    }

    private val garmentTypes = listOf(
        "Shalwar Kameez", "Shirt", "Trouser", "Suit", "Sherwani",
        "Waistcoat", "Kurta", "Lehnga", "Other"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateOrderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.apply {
            title = "New Order"
            setDisplayHomeAsUpEnabled(true)
        }

        setupGarmentTypeDropdown()
        setupDatePicker()
        loadCustomers()

        binding.btnSaveOrder.setOnClickListener { saveOrder() }
        binding.btnNewCustomer.setOnClickListener {
            startActivity(Intent(this, CustomerDetailActivity::class.java))
        }
        binding.btnSelectClothPhoto.setOnClickListener { showClothPhotoDialog() }
        binding.ivClothPhoto.setOnClickListener { showClothPhotoDialog() }
    }

    override fun onResume() {
        super.onResume()
        loadCustomers()
    }

    private fun setupDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Delivery Date")
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointForward.now())
                    .build()
            )
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            selectedDeliveryDate = selection
            binding.etDeliveryDate.setText(dateFormat.format(Date(selection)))
        }

        binding.etDeliveryDate.setOnClickListener {
            if (!picker.isAdded) picker.show(supportFragmentManager, "DATE_PICKER")
        }
    }

    private fun setupGarmentTypeDropdown() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, garmentTypes)
        binding.actvGarmentType.setAdapter(adapter)
        binding.actvGarmentType.setOnItemClickListener { _, _, position, _ ->
            updateMeasurementSections(garmentTypes[position])
        }
    }

    private fun updateMeasurementSections(garmentType: String) {
        val showUpper: Boolean
        val showLower: Boolean
        val showBlouse: Boolean
        val showSkirt: Boolean
        val showSleeve: Boolean
        val lengthLabel: String

        when (garmentType) {
            "Shirt" -> {
                showUpper = true; showLower = false; showBlouse = false; showSkirt = false
                showSleeve = true; lengthLabel = "Shirt Length"
            }
            "Trouser" -> {
                showUpper = false; showLower = true; showBlouse = false; showSkirt = false
                showSleeve = false; lengthLabel = "Length"
            }
            "Shalwar Kameez" -> {
                showUpper = true; showLower = true; showBlouse = false; showSkirt = false
                showSleeve = true; lengthLabel = "Kameez Length"
            }
            "Suit" -> {
                showUpper = true; showLower = true; showBlouse = false; showSkirt = false
                showSleeve = true; lengthLabel = "Jacket Length"
            }
            "Sherwani" -> {
                showUpper = true; showLower = false; showBlouse = false; showSkirt = false
                showSleeve = true; lengthLabel = "Sherwani Length"
            }
            "Waistcoat" -> {
                showUpper = true; showLower = false; showBlouse = false; showSkirt = false
                showSleeve = false; lengthLabel = "Waistcoat Length"
            }
            "Kurta" -> {
                showUpper = true; showLower = false; showBlouse = false; showSkirt = false
                showSleeve = true; lengthLabel = "Kurta Length"
            }
            "Lehnga" -> {
                showUpper = false; showLower = false; showBlouse = true; showSkirt = true
                showSleeve = false; lengthLabel = "Length"
            }
            else -> { // Other
                showUpper = true; showLower = true; showBlouse = true; showSkirt = true
                showSleeve = true; lengthLabel = "Length"
            }
        }

        binding.sectionUpperBody.visibility = if (showUpper) View.VISIBLE else View.GONE
        binding.sectionLowerBody.visibility = if (showLower) View.VISIBLE else View.GONE
        binding.sectionBlouse.visibility = if (showBlouse) View.VISIBLE else View.GONE
        binding.sectionSkirt.visibility = if (showSkirt) View.VISIBLE else View.GONE
        binding.tilSleeveLength.visibility = if (showSleeve) View.VISIBLE else View.GONE
        binding.tilShirtLength.hint = lengthLabel
    }

    private fun loadCustomers() {
        lifecycleScope.launch {
            try {
                customers = FirestoreService.getAllCustomers()
                val names = customers.map { "${it.name} — ${it.phone}" }
                val adapter = ArrayAdapter(
                    this@CreateOrderActivity,
                    android.R.layout.simple_dropdown_item_1line,
                    names
                )
                binding.actvCustomer.setAdapter(adapter)
                binding.actvCustomer.setOnItemClickListener { _, _, position, _ ->
                    selectedCustomer = customers[position]
                    fillMeasurements(selectedCustomer!!)
                }
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Failed to load customers", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun fillMeasurements(c: Customer) {
        // Upper body
        binding.etCollar.setText(c.collar)
        binding.etChest.setText(c.chest)
        binding.etWaist.setText(c.waist)
        binding.etShoulder.setText(c.shoulder)
        binding.etSleeveLength.setText(c.sleeveLength)
        binding.etShirtLength.setText(c.shirtLength)
        // Lower body
        binding.etTrouserWaist.setText(c.trouserWaist)
        binding.etHips.setText(c.hips)
        binding.etThigh.setText(c.thigh)
        binding.etKnee.setText(c.knee)
        binding.etInseam.setText(c.inseam)
        binding.etTrouserLength.setText(c.trouserLength)
        binding.etBottom.setText(c.bottom)
        // Blouse
        binding.etBlouseChest.setText(c.blouseChest)
        binding.etBlouseShoulder.setText(c.blouseShoulder)
        binding.etBlouseSleeveLength.setText(c.blouseSleeveLength)
        binding.etBlouseBack.setText(c.blouseBack)
        // Lehnga
        binding.etLehngaWaist.setText(c.lehngaWaist)
        binding.etLehngaHips.setText(c.lehngaHips)
        binding.etLehngaLength.setText(c.lehngaLength)
    }

    // ── Cloth Photo ───────────────────────────────────────────────────────

    private fun showClothPhotoDialog() {
        AlertDialog.Builder(this)
            .setTitle("Cloth Photo")
            .setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                if (which == 0) openClothCamera() else openClothGallery()
            }
            .show()
    }

    private fun openClothCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQ_CAMERA_PERMISSION)
            return
        }
        val photoFile = File(cacheDir, "photos/cloth_${System.currentTimeMillis()}.jpg").also { it.parentFile?.mkdirs() }
        cameraClothUri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
        startActivityForResult(
            Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply { putExtra(MediaStore.EXTRA_OUTPUT, cameraClothUri) },
            REQ_CLOTH_CAMERA
        )
    }

    private fun openClothGallery() {
        startActivityForResult(
            Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
            REQ_CLOTH_GALLERY
        )
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CAMERA_PERMISSION && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            openClothCamera()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        val uri = when (requestCode) {
            REQ_CLOTH_CAMERA  -> cameraClothUri
            REQ_CLOTH_GALLERY -> data?.data
            else              -> null
        } ?: return
        pendingClothPhotoUri = uri
        Glide.with(this).load(uri).centerCrop().into(binding.ivClothPhoto)
    }

    private fun saveOrder() {
        val customer = selectedCustomer
        if (customer == null) { showError("Please select a customer"); return }
        val garmentType = binding.actvGarmentType.text.toString().trim()
        if (garmentType.isEmpty()) { showError("Please select a garment type"); return }
        val priceStr = binding.etPrice.text.toString().trim()
        if (priceStr.isEmpty()) { showError("Please enter the price"); return }

        setLoading(true)
        lifecycleScope.launch {
            try {
                // Generate a temp ID for photo upload before Firestore saves
                val tempId = "order_${System.currentTimeMillis()}"
                val clothPhotoUrl = pendingClothPhotoUri?.let { uri ->
                    StorageService.uploadClothPhoto(tempId, uri)
                } ?: ""

                val order = Order(
                    customerId = customer.id,
                    customerName = customer.name,
                    customerPhone = customer.phone,
                    garmentType = garmentType,
                    fabric = binding.etFabric.text.toString().trim(),
                    fabricColor = binding.etFabricColor.text.toString().trim(),
                    style = binding.etStyle.text.toString().trim(),
                    specialInstructions = binding.etSpecialInstructions.text.toString().trim(),
                    // Upper body
                    collar = binding.etCollar.text.toString().trim(),
                    chest = binding.etChest.text.toString().trim(),
                    waist = binding.etWaist.text.toString().trim(),
                    shoulder = binding.etShoulder.text.toString().trim(),
                    sleeveLength = binding.etSleeveLength.text.toString().trim(),
                    shirtLength = binding.etShirtLength.text.toString().trim(),
                    // Lower body
                    trouserWaist = binding.etTrouserWaist.text.toString().trim(),
                    hips = binding.etHips.text.toString().trim(),
                    thigh = binding.etThigh.text.toString().trim(),
                    knee = binding.etKnee.text.toString().trim(),
                    inseam = binding.etInseam.text.toString().trim(),
                    trouserLength = binding.etTrouserLength.text.toString().trim(),
                    bottom = binding.etBottom.text.toString().trim(),
                    // Blouse
                    blouseChest = binding.etBlouseChest.text.toString().trim(),
                    blouseShoulder = binding.etBlouseShoulder.text.toString().trim(),
                    blouseSleeveLength = binding.etBlouseSleeveLength.text.toString().trim(),
                    blouseBack = binding.etBlouseBack.text.toString().trim(),
                    // Lehnga
                    lehngaWaist = binding.etLehngaWaist.text.toString().trim(),
                    lehngaHips = binding.etLehngaHips.text.toString().trim(),
                    lehngaLength = binding.etLehngaLength.text.toString().trim(),
                    price = priceStr.toDoubleOrNull() ?: 0.0,
                    advancePaid = binding.etAdvancePaid.text.toString().toDoubleOrNull() ?: 0.0,
                    estimatedDelivery = selectedDeliveryDate,
                    status = "Received",
                    clothPhotoUrl = clothPhotoUrl
                )
                FirestoreService.saveOrder(order)
                Snackbar.make(binding.root, "Order created successfully!", Snackbar.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                showError(e.message ?: "Failed to save order")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSaveOrder.isEnabled = !loading
    }

    private fun showError(msg: String) {
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
