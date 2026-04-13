package com.darzi.app.models

data class Customer(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val gender: String = "Male",     // Male | Female | Kids
    val photoUrl: String = "",
    // Upper body measurements (inches)
    val collar: String = "",
    val chest: String = "",
    val waist: String = "",
    val shoulder: String = "",
    val sleeveLength: String = "",
    val shirtLength: String = "",       // shirt / kurta / jacket length
    // Lower body measurements (inches)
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
    // Kids measurements
    val kidsAge: String = "",
    val kidsChest: String = "",
    val kidsWaist: String = "",
    val kidsShirtLength: String = "",
    val kidsTrouserLength: String = "",
    val kidsShoulder: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
