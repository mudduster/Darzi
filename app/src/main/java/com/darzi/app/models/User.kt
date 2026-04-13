package com.darzi.app.models

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "customer",  // "admin" or "customer"
    val fcmToken: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
