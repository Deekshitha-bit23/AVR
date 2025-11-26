package com.deeksha.avr

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.deeksha.avr.navigation.AppNavHost
import com.deeksha.avr.service.AVRFirebaseMessagingService
import com.deeksha.avr.ui.theme.AvrTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize all notification channels
        AVRFirebaseMessagingService.createAllNotificationChannels(this)
        
        // Request notification permission for Android 13+
        requestNotificationPermission()
        
        // Handle notification navigation
        handleNotificationNavigation()
        
        enableEdgeToEdge()
        setContent {
            AvrTheme {
                val navController = rememberNavController()
                AppNavHost(navController = navController)
            }
        }
    }
    
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != 
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }
    
    private fun handleNotificationNavigation() {
        // Handle navigation from notification tap
        intent?.let { intent ->
            val projectId = intent.getStringExtra("projectId")
            val expenseId = intent.getStringExtra("expenseId")
            val notificationType = intent.getStringExtra("notificationType")
            
            if (projectId != null) {
                // Navigation is handled by the navigation system
                android.util.Log.d("MainActivity", "📱 Notification navigation: projectId=$projectId, expenseId=$expenseId, type=$notificationType")
            }
        }
    }
}