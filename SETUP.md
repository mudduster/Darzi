# Darzi App — Setup Guide

## 1. Create Firebase Project

1. Go to https://console.firebase.google.com
2. Click **Add Project** → name it "DarziApp"
3. Enable **Google Analytics** (optional)

## 2. Enable Firebase Services

### Authentication
- Firebase Console → Authentication → Get Started
- Enable **Email/Password** provider

### Firestore Database
- Firebase Console → Firestore Database → Create Database
- Start in **Production Mode**
- Choose your region (closest to Pakistan: `asia-south1`)
- After creation, go to **Rules** tab and paste contents of `firestore.rules`

### Cloud Messaging (FCM)
- Already enabled by default — no extra setup needed

## 3. Add Android App to Firebase

1. Firebase Console → Project Settings → Add App → Android
2. **Package name:** `com.darzi.app`
3. Download `google-services.json`
4. Place it in: `DarziApp/app/google-services.json`

## 4. Create Admin Account

After setup, create the admin user manually:

### Option A — Firebase Console
1. Firebase Console → Authentication → Add User
2. Email: `admin@darzi.com`, Password: (your choice)
3. Copy the **UID** from the users table
4. Go to Firestore → `users` collection → Add Document
5. Document ID = the UID you copied
6. Fields:
   ```
   uid: "paste-uid-here"
   name: "Admin"
   email: "admin@darzi.com"
   phone: "03001234567"
   role: "admin"
   fcmToken: ""
   createdAt: (current timestamp in ms)
   ```

### Option B — Use the app
Register via the app, then manually change `role` to `"admin"` in Firestore Console.

## 5. Build & Run

### Prerequisites
- Android Studio Hedgehog or later
- JDK 17
- Android SDK 34

### Steps
1. Open `DarziApp/` folder in Android Studio
2. Wait for Gradle sync
3. Connect Android device or start emulator (API 24+)
4. Click **Run**

## 6. Deploy APK for Distribution

### Debug APK (for testing)
```
Build → Build Bundle(s)/APK(s) → Build APK(s)
```
APK location: `app/build/outputs/apk/debug/app-debug.apk`

### Release APK (for production)
```
Build → Generate Signed Bundle/APK → APK
```
Create a keystore if you don't have one, then share the signed APK.

### Distribute via Firebase App Distribution (recommended)
1. Firebase Console → App Distribution → Get Started
2. Upload your APK
3. Add tester emails
4. Testers get a download link via email

## 7. Push Notifications (FCM Setup)

To send notifications when order status changes, use Firebase Cloud Functions:

```javascript
// functions/index.js
const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();

exports.onOrderStatusUpdate = functions.firestore
  .document('orders/{orderId}')
  .onUpdate(async (change, context) => {
    const newData = change.after.data();
    const oldData = change.before.data();

    if (newData.status !== oldData.status) {
      const customerSnap = await admin.firestore()
        .collection('users')
        .where('phone', '==', newData.customerPhone)
        .get();

      if (!customerSnap.empty) {
        const token = customerSnap.docs[0].data().fcmToken;
        if (token) {
          await admin.messaging().send({
            token,
            notification: {
              title: 'Order Update',
              body: `Your order ${newData.orderNumber} is now: ${newData.status}`
            }
          });
        }
      }
    }
  });
```

Deploy with: `firebase deploy --only functions`

## App Structure Summary

| Role | Screens |
|------|---------|
| **Admin** | Dashboard (orders list + stats) → Order Details → Update Status |
| **Admin** | Customer List → Customer Profile (add/edit measurements) |
| **Admin** | Create New Order |
| **Customer** | Login / Register |
| **Customer** | Dashboard (my orders + stats) → Order Details (status timeline) |

## Order Status Flow

```
Received → Cutting → Stitching → Quality Check → Ready for Pickup → Delivered
```
