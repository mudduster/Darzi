package com.darzi.app.models

data class Order(
    val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val garmentType: String = "",
    val clothPhotoUrl: String = "",
    val fabric: String = "",
    val fabricColor: String = "",
    val style: String = "",
    val specialInstructions: String = "",
    // Upper body measurements snapshot (inches)
    val collar: String = "",
    val chest: String = "",
    val waist: String = "",
    val shoulder: String = "",
    val sleeveLength: String = "",
    val shirtLength: String = "",       // shirt / kurta / jacket length
    // Lower body measurements snapshot (inches)
    val hips: String = "",              // seat / hips
    val thigh: String = "",
    val knee: String = "",
    val trouserWaist: String = "",
    val trouserLength: String = "",
    val inseam: String = "",
    val bottom: String = "",            // trouser cuff/bottom width
    // Blouse measurements — Lehnga (inches)
    val blouseChest: String = "",
    val blouseShoulder: String = "",
    val blouseSleeveLength: String = "",
    val blouseBack: String = "",
    // Skirt / Lehnga measurements (inches)
    val lehngaWaist: String = "",
    val lehngaHips: String = "",
    val lehngaLength: String = "",
    // Order details
    val price: Double = 0.0,
    val advancePaid: Double = 0.0,
    val status: String = "Received",
    val statusHistory: List<StatusUpdate> = emptyList(),
    val estimatedDelivery: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class StatusUpdate(
    val status: String = "",
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
