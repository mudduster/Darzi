package com.darzi.app.firebase

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

object StorageService {

    private val storage = FirebaseStorage.getInstance()

    suspend fun uploadCustomerPhoto(customerId: String, uri: Uri): String {
        val ref = storage.reference.child("customers/$customerId/photo.jpg")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }

    suspend fun uploadClothPhoto(orderId: String, uri: Uri): String {
        val ref = storage.reference.child("orders/$orderId/cloth.jpg")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }
}
