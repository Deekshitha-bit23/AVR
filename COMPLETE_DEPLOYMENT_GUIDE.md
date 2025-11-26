# Complete Cloud Function Deployment Guide - From Scratch

## Step 1: Check Current Firebase Project

### Open Command Prompt
1. Press `Windows Key + R`
2. Type `cmd` and press Enter
3. Navigate to your project folder:
   ```bash
   cd C:\Users\Administrator\avr2
   ```

### Check Current Project
Run this command to see which project you're currently using:

```bash
firebase projects:list
```

**Expected Output:**
```
✔ Preparing the list of your Firebase projects
┌─────────────────────────────────────┬──────────────────────┐
│ Project Display Name                │ Project ID            │
├─────────────────────────────────────┼──────────────────────┤
│ Your Project Name                   │ rvconstructions-63ef4 │
└─────────────────────────────────────┴──────────────────────┘
```

### Check Which Project is Currently Active
Run this command:

```bash
firebase use
```

**Expected Output:**
```
Using project 'rvconstructions-63ef4' (or 'default' if none set)
```

## Step 2: Login to Firebase (if needed)

### Check if you're logged in
```bash
firebase login:list
```

If you see authentication errors or no projects listed, you need to login:

### Login to Firebase
```bash
firebase login
```

**What happens:**
- A browser window will open
- You'll be asked to log in with your Google account
- Select the account that has access to your Firebase project
- Grant permissions when prompted
- Return to the command prompt - you should see "Success! Logged in as..."

## Step 3: Set the Correct Firebase Project

### Option A: If you see your project in the list
```bash
firebase use rvconstructions-63ef4
```

**Expected Output:**
```
Now using project rvconstructions-63ef4
```

### Option B: If you need to add/select a project
```bash
firebase use --add
```

**What happens:**
- You'll see a list of your Firebase projects
- Use arrow keys to select `rvconstructions-63ef4`
- Press Enter
- You'll be asked for an alias (just press Enter for default)

### Verify Project is Set
```bash
firebase use
```

**Expected Output:**
```
Using project 'rvconstructions-63ef4'
```

## Step 4: Navigate to Functions Directory

Make sure you're in the project root, then go to functions:

```bash
cd C:\Users\Administrator\avr2
cd functions
```

## Step 5: Install Dependencies

Install the required packages:

```bash
npm install
```

**Expected Output:**
```
npm WARN deprecated ...
added 50 packages in 30s
```

**Wait for it to complete** - this may take 1-2 minutes.

## Step 6: Go Back to Project Root

```bash
cd ..
```

You should now be in: `C:\Users\Administrator\avr2`

## Step 7: Deploy the Cloud Function

Now deploy the function:

```bash
firebase deploy --only functions:sendFCMNotification
```

**What to expect:**
- First time: Takes 2-5 minutes
- You'll see progress messages
- At the end: "✔ Deploy complete!"

**Expected Output:**
```
=== Deploying to 'rvconstructions-63ef4'...

i  deploying functions
i  functions: ensuring required API cloudfunctions.googleapis.com is enabled...
i  functions: ensuring required API cloudbuild.googleapis.com is enabled...
✔  functions: required API cloudfunctions.googleapis.com is enabled
✔  functions: required API cloudbuild.googleapis.com is enabled
i  functions: preparing functions directory for uploading...
i  functions: packaged functions (XX.XX KB) for uploading
✔  functions: functions folder uploaded successfully
i  functions: creating Node.js 18 function sendFCMNotification(us-central1)...
✔  functions[sendFCMNotification(us-central1)] Successful create operation.

✔  Deploy complete!
```

## Step 8: Verify Deployment

### Check in Firebase Console
1. Go to: https://console.firebase.google.com/
2. Select your project: `rvconstructions-63ef4`
3. Click **Functions** in the left sidebar
4. You should see `sendFCMNotification` function listed
5. Status should be: **Active**

### Check via Command Line
```bash
firebase functions:list
```

## Complete Command Sequence (Copy & Paste)

Here's the complete sequence of commands to run:

```bash
# 1. Navigate to project
cd C:\Users\Administrator\avr2

# 2. Check current project
firebase use

# 3. List all projects
firebase projects:list

# 4. Set correct project (if needed)
firebase use rvconstructions-63ef4

# 5. Login (if needed)
firebase login

# 6. Go to functions directory
cd functions

# 7. Install dependencies
npm install

# 8. Go back to project root
cd ..

# 9. Deploy function
firebase deploy --only functions:sendFCMNotification
```

## Troubleshooting

### Issue: "firebase: command not found"
**Solution:**
```bash
npm install -g firebase-tools
```

### Issue: "Authentication Error"
**Solution:**
```bash
firebase login --reauth
```

### Issue: "Project not found"
**Solution:**
1. Check you have access: https://console.firebase.google.com/
2. Verify project ID: `firebase projects:list`
3. Set project: `firebase use rvconstructions-63ef4`

### Issue: "Billing account required"
**Solution:**
1. Go to Firebase Console
2. Project Settings > Usage and billing
3. Upgrade to Blaze plan (free tier: 2M invocations/month)

### Issue: "npm: command not found"
**Solution:**
- Install Node.js from: https://nodejs.org/
- Restart command prompt after installation

## Verification Checklist

After deployment, verify:

- [ ] Function appears in Firebase Console > Functions
- [ ] Function status is "Active"
- [ ] No errors in deployment output
- [ ] Can see function logs in Firebase Console

## Next Steps

After successful deployment:

1. Test from Android app - create a notification
2. Check device for push notification
3. Monitor logs: `firebase functions:log`

---

**Need help?** Check the logs:
```bash
firebase functions:log
```

