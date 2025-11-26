# FCM Push Notification Implementation Summary

## Overview

This implementation adds FCM (Firebase Cloud Messaging) push notifications to the Android app. Previously, notifications were only stored in Firestore and the counter was incremented, but actual push notifications were not being sent to devices. Now, every notification also triggers a push notification using FCM tokens.

## Implementation Details

### 1. **FCMPushNotificationService** (`app/src/main/java/com/deeksha/avr/service/FCMPushNotificationService.kt`)

A new service that handles:
- **Retrieving FCM tokens for users**: Gets tokens from `users/{userId}/fcmToken` or `users/{userId}/deviceInfo/fcmToken`
- **Retrieving FCM tokens for admins**: Gets tokens from `customers/{customerId}/FCMlist` array
- **Sending push notifications**: Uses Firebase Cloud Functions to send notifications securely

**Key Methods:**
- `getUserFCMToken(userId: String)`: Gets FCM token for a regular user
- `getUserFCMTokenByPhone(phoneNumber: String)`: Gets FCM token by phone number (since notifications use phone as recipientId)
- `getAdminFCMTokens(customerId: String)`: Gets FCM tokens array for admin/customer
- `sendPushNotificationFromModel(notification: Notification)`: Sends push notification based on Notification model

### 2. **Integration with NotificationRepository**

Updated `NotificationRepository.createNotification()` to automatically send push notifications when creating in-app notifications:

```kotlin
// After saving notification to Firestore
kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
    fcmPushNotificationService.sendPushNotificationFromModel(notificationWithId)
}
```

**Important**: Push notifications are sent asynchronously and won't block the notification creation flow. If push notification fails, the in-app notification will still be created.

### 3. **FCM Token Storage**

**For Regular Users:**
- Tokens are stored in `users/{userId}/fcmToken` (top-level field)
- Also stored in `users/{userId}/deviceInfo/fcmToken` (nested field for backward compatibility)

**For Admins:**
- Tokens are stored as an array in `customers/{customerId}/FCMlist`

### 4. **Token Retrieval Strategy**

The service uses multiple strategies to find FCM tokens:

1. **For ADMIN role**: 
   - Finds customer ID from project
   - Retrieves FCMlist array from customer document
   - Falls back to using recipientId as customer ID

2. **For regular users**:
   - First tries to get token by phone number (most common, since notifications use phone as recipientId)
   - Falls back to getting token by UID

3. **Backward compatibility**:
   - Checks both `fcmToken` (top-level) and `deviceInfo.fcmToken` (nested)

### 5. **Dependency Injection**

Updated `AppModule.kt` to provide:
- `FirebaseMessaging` instance
- `FirebaseFunctions` instance
- `FCMPushNotificationService` instance

### 6. **FCMTokenManager Update**

Updated `FCMTokenManager.saveFCMTokenToUser()` to save tokens in both locations:
- `deviceInfo.fcmToken` (nested)
- `fcmToken` (top-level, for backward compatibility)

## Cloud Function Setup

**IMPORTANT**: You need to deploy a Firebase Cloud Function to actually send the push notifications. The Android app calls this function, but the actual sending must be done server-side for security.

See `CLOUD_FUNCTION_SETUP.md` for detailed instructions on setting up the Cloud Function.

The Cloud Function name should be: `sendFCMNotification`

## How It Works

1. **Notification Creation Flow**:
   ```
   User Action → NotificationService/NotificationRepository
   → Creates notification in Firestore
   → Triggers FCMPushNotificationService
   → Retrieves FCM token(s) from Firestore
   → Calls Cloud Function to send push notification
   → Device receives push notification
   ```

2. **Token Retrieval**:
   - For users: Queries `users` collection by phone number or UID
   - For admins: Queries `customers` collection for FCMlist array
   - Handles both top-level and nested token storage

3. **Error Handling**:
   - If FCM token is not found, logs warning but doesn't fail notification creation
   - If Cloud Function is not deployed, logs warning but doesn't fail notification creation
   - In-app notifications always work, push notifications are a bonus

## Firestore Structure

### Users Collection
```json
{
  "users/{userId}": {
    "phoneNumber": "9876543210",
    "fcmToken": "FCM_TOKEN_HERE",  // Top-level (for backward compatibility)
    "deviceInfo": {
      "fcmToken": "FCM_TOKEN_HERE",  // Nested (preferred)
      "isOnline": true,
      "lastLoginAt": 1234567890
    }
  }
}
```

### Customers Collection (for Admins)
```json
{
  "customers/{customerId}": {
    "businessName": "Company Name",
    "email": "admin@company.com",
    "FCMlist": [
      "FCM_TOKEN_1",
      "FCM_TOKEN_2",
      "FCM_TOKEN_3"
    ]
  }
}
```

## Testing

1. **Verify FCM tokens are stored**:
   - Check Firestore that user documents have `fcmToken` or `deviceInfo.fcmToken`
   - Check that customer documents have `FCMlist` array (for admins)

2. **Test notification creation**:
   - Create a notification (e.g., submit an expense)
   - Check logs for: "📤 Sending push notification from model"
   - Verify push notification appears on device

3. **Test without Cloud Function**:
   - App should still work and create in-app notifications
   - Logs will show warning about Cloud Function not found

## Notes

- **Backward Compatibility**: The implementation supports both old (top-level `fcmToken`) and new (nested `deviceInfo.fcmToken`) token storage formats
- **Non-blocking**: Push notification sending is asynchronous and won't block the main notification creation flow
- **Graceful Degradation**: If push notifications fail, in-app notifications still work
- **Security**: Push notifications are sent via Cloud Functions (server-side) for security, not directly from the Android app

## Files Modified

1. `app/src/main/java/com/deeksha/avr/service/FCMPushNotificationService.kt` (NEW)
2. `app/src/main/java/com/deeksha/avr/repository/NotificationRepository.kt` (UPDATED)
3. `app/src/main/java/com/deeksha/avr/di/AppModule.kt` (UPDATED)
4. `app/src/main/java/com/deeksha/avr/service/FCMTokenManager.kt` (UPDATED)
5. `app/build.gradle.kts` (UPDATED - added firebase-functions-ktx)

## Files Created

1. `CLOUD_FUNCTION_SETUP.md` - Instructions for setting up Cloud Function
2. `FCM_PUSH_NOTIFICATION_IMPLEMENTATION.md` - This file

## Next Steps

1. **Deploy Cloud Function**: Follow instructions in `CLOUD_FUNCTION_SETUP.md`
2. **Test**: Create notifications and verify push notifications appear on devices
3. **Monitor**: Check Firebase Console > Functions > Logs for any errors
4. **Verify Token Storage**: Ensure FCM tokens are being saved correctly for both users and admins

