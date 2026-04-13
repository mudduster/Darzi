package com.darzi.app.utils

object Constants {
    // Firestore Collections
    const val COLLECTION_USERS = "users"
    const val COLLECTION_ORDERS = "orders"
    const val COLLECTION_CUSTOMERS = "customers"

    // User Roles
    const val ROLE_ADMIN = "admin"
    const val ROLE_CUSTOMER = "customer"

    // Order Status
    const val STATUS_RECEIVED = "Received"
    const val STATUS_CUTTING = "Cutting"
    const val STATUS_STITCHING = "Stitching"
    const val STATUS_QUALITY_CHECK = "Quality Check"
    const val STATUS_READY = "Ready for Pickup"
    const val STATUS_DELIVERED = "Delivered"

    val ORDER_STATUSES = listOf(
        STATUS_RECEIVED,
        STATUS_CUTTING,
        STATUS_STITCHING,
        STATUS_QUALITY_CHECK,
        STATUS_READY,
        STATUS_DELIVERED
    )

    // Intent Keys
    const val KEY_ORDER_ID = "order_id"
    const val KEY_CUSTOMER_ID = "customer_id"

    // SharedPreferences
    const val PREF_NAME = "darzi_prefs"
    const val PREF_USER_ROLE = "user_role"
    const val PREF_FCM_TOKEN = "fcm_token"
}
