# Fix Firebase Authentication Error

## Problem
You're seeing: "Authentication Error: Your credentials are no longer valid. Please run firebase login --reauth"

## Solution

### Step 1: Re-authenticate with Firebase

Run this command in your terminal/command prompt:

```bash
firebase login --reauth
```

This will:
- Open a browser window
- Ask you to log in to your Firebase account
- Refresh your authentication token

### Step 2: Verify Authentication

After logging in, verify you're authenticated:

```bash
firebase projects:list
```

You should see your Firebase projects listed, including `rvconstructions-63ef4`.

### Step 3: Set the Correct Project (if needed)

Make sure you're using the correct project:

```bash
firebase use rvconstructions-63ef4
```

Or if you need to add it:

```bash
firebase use --add
```

Then select `rvconstructions-63ef4` from the list.

### Step 4: Retry Deployment

Now try deploying again:

```bash
firebase deploy --only functions:sendFCMNotification
```

## Quick Fix Commands

Run these commands in order:

```bash
# 1. Re-authenticate
firebase login --reauth

# 2. Set project (if needed)
firebase use rvconstructions-63ef4

# 3. Deploy
firebase deploy --only functions:sendFCMNotification
```

## Alternative: Use CI Token (for automated deployments)

If you need to deploy from CI/CD or want a more permanent token:

```bash
firebase login:ci
```

This will generate a token you can use for automated deployments.

## Still Having Issues?

1. **Clear Firebase cache:**
   ```bash
   firebase logout
   firebase login --reauth
   ```

2. **Check your Firebase account:**
   - Make sure you have access to the `rvconstructions-63ef4` project
   - Verify you're logged into the correct Google account

3. **Verify project exists:**
   ```bash
   firebase projects:list
   ```

