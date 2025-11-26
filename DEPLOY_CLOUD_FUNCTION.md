# Step-by-Step Guide: Deploy Cloud Function for FCM Push Notifications

## Prerequisites

1. **Node.js installed** (version 18 or higher)
   - Download from: https://nodejs.org/
   - Verify installation: Open terminal/command prompt and run:
     ```bash
     node --version
     npm --version
     ```

2. **Firebase CLI installed**
   - Install globally:
     ```bash
     npm install -g firebase-tools
     ```
   - Verify installation:
     ```bash
     firebase --version
     ```

3. **Firebase project access**
   - You need to be logged into the Firebase account that owns your Android app project

## Step-by-Step Deployment Instructions

### Step 1: Login to Firebase

Open terminal/command prompt in your project root directory (`avr2`) and run:

```bash
firebase login
```

This will open a browser window. Log in with your Firebase account credentials.

### Step 2: Initialize Firebase Functions (if not already done)

If you haven't initialized Firebase Functions yet, run:

```bash
firebase init functions
```

**When prompted, select:**
- ✅ **Functions: Configure and deploy Cloud Functions**
- **Language**: Choose **JavaScript** (recommended) or TypeScript
- **ESLint**: Choose **Yes** (recommended) or No
- **Install dependencies**: Choose **Yes**

**Note**: If you see a message about existing files, choose **No** to keep the existing `functions/index.js` file we created.

### Step 3: Install Dependencies

Navigate to the functions directory and install required packages:

```bash
cd functions
npm install
```

This will install:
- `firebase-admin` - For sending FCM messages
- `firebase-functions` - For creating Cloud Functions

**Expected output**: You should see packages being installed. Wait for it to complete.

### Step 4: Verify Firebase Project

Make sure you're using the correct Firebase project. Check your current project:

```bash
firebase projects:list
```

If you need to set the project:

```bash
firebase use --add
```

Select your Firebase project from the list.

### Step 5: Deploy the Function

Deploy the Cloud Function to Firebase:

```bash
firebase deploy --only functions:sendFCMNotification
```

**Expected output**:
```
✔  functions[sendFCMNotification(us-central1)] Successful create operation.
✔  Deploy complete!
```

**Note**: First deployment may take 2-5 minutes. Subsequent deployments are faster.

### Step 6: Verify Deployment

1. **Check Firebase Console**:
   - Go to: https://console.firebase.google.com/
   - Select your project
   - Navigate to: **Functions** (left sidebar)
   - You should see `sendFCMNotification` function listed

2. **Check Function Status**:
   - The function should show status: **Active**
   - Click on the function to see details

### Step 7: Test the Function

1. **From Android App**:
   - Create a notification (e.g., submit an expense)
   - Check device for push notification

2. **Check Logs**:
   - In Firebase Console > Functions > Logs
   - You should see execution logs when notifications are sent

## Troubleshooting

### Issue: "firebase: command not found"

**Solution**: 
- Make sure Firebase CLI is installed: `npm install -g firebase-tools`
- If still not found, restart your terminal/command prompt

### Issue: "Error: Failed to get Firebase project"

**Solution**:
- Run `firebase login` again
- Run `firebase use --add` to select your project

### Issue: "Error: Functions did not deploy"

**Solution**:
- Check that you're in the project root directory
- Make sure `functions/index.js` exists
- Run `cd functions && npm install` again
- Check Firebase Console for billing/quota issues

### Issue: "Error: Billing account required"

**Solution**:
- Cloud Functions require a Blaze (pay-as-you-go) plan
- Go to Firebase Console > Project Settings > Usage and billing
- Upgrade to Blaze plan (you get free tier: 2 million invocations/month)

### Issue: Function deployed but notifications not working

**Solution**:
1. Check function logs in Firebase Console
2. Verify FCM tokens are stored in Firestore
3. Check Android app logs for errors
4. Verify the function name matches: `sendFCMNotification`

## Quick Deploy Commands (Reference)

```bash
# Login to Firebase
firebase login

# Navigate to project root
cd /path/to/avr2

# Install dependencies
cd functions
npm install

# Deploy function
cd ..
firebase deploy --only functions:sendFCMNotification

# View logs
firebase functions:log
```

## Updating the Function

If you need to update the function code:

1. Edit `functions/index.js`
2. Deploy again:
   ```bash
   firebase deploy --only functions:sendFCMNotification
   ```

## Monitoring

- **View Logs**: `firebase functions:log` or Firebase Console > Functions > Logs
- **View Metrics**: Firebase Console > Functions > Dashboard
- **View Errors**: Firebase Console > Functions > Logs (filter by "Error")

## Cost Information

- **Free Tier**: 2 million invocations/month
- **After Free Tier**: $0.40 per million invocations
- **Typical Usage**: Each notification = 1 invocation

## Next Steps

After successful deployment:

1. ✅ Test notifications from Android app
2. ✅ Monitor function logs for any errors
3. ✅ Verify push notifications appear on devices
4. ✅ Check Firebase Console for function metrics

---

**Need Help?** Check Firebase documentation: https://firebase.google.com/docs/functions

