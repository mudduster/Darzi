package com.darzi.app.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darzi.app.admin.AdminDashboardActivity
import com.darzi.app.customer.CustomerDashboardActivity
import com.darzi.app.databinding.ActivityLoginBinding
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.utils.Constants
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { doLogin() }
        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun doLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            showError("Please fill in all fields")
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                val uid = auth.currentUser?.uid ?: throw Exception("Login failed")

                // Update FCM token (non-critical — ignore failures)
                try {
                    val token = FirebaseMessaging.getInstance().token.await()
                    FirestoreService.updateFcmToken(uid, token)
                } catch (_: Exception) {}

                val user = try {
                    FirestoreService.getUser(uid)
                } catch (_: Exception) {
                    null
                }
                val destination = if (user?.role == Constants.ROLE_ADMIN)
                    AdminDashboardActivity::class.java
                else
                    CustomerDashboardActivity::class.java

                startActivity(Intent(this@LoginActivity, destination).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            } catch (e: Exception) {
                setLoading(false)
                showError(e.message ?: "Login failed")
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !loading
    }

    private fun showError(msg: String) {
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
    }
}
