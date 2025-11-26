const functions = require('firebase-functions');
const admin = require('firebase-admin');

admin.initializeApp();

/**
 * Cloud Function to send FCM push notifications
 * Called from Android app when notifications are created
 */
exports.sendFCMNotification = functions.https.onCall(async (data, context) => {
  try {
    const { token, title, body, data: notificationData } = data;

    // Validate required fields
    if (!token || !title || !body) {
      throw new functions.https.HttpsError(
        'invalid-argument',
        'Missing required fields: token, title, body'
      );
    }

    // Log the notification being sent
    console.log('Sending FCM notification:', {
      token: token.substring(0, 20) + '...',
      title: title,
      body: body.substring(0, 50) + '...',
      dataKeys: Object.keys(notificationData || {})
    });

    // Create FCM message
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

    // Send the notification
    const response = await admin.messaging().send(message);
    console.log('Successfully sent FCM notification:', response);
    
    return { 
      success: true, 
      messageId: response 
    };
  } catch (error) {
    console.error('Error sending FCM notification:', error);
    
    // Handle specific FCM errors
    if (error.code === 'messaging/invalid-registration-token' || 
        error.code === 'messaging/registration-token-not-registered') {
      console.warn('Invalid or unregistered FCM token:', error.message);
      // Return success but log the issue (token will be cleaned up on next app launch)
      return { 
        success: false, 
        error: 'Invalid token',
        message: 'FCM token is invalid or unregistered'
      };
    }
    
    throw new functions.https.HttpsError(
      'internal',
      'Failed to send notification',
      error.message
    );
  }
});

