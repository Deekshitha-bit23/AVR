# Cloud Function Setup for FCM Push Notifications

## Overview

To enable push notifications, you need to deploy a Firebase Cloud Function that sends FCM notifications. The Android app calls this function when creating notifications.

## Cloud Function Code

Create a file `functions/index.js` (or `functions/index.ts` for TypeScript) in your Firebase project:

### JavaScript Version

```javascript
const functions = require('firebase-functions');
const admin = require('firebase-admin');

admin.initializeApp();

exports.sendFCMNotification = functions.https.onCall(async (data, context) => {
  try {
    const { token, title, body, data: notificationData } = data;

    if (!token || !title || !body) {
      throw new functions.https.HttpsError(
        'invalid-argument',
        'Missing required fields: token, title, body'
      );
    }

    const message = {
      token: token,
      notification: {
        title: title,
        body: body,
      },
      data: notificationData || {},
      android: {
        priority: 'high',
      },
      apns: {
        headers: {
          'apns-priority': '10',
        },
      },
    };

    const response = await admin.messaging().send(message);
    console.log('Successfully sent message:', response);
    
    return { success: true, messageId: response };
  } catch (error) {
    console.error('Error sending message:', error);
    throw new functions.https.HttpsError(
      'internal',
      'Failed to send notification',
      error
    );
  }
});
```

### TypeScript Version

```typescript
import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

admin.initializeApp();

interface NotificationData {
  token: string;
  title: string;
  body: string;
  data?: { [key: string]: string };
}

export const sendFCMNotification = functions.https.onCall(
  async (data: NotificationData, context) => {
    try {
      const { token, title, body, data: notificationData } = data;

      if (!token || !title || !body) {
        throw new functions.https.HttpsError(
          'invalid-argument',
          'Missing required fields: token, title, body'
        );
      }

      const message: admin.messaging.Message = {
        token: token,
        notification: {
          title: title,
          body: body,
        },
        data: notificationData || {},
        android: {
          priority: 'high',
        },
        apns: {
          headers: {
            'apns-priority': '10',
          },
        },
      };

      const response = await admin.messaging().send(message);
      console.log('Successfully sent message:', response);

      return { success: true, messageId: response };
    } catch (error) {
      console.error('Error sending message:', error);
      throw new functions.https.HttpsError(
        'internal',
        'Failed to send notification',
        error
      );
    }
  }
);
```

## Setup Instructions

1. **Install Firebase CLI** (if not already installed):
   ```bash
   npm install -g firebase-tools
   ```

2. **Initialize Firebase Functions** in your project:
   ```bash
   firebase init functions
   ```
   - Select JavaScript or TypeScript
   - Install dependencies when prompted

3. **Install required dependencies**:
   ```bash
   cd functions
   npm install firebase-admin firebase-functions
   ```

4. **Deploy the function**:
   ```bash
   firebase deploy --only functions:sendFCMNotification
   ```

5. **Verify the function**:
   - Go to Firebase Console > Functions
   - You should see `sendFCMNotification` function listed

## Testing

After deployment, the Android app will automatically call this function when notifications are created. You can verify it's working by:

1. Creating a notification in the app
2. Checking the Firebase Console > Functions > Logs for execution logs
3. Verifying that push notifications appear on devices

## Notes

- The function uses Firebase Admin SDK which has the necessary permissions to send FCM messages
- The function is callable from the Android app using Firebase Functions SDK
- If the function is not deployed, the app will still work but push notifications won't be sent (in-app notifications will still work)

