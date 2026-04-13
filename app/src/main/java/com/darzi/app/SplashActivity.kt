package com.darzi.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darzi.app.admin.AdminDashboardActivity
import com.darzi.app.auth.LoginActivity
import com.darzi.app.customer.CustomerDashboardActivity
import com.darzi.app.firebase.FirestoreService
import com.darzi.app.utils.Constants
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            delay(1500)
            val user = FirebaseAuth.getInstance().currentUser
            if (user == null) {
                startActivity(Intent(this@SplashActivity, LoginActivity::class.java))
            } else {
                try {
                    val userProfile = FirestoreService.getUser(user.uid)
                    if (userProfile?.role == Constants.ROLE_ADMIN) {
                        startActivity(Intent(this@SplashActivity, AdminDashboardActivity::class.java))
                    } else {
                        startActivity(Intent(this@SplashActivity, CustomerDashboardActivity::class.java))
                    }
                } catch (e: Exception) {
                    startActivity(Intent(this@SplashActivity, LoginActivity::class.java))
                }
            }
            finish()
        }
    }
}
