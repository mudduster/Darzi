package com.darzi.app.admin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.darzi.app.R
import com.darzi.app.databinding.ActivityCustomerDetailBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.firebase.StorageService
import com.darzi.app.models.Customer
import com.darzi.app.utils.Constants
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.io.File

class CustomerDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerDetailBinding
    private var customerId: String = ""
    private var isEditing = false
    private var savedPhotoUrl: String = ""
    private var pendingPhotoUri: Uri? = null
    private var cameraPhotoUri: Uri? = null

    companion object {
        private const val REQ_CAMERA = 101
        private const val REQ_GALLERY = 102
        private const val REQ_CAMERA_PERMISSION = 103
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        customerId = intent.getStringExtra(Constants.KEY_CUSTOMER_ID) ?: ""
        isEditing = customerId.isNotEmpty()

        supportActionBar?.apply {
            title = if (isEditing) "Edit Customer" else "New Customer"
            setDisplayHomeAsUpEnabled(true)
        }

        setupGenderSelector()
        binding.btnSelectPhoto.setOnClickListener { showPhotoSourceDialog() }
        binding.btnSaveCustomer.setOnClickListener { saveCustomer() }

        if (isEditing) {
            binding.btnDeleteCustomer.visibility = View.VISIBLE
            binding.btnDeleteCustomer.setOnClickListener { confirmDelete() }
            loadCustomer()
        }
    }

    private fun setupGenderSelector() {
        binding.rgGender.setOnCheckedChangeListener { _, checkedId ->
            applyGenderSections(checkedId)
        }
        applyGenderSections(binding.rgGender.checkedRadioButtonId)
    }

    private fun applyGenderSections(checkedId: Int) {
        val show = View.VISIBLE
        val hide = View.GONE
        when (checkedId) {
            R.id.rbMale -> {
                binding.sectionUpperBody.visibility = show
                binding.sectionLowerBody.visibility = show
                binding.sectionBlouse.visibility = hide
                binding.sectionSkirt.visibility = hide
                binding.sectionKids.visibility = hide
            }
            R.id.rbFemale -> {
                binding.sectionUpperBody.visibility = show
                binding.sectionLowerBody.visibility = show
                binding.sectionBlouse.visibility = show
                binding.sectionSkirt.visibility = show
                binding.sectionKids.visibility = hide
            }
            R.id.rbKids -> {
                binding.sectionUpperBody.visibility = hide
                binding.sectionLowerBody.visibility = hide
                binding.sectionBlouse.visibility = hide
                binding.sectionSkirt.visibility = hide
                binding.sectionKids.visibility = show
            }
        }
    }

    // ── Photo ──────────────────────────────────────────────────────────────

    private fun showPhotoSourceDialog() {
        AlertDialog.Builder(this)
            .setTitle("Customer Photo")
            .setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                if (which == 0) openCamera() else openGallery()
            }
            .show()
    }

    private fun openCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQ_CAMERA_PERMISSION)
            return
        }
        val photoFile = File(cacheDir, "photos/customer_${System.currentTimeMillis()}.jpg").also { it.parentFile?.mkdirs() }
        cameraPhotoUri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
        startActivityForResult(
            Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply { putExtra(MediaStore.EXTRA_OUTPUT, cameraPhotoUri) },
            REQ_CAMERA
        )
    }

    private fun openGallery() {
        startActivityForResult(
            Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
            REQ_GALLERY
        )
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CAMERA_PERMISSION && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        val uri = when (requestCode) {
            REQ_CAMERA  -> cameraPhotoUri
            REQ_GALLERY -> data?.data
            else        -> null
        } ?: return
        pendingPhotoUri = uri
        Glide.with(this).load(uri).circleCrop().into(binding.ivCustomerPhoto)
    }

    // ── Load ──────────────────────────────────────────────────────────────

    private fun loadCustomer() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val customer = FirestoreService.getCustomer(customerId)
                customer?.let { populate(it) }
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Failed to load customer", Snackbar.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun populate(c: Customer) {
        binding.etName.setText(c.name)
        binding.etPhone.setText(c.phone)
        binding.etEmail.setText(c.email)
        binding.etAddress.setText(c.address)
        binding.etNotes.setText(c.notes)

        // Gender
        savedPhotoUrl = c.photoUrl
        val genderId = when (c.gender) {
            "Female" -> R.id.rbFemale
            "Kids"   -> R.id.rbKids
            else     -> R.id.rbMale
        }
        binding.rgGender.check(genderId)

        // Photo
        if (c.photoUrl.isNotEmpty()) {
            Glide.with(this).load(c.photoUrl).circleCrop()
                .placeholder(android.R.drawable.ic_menu_camera)
                .into(binding.ivCustomerPhoto)
        }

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
        // Skirt
        binding.etLehngaWaist.setText(c.lehngaWaist)
        binding.etLehngaHips.setText(c.lehngaHips)
        binding.etLehngaLength.setText(c.lehngaLength)
        // Kids
        binding.etKidsAge.setText(c.kidsAge)
        binding.etKidsChest.setText(c.kidsChest)
        binding.etKidsWaist.setText(c.kidsWaist)
        binding.etKidsShirtLength.setText(c.kidsShirtLength)
        binding.etKidsTrouserLength.setText(c.kidsTrouserLength)
        binding.etKidsShoulder.setText(c.kidsShoulder)
    }

    // ── Save ──────────────────────────────────────────────────────────────

    private fun saveCustomer() {
        val name = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        if (name.isEmpty() || phone.isEmpty()) {
            Snackbar.make(binding.root, "Name and phone are required", Snackbar.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSaveCustomer.isEnabled = false

        lifecycleScope.launch {
            try {
                // Upload photo if a new one was selected
                val photoUrl = pendingPhotoUri?.let { uri ->
                    val id = customerId.ifEmpty { name.replace(" ", "_") + "_" + System.currentTimeMillis() }
                    StorageService.uploadCustomerPhoto(id, uri)
                } ?: savedPhotoUrl

                val gender = when (binding.rgGender.checkedRadioButtonId) {
                    R.id.rbFemale -> "Female"
                    R.id.rbKids   -> "Kids"
                    else          -> "Male"
                }

                val customer = Customer(
                    id = customerId,
                    name = name,
                    phone = phone,
                    email = binding.etEmail.text.toString().trim(),
                    address = binding.etAddress.text.toString().trim(),
                    gender = gender,
                    photoUrl = photoUrl,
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
                    // Skirt
                    lehngaWaist = binding.etLehngaWaist.text.toString().trim(),
                    lehngaHips = binding.etLehngaHips.text.toString().trim(),
                    lehngaLength = binding.etLehngaLength.text.toString().trim(),
                    // Kids
                    kidsAge = binding.etKidsAge.text.toString().trim(),
                    kidsChest = binding.etKidsChest.text.toString().trim(),
                    kidsWaist = binding.etKidsWaist.text.toString().trim(),
                    kidsShirtLength = binding.etKidsShirtLength.text.toString().trim(),
                    kidsTrouserLength = binding.etKidsTrouserLength.text.toString().trim(),
                    kidsShoulder = binding.etKidsShoulder.text.toString().trim(),
                    notes = binding.etNotes.text.toString().trim()
                )
                FirestoreService.saveCustomer(customer)
                Snackbar.make(binding.root, "Customer saved!", Snackbar.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Failed to save: ${e.message}", Snackbar.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnSaveCustomer.isEnabled = true
            }
        }
    }

    // ── Delete ────────────────────────────────────────────────────────────

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Delete Customer")
            .setMessage("Delete ${binding.etName.text}? Their orders will remain.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        FirestoreService.deleteCustomer(customerId)
                        finish()
                    } catch (e: Exception) {
                        Snackbar.make(binding.root, "Failed to delete", Snackbar.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
