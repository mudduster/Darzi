package com.darzi.app.firebase

import com.darzi.app.models.Customer
import com.darzi.app.models.Order
import com.darzi.app.models.StatusUpdate
import com.darzi.app.models.User
import com.darzi.app.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

object FirestoreService {

    private val db = FirebaseFirestore.getInstance()

    // ── Users ──────────────────────────────────────────────

    suspend fun saveUser(user: User) {
        db.collection(Constants.COLLECTION_USERS)
            .document(user.uid)
            .set(user)
            .await()
    }

    suspend fun getUser(uid: String): User? {
        return db.collection(Constants.COLLECTION_USERS)
            .document(uid)
            .get()
            .await()
            .toObject(User::class.java)
    }

    suspend fun setUserRole(uid: String, role: String) {
        db.collection(Constants.COLLECTION_USERS)
            .document(uid)
            .set(mapOf("role" to role), SetOptions.merge())
            .await()
    }

    suspend fun updateFcmToken(uid: String, token: String) {
        db.collection(Constants.COLLECTION_USERS)
            .document(uid)
            .set(mapOf("fcmToken" to token), SetOptions.merge())
            .await()
    }

    // ── Customers ──────────────────────────────────────────

    suspend fun saveCustomer(customer: Customer): String {
        val ref = if (customer.id.isEmpty())
            db.collection(Constants.COLLECTION_CUSTOMERS).document()
        else
            db.collection(Constants.COLLECTION_CUSTOMERS).document(customer.id)

        val withId = customer.copy(id = ref.id)
        ref.set(withId).await()
        return ref.id
    }

    suspend fun getCustomer(customerId: String): Customer? {
        return db.collection(Constants.COLLECTION_CUSTOMERS)
            .document(customerId)
            .get()
            .await()
            .toObject(Customer::class.java)
    }

    suspend fun getAllCustomers(): List<Customer> {
        return db.collection(Constants.COLLECTION_CUSTOMERS)
            .orderBy("name")
            .get()
            .await()
            .toObjects(Customer::class.java)
    }

    suspend fun deleteCustomer(customerId: String) {
        db.collection(Constants.COLLECTION_CUSTOMERS)
            .document(customerId)
            .delete()
            .await()
    }

    // ── Orders ─────────────────────────────────────────────

    suspend fun saveOrder(order: Order): String {
        val ref = if (order.id.isEmpty())
            db.collection(Constants.COLLECTION_ORDERS).document()
        else
            db.collection(Constants.COLLECTION_ORDERS).document(order.id)

        val orderNumber = if (order.orderNumber.isEmpty())
            "ORD-${System.currentTimeMillis().toString().takeLast(6)}"
        else order.orderNumber

        val initialHistory = if (order.statusHistory.isEmpty())
            listOf(StatusUpdate(status = order.status, note = "Order placed"))
        else order.statusHistory

        val withId = order.copy(
            id = ref.id,
            orderNumber = orderNumber,
            statusHistory = initialHistory
        )
        ref.set(withId).await()
        return ref.id
    }

    suspend fun getOrder(orderId: String): Order? {
        return db.collection(Constants.COLLECTION_ORDERS)
            .document(orderId)
            .get()
            .await()
            .toObject(Order::class.java)
    }

    suspend fun getAllOrders(): List<Order> {
        return db.collection(Constants.COLLECTION_ORDERS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(Order::class.java)
    }

    suspend fun getOrdersByCustomer(customerId: String): List<Order> {
        return db.collection(Constants.COLLECTION_ORDERS)
            .whereEqualTo("customerId", customerId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(Order::class.java)
    }

    suspend fun getOrdersByCustomerPhone(phone: String): List<Order> {
        return db.collection(Constants.COLLECTION_ORDERS)
            .whereEqualTo("customerPhone", phone)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(Order::class.java)
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String, note: String, customerFcmToken: String = "") {
        val order = getOrder(orderId) ?: return
        val updatedHistory = order.statusHistory + StatusUpdate(status = newStatus, note = note)
        db.collection(Constants.COLLECTION_ORDERS)
            .document(orderId)
            .update(
                mapOf(
                    "status" to newStatus,
                    "statusHistory" to updatedHistory,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
    }

    suspend fun deleteOrder(orderId: String) {
        db.collection(Constants.COLLECTION_ORDERS)
            .document(orderId)
            .delete()
            .await()
    }
}
