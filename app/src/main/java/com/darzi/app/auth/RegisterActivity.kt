package com.darzi.app.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darzi.app.customer.CustomerDashboardActivity
import com.darzi.app.databinding.ActivityRegisterBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.models.User
import com.darzi.app.utils.Constants
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.apply {
            title = "Create Account"
            setDisplayHomeAsUpEnabled(true)
        }

        binding.btnRegister.setOnClickListener { doRegister() }
    }

    private fun doRegister() {
        val name = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        if (name.isEmpty() || phone.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showError("Please fill in all fields")
            return
        }
        if (password != confirmPassword) {
            showError("Passwords do not match")
            return
        }
        if (password.length < 6) {
            showError("Password must be at least 6 characters")
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                auth.createUserWithEmailAndPassword(email, password).await()
                val uid = auth.currentUser?.uid ?: throw Exception("Registration failed")

                val token = FirebaseMessaging.getInstance().token.await()
                val user = User(
                    uid = uid,
                    name = name,
                    email = email,
                    phone = phone,
                    role = Constants.ROLE_CUSTOMER,
                    fcmToken = token
                )
                FirestoreService.saveUser(user)

                startActivity(Intent(this@RegisterActivity, CustomerDashboardActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            } catch (e: Exception) {
                setLoading(false)
                showError(e.message ?: "Registration failed")
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !loading
    }

    private fun showError(msg: String) {
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
