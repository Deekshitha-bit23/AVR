package com.deeksha.avr.navigation

import androidx.lifecycle.viewmodel.compose.viewModel
import AddExpenseViewModel
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.NavType
import kotlinx.coroutines.tasks.await
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.repository.ExpenseRepository
import com.deeksha.avr.ui.view.admin.AdminDashboardScreen
import com.deeksha.avr.ui.view.admin.ManageProjectsScreen
import com.deeksha.avr.ui.view.admin.ManageUsersScreen
import com.deeksha.avr.ui.view.admin.ReportsScreen
import com.deeksha.avr.ui.view.approver.ApproverDashboardScreen
import com.deeksha.avr.ui.view.approver.ApproverProjectDashboardScreen
import com.deeksha.avr.ui.view.approver.ApproverProjectSelectionScreen
import com.deeksha.avr.ui.view.approver.ApproverProjectReviewScreen
import com.deeksha.avr.ui.view.approver.ApproverNotificationScreen
import com.deeksha.avr.ui.view.approver.CategoryDetailScreen
import com.deeksha.avr.ui.view.approver.ApprovedExpenseDetailScreen
import com.deeksha.avr.ui.view.approver.PendingApprovalsScreen
import com.deeksha.avr.ui.view.approver.ReviewExpenseScreen
import com.deeksha.avr.ui.view.approver.ApproverExpenseChatScreen
import com.deeksha.avr.ui.view.approver.ReportsScreen as ApproverReportsScreen
import com.deeksha.avr.ui.view.approver.AnalyticsScreen
import com.deeksha.avr.ui.view.approver.OverallReportsScreen
import com.deeksha.avr.ui.view.auth.LoginScreen
import com.deeksha.avr.ui.view.auth.AdminSignUpScreen
import com.deeksha.avr.ui.view.auth.OtpVerificationScreen
import com.deeksha.avr.ui.view.auth.AccessRestrictedScreen
import com.deeksha.avr.ui.view.common.ProjectSelectionScreen
import com.deeksha.avr.ui.view.common.NotificationListScreen
import com.deeksha.avr.ui.view.common.ProjectNotificationScreen
import com.deeksha.avr.ui.view.common.ProjectNotificationListScreen
import com.deeksha.avr.ui.view.common.ChatListScreen
import com.deeksha.avr.ui.view.common.ChatScreen
import com.deeksha.avr.ui.view.common.SplashScreen
import com.deeksha.avr.ui.view.user.AddExpenseScreen
import com.deeksha.avr.ui.view.user.ExpenseChatScreen
import com.deeksha.avr.ui.view.user.ExpenseListScreen
import com.deeksha.avr.ui.view.user.AllExpensesScreen
import com.deeksha.avr.ui.view.user.TrackSubmissionsScreen
import com.deeksha.avr.ui.view.user.UserDashboardScreen
import com.deeksha.avr.ui.view.user.UserExpenseChatScreen
import com.deeksha.avr.ui.view.productionhead.ProductionHeadProjectSelectionScreen
import com.deeksha.avr.ui.view.productionhead.CreateUserScreen
import com.deeksha.avr.ui.view.productionhead.NewProjectScreen
import com.deeksha.avr.ui.view.productionhead.ReviewProjectScreen
import com.deeksha.avr.ui.view.productionhead.DraftProjectsScreen
import com.deeksha.avr.ui.view.productionhead.EditProjectScreen
import com.deeksha.avr.ui.view.productionhead.ProductionHeadMainScreen
import com.deeksha.avr.ui.view.productionhead.ViewAllUsersScreen
import com.deeksha.avr.ui.view.productionhead.RoleManagementScreen
import com.deeksha.avr.ui.view.productionhead.ProductionHeadDashboard
import com.deeksha.avr.ui.view.productionhead.ProductionHeadPendingApprovals
import com.deeksha.avr.ui.view.productionhead.ProductionHeadProjectDashboard
import com.deeksha.avr.ui.view.productionhead.ProductionHeadReports
import com.deeksha.avr.ui.view.productionhead.ProductionHeadAnalytics
import com.deeksha.avr.ui.view.productionhead.ProductionHeadOverallReports
import com.deeksha.avr.ui.view.productionhead.ProductionHeadCategoryDetail
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import com.deeksha.avr.ui.view.productionhead.DelegationScreen
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.deeksha.avr.ui.view.approver.DepartmentDetailScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: String = Screen.Login.route
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsState()
    
    // Track if this is a cached session restoration (not a fresh login)
    var isCachedSessionRestoration by remember { mutableStateOf(true) }
    
    // Auto-navigate authenticated users (for both existing sessions and OTP-based authentication)
    LaunchedEffect(authState.isAuthenticated, authState.user) {
        val currentRoute = navController.currentDestination?.route
        
        // If user is not authenticated and we're not on login screen, navigate to login
        if (!authState.isAuthenticated && currentRoute != Screen.Login.route && currentRoute != null) {
            android.util.Log.d("AppNavHost", "🚪 User logged out - navigating to login")
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
            // Reset cached session restoration flag
            isCachedSessionRestoration = true
            return@LaunchedEffect
        }
        
        if (authState.isAuthenticated && authState.user != null) {
            val user = authState.user!!
            
            android.util.Log.d("AppNavHost", "🎯 Auth state changed - isAuthenticated: ${authState.isAuthenticated}, user: ${user.name} (${user.phone}), role: ${user.role}")
            android.util.Log.d("AppNavHost", "🎯 Current route: $currentRoute")
            android.util.Log.d("AppNavHost", "🔍 Is cached restoration: $isCachedSessionRestoration")
            
            // Check if this is from OTP verification (fresh login)
            val isFromOTP = currentRoute?.startsWith("otp_verification/") == true
            val isDevelopmentSkip = user.uid.startsWith("dev_test_user_")
            
            // If on login screen and this is initial cached session (not a new login), DON'T auto-navigate
            // This allows user to see the logout button
            if (currentRoute == Screen.Login.route && isCachedSessionRestoration && !isFromOTP && !isDevelopmentSkip) {
                android.util.Log.d("AppNavHost", "⚠️ Cached session on login screen - NOT auto-navigating to allow logout")
                return@LaunchedEffect
            }
            
            // Only navigate if we're on the login screen or OTP verification screen
            if (currentRoute == Screen.Login.route || isFromOTP) {
                android.util.Log.d("AppNavHost", "🎯 Authenticated user detected - User: ${user.name}, Phone: ${user.phone}, Role: ${user.role}")
                
                // Add a small delay to ensure authentication state is fully synchronized
                kotlinx.coroutines.delay(200)
                
                // Mark that we've handled the initial restoration
                isCachedSessionRestoration = false
                
                val role = user.role
                android.util.Log.d("AppNavHost", "🎯 Processing role navigation for role: $role")
                
                // Navigate directly by role (no Splash)
                when (role) {
                    UserRole.USER -> navController.navigate(Screen.ProjectSelection.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                        launchSingleTop = true
                        restoreState = true
                    }
                    UserRole.APPROVER -> navController.navigate(Screen.ApproverProjectSelection.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                        launchSingleTop = true
                        restoreState = true
                    }
                    UserRole.ADMIN -> navController.navigate(Screen.AdminDashboard.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                        launchSingleTop = true
                        restoreState = true
                    }
                    UserRole.PRODUCTION_HEAD -> navController.navigate(Screen.ProductionHeadDashboard.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    }
    
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Auth Flow
        composable(Screen.Login.route) {
            val isAccessRestricted by authViewModel.isAccessRestricted.collectAsState()
            val restrictedPhoneNumber by authViewModel.restrictedPhoneNumber.collectAsState()
            
            // Navigate to access restricted screen if access is denied
            LaunchedEffect(isAccessRestricted) {
                if (isAccessRestricted && restrictedPhoneNumber != null) {
                    android.util.Log.d("Navigation", "🚫 Access restricted, navigating to restriction screen")
                    navController.navigate("${Screen.AccessRestricted.route}/$restrictedPhoneNumber")
                }
            }
            
            // Navigation will be handled by the global LaunchedEffect above
            // No need for duplicate navigation logic here
            
            LoginScreen(
                onNavigateToOtp = { phoneNumber ->
                    navController.navigate("otp_verification/${phoneNumber}")
                },
                onSkipForDevelopment = {
                    // Development skip - navigation handled by direct callback
                    android.util.Log.d("Navigation", "🔍 Development skip navigation handled by direct callback")
                },
                onNavigateToSignUp = {
                    navController.navigate(Screen.AdminSignUp.route)
                },
                onNavigateToRole = { role ->
                    android.util.Log.d("Navigation", "🎯 Direct navigation callback received")
                    android.util.Log.d("Navigation", "🎯 Received role: $role")
                    android.util.Log.d("Navigation", "🎯 Role type: ${role.javaClass.simpleName}")
                    // Directly navigate to the appropriate destination (no Splash)
                    when (role) {
                        UserRole.USER -> navController.navigate(Screen.ProjectSelection.route) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = false }
                            launchSingleTop = true
                            restoreState = true
                        }
                        UserRole.APPROVER -> navController.navigate(Screen.ApproverProjectSelection.route) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = false }
                            launchSingleTop = true
                            restoreState = true
                        }
                        UserRole.ADMIN -> navController.navigate(Screen.AdminDashboard.route) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = false }
                            launchSingleTop = true
                            restoreState = true
                        }
                        UserRole.PRODUCTION_HEAD -> navController.navigate(Screen.ProductionHeadDashboard.route) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = false }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
        
        composable(Screen.AdminSignUp.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.authState.collectAsState()
            
            AdminSignUpScreen(
                onNavigateBack = {
                    // Navigate back to login screen after account creation
                    navController.popBackStack()
                },
                onSignUpSuccess = {
                    // This callback is no longer used as we navigate back directly
                    // User must login with their credentials to access the app
                }
            )
        }
        
        composable(
            route = "${Screen.AccessRestricted.route}/{phoneNumber}",
            arguments = listOf(navArgument("phoneNumber") { type = NavType.StringType })
        ) { backStackEntry ->
            val phoneNumber = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            val authViewModel: AuthViewModel = hiltViewModel()
            
            AccessRestrictedScreen(
                phoneNumber = phoneNumber,
                onNavigateBack = {
                    authViewModel.clearAccessRestriction()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Splash screen removed – direct navigation is handled above
        
        composable(
            route = "otp_verification/{phoneNumber}",
            arguments = listOf(navArgument("phoneNumber") { type = NavType.StringType })
        ) { backStackEntry ->
            val phoneNumber = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            val authViewModel: AuthViewModel = hiltViewModel(
                viewModelStoreOwner = remember(backStackEntry) { navController.getBackStackEntry(Screen.Login.route) }
            )
            val authState by authViewModel.authState.collectAsState()
            
            OtpVerificationScreen(
                phoneNumber = phoneNumber,
                authViewModel = authViewModel,
                onVerificationSuccess = {
                    // Enhanced navigation logic with proper user data loading
                    android.util.Log.d("Navigation", "🔍 OTP verified. Current user: ${authState.user?.name}, Role: ${authState.user?.role}")
                    
                    // Ensure we have valid user data before navigation
                    val currentUser = authState.user
                    if (currentUser != null && authState.isAuthenticated) {
                        android.util.Log.d("Navigation", "🎯 User data loaded. Routing to ${currentUser.role} flow")
                        // Navigate directly based on role (no Splash)
                        when (currentUser.role) {
                            UserRole.USER -> navController.navigate(Screen.ProjectSelection.route) {
                                popUpTo(navController.graph.startDestinationId) { inclusive = false }
                                launchSingleTop = true
                                restoreState = true
                            }
                            UserRole.APPROVER -> navController.navigate(Screen.ApproverProjectSelection.route) {
                                popUpTo(navController.graph.startDestinationId) { inclusive = false }
                                launchSingleTop = true
                                restoreState = true
                            }
                            UserRole.ADMIN -> navController.navigate(Screen.AdminDashboard.route) {
                                popUpTo(navController.graph.startDestinationId) { inclusive = false }
                                launchSingleTop = true
                                restoreState = true
                            }
                            UserRole.PRODUCTION_HEAD -> navController.navigate(Screen.ProductionHeadDashboard.route) {
                                popUpTo(navController.graph.startDestinationId) { inclusive = false }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    } else {
                        android.util.Log.w("Navigation", "⚠️ User data not loaded, navigation failed")
                        // Stay on OTP screen or return to login
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        // Project Selection
        composable(Screen.ProjectSelection.route) {
            // Check if user is a regular user, then show the new UI
            val authState = authViewModel.authState.collectAsState().value
            val isRegularUser = authState.user?.role == com.deeksha.avr.model.UserRole.USER
            
            if (isRegularUser) {
                // New UI for regular users
                com.deeksha.avr.ui.view.common.NewProjectSelectionScreen(
                    onProjectSelected = { projectId: String ->
                        navController.navigate(Screen.ExpenseList.createRoute(projectId))
                    },
                    onNotificationClick = { userId: String ->
                        navController.navigate(Screen.NotificationList.route)
                    },
                    onNavigateToChat = { projectId: String, projectName: String ->
                        navController.navigate(Screen.ChatList.createRoute(projectId, projectName))
                    },
                    onLogout = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    authViewModel = authViewModel
                )
            } else {
                // Original UI for other roles
                ProjectSelectionScreen(
                    onProjectSelected = { projectId ->
                        navController.navigate(Screen.ExpenseList.createRoute(projectId))
                    },
                    onNotificationClick = { userId ->
                        navController.navigate(Screen.NotificationList.route)
                    },
                    onNavigateToChat = { projectId, projectName ->
                        navController.navigate(Screen.ChatList.createRoute(projectId, projectName))
                    },
                    onLogout = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    authViewModel = authViewModel
                )
            }
        }
        
        // Notification Screen
        composable(Screen.NotificationList.route) {
            val authState = authViewModel.authState.collectAsState().value
            val currentUser = authState.user
            // Get role from enum name, with fallback check
            val userRole = currentUser?.role?.name ?: ""
            val currentUserId = currentUser?.phone ?: currentUser?.uid ?: ""
            
            // Check if user is Production Head - use both enum name and string comparison for robustness
            val isProductionHead = userRole == "PRODUCTION_HEAD" || 
                                  currentUser?.role == com.deeksha.avr.model.UserRole.PRODUCTION_HEAD
            
            // For Production Head, ALWAYS show ProjectNotificationListScreen with three sections
            if (isProductionHead) {
                ProjectNotificationListScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToProject = { projectId ->
                        navController.navigate(Screen.ProductionHeadProjectDashboard.createRoute(projectId))
                    },
                    onNavigateToPendingApprovals = { projectId ->
                        navController.navigate(Screen.ProductionHeadProjectPendingApprovals.createRoute(projectId))
                    },
                    onNavigateToNewProjectForResubmission = { projectId ->
                        navController.navigate(Screen.NewProjectWithId.createRoute(projectId))
                    },
                    onViewAllNotifications = {
                        // Not used - bottom sheet is shown instead
                    },
                    currentUserId = currentUserId,
                    userRole = userRole.ifEmpty { "PRODUCTION_HEAD" }, // Fallback to ensure role is set
                    authViewModel = authViewModel
                )
            } else {
                NotificationListScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToProject = { projectId ->
                        navController.navigate(Screen.ExpenseList.createRoute(projectId))
                    },
                    onNavigateToExpense = { projectId, expenseId ->
                        // Navigate to expense detail or list
                        navController.navigate(Screen.ExpenseList.createRoute(projectId))
                    },
                    onNavigateToPendingApprovals = { projectId ->
                        navController.navigate(Screen.ProjectPendingApprovals.createRoute(projectId))
                    },
                    onNavigateToChat = { projectId, chatId, otherUserName ->
                        navController.navigate(Screen.Chat.createRoute(projectId, chatId, otherUserName))
                    },
                    authViewModel = authViewModel
                )
            }
        }
        
        // Project-specific Notification Screen
        composable(
            route = Screen.ProjectNotifications.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val projectViewModel: ProjectViewModel = hiltViewModel()
            
            // Ensure projects are loaded
            LaunchedEffect(Unit) {
                projectViewModel.loadProjects()
            }
            
            // Get the project from the viewmodel
            val projects by projectViewModel.projects.collectAsState()
            val selectedProject = projects.find { it.id == projectId }
            
            when {
                selectedProject != null -> {
                    ProjectNotificationScreen(
                        projectId = projectId,
                        projectName = selectedProject.name,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToProject = { projectId ->
                            navController.navigate(Screen.ExpenseList.createRoute(projectId))
                        },
                        onNavigateToExpense = { projectId, expenseId ->
                            navController.navigate(Screen.ExpenseList.createRoute(projectId))
                        },
                        onNavigateToPendingApprovals = { projectId ->
                            navController.navigate(Screen.ProjectPendingApprovals.createRoute(projectId))
                        },
                        onNavigateToChat = { projectId, chatId, otherUserName ->
                            navController.navigate(Screen.Chat.createRoute(projectId, chatId, otherUserName))
                        },
                        authViewModel = authViewModel
                    )
                }
                else -> {
                    // Project not found - show error and back button
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "❌ Project Not Found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "The selected project could not be loaded.",
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text("Go Back")
                        }
                    }
                }
            }
        }
        
        // Expense Flow
        composable(
            route = Screen.ExpenseList.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val projectViewModel: ProjectViewModel = hiltViewModel()
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.authState.collectAsState()
            
            // Load the specific project directly by ID (faster than loading all projects)
            LaunchedEffect(projectId) {
                if (projectId.isNotEmpty()) {
                    projectViewModel.loadProjectById(projectId)
                }
            }
            
            // Get the project and loading state from the viewmodel
            val currentProject by projectViewModel.currentProject.collectAsState()
            val isLoading by projectViewModel.isLoading.collectAsState()
            val error by projectViewModel.error.collectAsState()
            
            when {
                isLoading -> {
                    // Show loading state instead of error
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF007AFF)
                        )
                    }
                }
                currentProject != null -> {
                    ExpenseListScreen(
                        project = currentProject!!,
                        onNavigateBack = { navController.popBackStack() },
                        onAddExpense = {
                            navController.navigate(Screen.AddExpense.createRoute(projectId))
                        },
                        onTrackSubmissions = {
                            navController.navigate(Screen.TrackSubmissions.createRoute(projectId))
                        },
                        onNavigateToNotifications = { projectId ->
                            navController.navigate(Screen.ProjectNotifications.createRoute(projectId))
                        },
                        onShowAllExpenses = {
                            navController.navigate(Screen.AllExpenses.createRoute(projectId))
                        },
                        navController = navController
                    )
                }
                else -> {
                    // Project not found - show error and back button (only after loading completes)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "❌ Project Not Found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = error ?: "The selected project could not be loaded.",
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text("Go Back")
                        }
                    }
                }
            }
        }
        
        composable(
            route = Screen.AddExpense.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            // Extract expenseId from savedStateHandle if present (set when navigating from edit)
            val expenseId = backStackEntry.savedStateHandle.get<String>("expenseId")
            
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.authState.collectAsState()
            
            // Load project directly using ProjectViewModel (consistent with other routes)
            val projectViewModel: ProjectViewModel = hiltViewModel()
            
            // Load the specific project directly by ID (faster than loading all projects)
            LaunchedEffect(projectId) {
                if (projectId.isNotEmpty()) {
                    projectViewModel.loadProjectById(projectId)
                }
            }
            
            // Get the project and loading state from the viewmodel
            val currentProject by projectViewModel.currentProject.collectAsState()
            val isLoading by projectViewModel.isLoading.collectAsState()
            val error by projectViewModel.error.collectAsState()
            
            when {
                isLoading -> {
                    // Show loading state instead of error
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF007AFF)
                        )
                    }
                }
                currentProject != null && authState.user != null -> {
                    // Use user data from AuthViewModel (works for all user roles)
                    val currentUser = authState.user
                    val userName = currentUser?.name ?: ""
                    val userPhone = currentUser?.phone ?: ""
                    
                    if (userName.isNotEmpty() && userPhone.isNotEmpty()) {
                        AddExpenseScreen(
                            project = currentProject!!,
                            userId = userPhone,   // Phone number as userId
                            userName = userName,
                            expenseId = expenseId?.takeIf { it.isNotEmpty() },
                            onNavigateBack = { navController.popBackStack() },
                            onExpenseAdded = { navController.popBackStack() },
                            onNavigateToExpenseChat = { projectId ->
                                navController.navigate(Screen.ExpenseChat.createRoute(projectId))
                            }
                        )
                    } else {
                        // User data not available
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "❌ User Data Not Available",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Red
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Unable to load user information. Please try again.",
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { navController.popBackStack() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4285F4)
                                )
                            ) {
                                Text("Go Back")
                            }
                        }
                    }
                }
                else -> {
                    // Project not found or error - show error and back button (only after loading completes)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (error != null) "❌ Error Loading Project" else "❌ Project Not Found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = error ?: "The selected project could not be loaded.",
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text("Go Back")
                        }
                    }
                }
            }
        }
        
        // Expense Chat Screen
        composable(
            route = Screen.ExpenseChat.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val projectViewModel: ProjectViewModel = hiltViewModel()
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.authState.collectAsState()
            
            // Load the specific project directly by ID (faster than loading all projects)
            LaunchedEffect(projectId) {
                if (projectId.isNotEmpty()) {
                    projectViewModel.loadProjectById(projectId)
                }
            }
            
            // Get the project and loading state from the viewmodel
            val currentProject by projectViewModel.currentProject.collectAsState()
            val isLoading by projectViewModel.isLoading.collectAsState()
            val error by projectViewModel.error.collectAsState()
            
            when {
                isLoading -> {
                    // Show loading state instead of error
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF007AFF)
                        )
                    }
                }
                currentProject != null -> {
                    ExpenseChatScreen(
                        project = currentProject!!,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                else -> {
                    // Project not found - show error and back button (only after loading completes)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "❌ Project Not Found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = error ?: "The requested project could not be found.",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text("Go Back", color = Color.White)
                        }
                    }
                }
            }
        }
        
        composable(
            route = Screen.TrackSubmissions.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val projectViewModel: ProjectViewModel = hiltViewModel()
            
            // Load the specific project directly by ID (faster than loading all projects)
            LaunchedEffect(projectId) {
                if (projectId.isNotEmpty()) {
                    projectViewModel.loadProjectById(projectId)
                }
            }
            
            // Get the project and loading state from the viewmodel
            val currentProject by projectViewModel.currentProject.collectAsState()
            val isLoading by projectViewModel.isLoading.collectAsState()
            val error by projectViewModel.error.collectAsState()
            
            when {
                isLoading -> {
                    // Show loading state instead of error
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF007AFF)
                        )
                    }
                }
                currentProject != null -> {
                    TrackSubmissionsScreen(
                        project = currentProject!!,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToExpenseChat = { expenseId ->
                            navController.navigate(Screen.UserExpenseChat.createRoute(expenseId))
                        }
                    )
                }
                else -> {
                    // Project not found - show error and back button
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "❌ Project Not Found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "The selected project could not be loaded.",
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text("Go Back")
                        }
                    }
                }
            }
        }

        composable(
            route = Screen.UserExpenseChat.route,
            arguments = listOf(navArgument("expenseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val expenseId = backStackEntry.arguments?.getString("expenseId") ?: ""
            UserExpenseChatScreen(
                expenseId = expenseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.AllExpenses.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            AllExpensesScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToExpenseChat = { expenseId ->
                    navController.navigate(Screen.UserExpenseChat.createRoute(expenseId))
                },
                onEditExpense = { expenseId ->
                    navController.currentBackStackEntry?.savedStateHandle?.set("expenseId", expenseId)
                    navController.navigate(Screen.AddExpense.createRoute(projectId))
                }
            )
        }
        
        // Request Status Screen
        composable(
            route = Screen.RequestStatus.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("phaseId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val phaseId = backStackEntry.arguments?.getString("phaseId") ?: ""
            com.deeksha.avr.ui.view.user.RequestStatusScreen(
                projectId = projectId,
                phaseId = phaseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // User Dashboard (Alternative entry point)
        composable(Screen.UserDashboard.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            UserDashboardScreen(
                onNavigateToProjectSelection = {
                    navController.navigate(Screen.ProjectSelection.route)
                },
                onNavigateToAddExpense = {
                    navController.navigate(Screen.ProjectSelection.route)
                },
                onNavigateToExpenseList = {
                    navController.navigate(Screen.ProjectSelection.route)
                },
                onNavigateToTrackSubmissions = {
                    navController.navigate(Screen.ProjectSelection.route)
                },
                onNavigateToChat = { projectId, projectName ->
                    navController.navigate(Screen.ChatList.createRoute(projectId, projectName))
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        
        // Approver Flow
        composable(Screen.ApproverDashboard.route) {
            ApproverDashboardScreen(
                onNavigateToPendingApprovals = {
                    navController.navigate(Screen.PendingApprovals.route)
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        
        // New Approver Project Flow
        composable(Screen.ApproverProjectSelection.route) {
            ApproverProjectSelectionScreen(
                onProjectSelected = { projectId ->
                    navController.navigate(Screen.ApproverProjectDashboard.createRoute(projectId))
                },
                onProjectReview = { projectId ->
                    navController.navigate(Screen.ApproverProjectReview.createRoute(projectId))
                },
                onNavigateToOverallReports = {
                    navController.navigate(Screen.OverallReports.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.ApproverNotificationScreen.route)
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }
        
        composable(Screen.ApproverNotificationScreen.route) {
            ApproverNotificationScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToApproverProjectDashboard = { projectId ->
                    navController.navigate(Screen.ApproverProjectDashboard.createRoute(projectId))
                },
                onNavigateToApproverProjectReview = { projectId ->
                    navController.navigate(Screen.ApproverProjectReview.createRoute(projectId))
                },
                onNavigateToPendingApprovals = { projectId ->
                    navController.navigate(Screen.ProjectPendingApprovals.createRoute(projectId))
                },
                onNavigateToChat = { projectId, chatId, otherUserName ->
                    navController.navigate(Screen.Chat.createRoute(projectId, chatId, otherUserName))
                },
                authViewModel = authViewModel
            )
        }
        
        composable(
            route = Screen.ApproverProjectDashboard.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId")?.takeIf { it.isNotBlank() } ?: ""
            
            // Validate projectId - if empty, navigate back to prevent crashes
            if (projectId.isEmpty()) {
                LaunchedEffect(Unit) {
                    android.util.Log.e("AppNavHost", "❌ ApproverProjectDashboard: Empty projectId, navigating back")
                    navController.popBackStack()
                }
                return@composable
            }
            
            ApproverProjectDashboardScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPendingApprovals = { projectId ->
                    navController.navigate(Screen.ProjectPendingApprovals.createRoute(projectId))
                },
                onNavigateToAddExpense = {
                    navController.navigate(Screen.AddExpense.createRoute(projectId))
                },
                onNavigateToReports = { projectId ->
                    navController.navigate(Screen.ApproverReports.createRoute(projectId))
                },
                onNavigateToAnalytics = { projectId ->
                    navController.navigate(Screen.ApproverAnalytics.createRoute(projectId))
                },
                onNavigateToDepartmentDetail = { projectId, departmentName ->
                    navController.navigate(Screen.DepartmentDetail.createRoute(projectId, departmentName))
                },
                onNavigateToProjectNotifications = { projectId ->
                    navController.navigate(Screen.ProjectNotifications.createRoute(projectId))
                },
                onNavigateToEditProject = { projectId ->
                    navController.navigate(Screen.EditProject.createRoute(projectId))
                },
                onNavigateToChat = { projectId, projectName ->
                    navController.navigate(Screen.ChatList.createRoute(projectId, projectName))
                },
                onNavigateToChatDetail = { projectId, chatId, otherUserName ->
                    navController.navigate(Screen.Chat.createRoute(projectId, chatId, otherUserName))
                },
                onNavigateToExpenseReview = { expenseId ->
                    navController.navigate(Screen.ReviewExpense.createRoute(expenseId))
                },
                onNavigateToProjectReview = { projectId ->
                    navController.navigate(Screen.ApproverProjectReview.createRoute(projectId))
                }
            )
        }
        
        composable(
            route = Screen.ApproverProjectReview.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            ApproverProjectReviewScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() },
                onProjectApproved = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.CategoryDetail.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("categoryName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
            CategoryDetailScreen(
                projectId = projectId,
                categoryName = categoryName,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.DepartmentDetail.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("departmentName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val departmentName = backStackEntry.arguments?.getString("departmentName") ?: ""
            DepartmentDetailScreen(
                projectId = projectId,
                departmentName = departmentName,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToExpenseChat = { expenseId ->
                    navController.navigate(Screen.ApproverExpenseChat.createRoute(expenseId))
                },
                onNavigateToReview = { expenseId ->
                    navController.navigate(Screen.ReviewExpense.createRoute(expenseId))
                },
                onNavigateToDetail = { expenseId ->
                    navController.navigate(Screen.ExpenseDetail.createRoute(expenseId))
                }
            )
        }

        // Read-only detail for approved expenses
        composable(
            route = Screen.ExpenseDetail.route,
            arguments = listOf(navArgument("expenseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val expenseId = backStackEntry.arguments?.getString("expenseId") ?: ""
            ApprovedExpenseDetailScreen(
                expenseId = expenseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.ApproverReports.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            ApproverReportsScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.ApproverAnalytics.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            AnalyticsScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.OverallReports.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            OverallReportsScreen(
                onNavigateBack = { navController.popBackStack() },
                authViewModel = authViewModel
            )
        }
        
        composable(Screen.PendingApprovals.route) {
            PendingApprovalsScreen(
                onNavigateBack = { navController.popBackStack() },
                onReviewExpense = { expenseId ->
                    navController.navigate("review_expense/$expenseId")
                },
                onNavigateToExpenseChat = { expenseId ->
                    navController.navigate(Screen.ApproverExpenseChat.createRoute(expenseId))
                }
            )
        }
        
        composable(
            route = Screen.ProjectPendingApprovals.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            PendingApprovalsScreen(
                projectId = projectId, // Pass the projectId for project-specific approvals
                onNavigateBack = { navController.popBackStack() },
                onReviewExpense = { expenseId ->
                    navController.navigate("review_expense/$expenseId")
                },
                onNavigateToExpenseChat = { expenseId ->
                    navController.navigate(Screen.ApproverExpenseChat.createRoute(expenseId))
                }
            )
        }
        
        composable(
            route = "review_expense/{expenseId}",
            arguments = listOf(navArgument("expenseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val expenseId = backStackEntry.arguments?.getString("expenseId") ?: ""
            ReviewExpenseScreen(
                expenseId = expenseId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToExpenseChat = { expenseId ->
                    navController.navigate(Screen.ApproverExpenseChat.createRoute(expenseId))
                }
            )
        }
        
        composable(
            route = Screen.ApproverExpenseChat.route,
            arguments = listOf(navArgument("expenseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val expenseId = backStackEntry.arguments?.getString("expenseId") ?: ""
            ApproverExpenseChatScreen(
                expenseId = expenseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        // Admin Flow
        composable(Screen.AdminDashboard.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            AdminDashboardScreen(
                onNavigateToManageUsers = {
                    navController.navigate(Screen.ManageUsers.route)
                },
                onNavigateToManageProjects = {
                    navController.navigate(Screen.ManageProjects.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.Reports.route)
                },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        
        composable(Screen.ManageUsers.route) {
            ManageUsersScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.ManageProjects.route) {
            ManageProjectsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Reports.route) {
            ReportsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        // Production Head Flow - Complete with all Approver functionality
        composable(Screen.ProductionHeadProjectSelection.route) {
            ProductionHeadProjectSelectionScreen(
                onProjectSelected = { projectId ->
                    navController.navigate(Screen.ProductionHeadProjectDashboard.createRoute(projectId))
                },
                onCreateUser = {
                    navController.navigate(Screen.CreateUser.route)
                },
                onNewProject = {
                    navController.navigate(Screen.NewProject.route)
                },
                onEditProject = { projectId ->
                    // Check if this is a REVIEW REJECTED project - if so, navigate to NewProject for resubmission
                    // For now, we'll check in the calling screen, but we can also check here
                    navController.navigate(Screen.EditProject.createRoute(projectId))
                },
                onNavigateToNewProjectForResubmission = { projectId ->
                    navController.navigate(Screen.NewProjectWithId.createRoute(projectId))
                },
                onNavigateToDashboard = {
                    navController.navigate(Screen.ProductionHeadDashboard.route)
                },
                onNavigateToOverallReports = {
                    navController.navigate(Screen.ProductionHeadOverallReports.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.NotificationList.route)
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }
        
        composable(
            route = Screen.EditProject.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            EditProjectScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.ProductionHeadDashboard.route) {
            ProductionHeadMainScreen(
                onNavigateToProject = { projectId ->
                    navController.navigate(Screen.ProductionHeadProjectDashboard.createRoute(projectId))
                },
                onNavigateToCreateUser = {
                    navController.navigate(Screen.CreateUser.route)
                },
                onNavigateToViewAllUsers = {
                    navController.navigate(Screen.ViewAllUsers.route)
                },
                onNavigateToRoleManagement = {
                    navController.navigate(Screen.RoleManagement.route)
                },
                onNavigateToNewProject = {
                    navController.navigate(Screen.NewProject.route)
                },
                onNavigateToEditProject = { projectId ->
                    navController.navigate(Screen.EditProject.createRoute(projectId))
                },
                onNavigateToNewProjectForResubmission = { projectId ->
                    navController.navigate(Screen.NewProjectWithId.createRoute(projectId))
                },
                onNavigateToOverallReports = {
                    navController.navigate(Screen.ProductionHeadOverallReports.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.NotificationList.route)
                },
                onNavigateToSelectTemplate = {
                    navController.navigate(Screen.SelectTemplate.route)
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        
        composable(
            route = Screen.ProductionHeadProjectDashboard.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            ProductionHeadProjectDashboard(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPendingApprovals = {
                    navController.navigate(Screen.ProductionHeadProjectPendingApprovals.createRoute(projectId))
                },
                onNavigateToAddExpense = { projectId ->
                    navController.navigate(Screen.AddExpense.createRoute(projectId))
                },
                onNavigateToReports = { 
                    navController.navigate(Screen.ProductionHeadReports.createRoute(projectId))
                },
                onNavigateToAnalytics = {
                    navController.navigate(Screen.ProductionHeadAnalytics.createRoute(projectId))
                },
                onNavigateToProjectNotifications = { projectId ->
                    navController.navigate(Screen.ProjectNotifications.createRoute(projectId))
                },
                onNavigateToDepartmentDetail = { projectId, departmentName ->
                    navController.navigate(Screen.DepartmentDetail.createRoute(projectId, departmentName))
                },
                onNavigateToDelegation = {
                    navController.navigate(Screen.Delegation.createRoute(projectId))
                },
                onNavigateToEditProject = { projectId ->
                    navController.navigate(Screen.EditProject.createRoute(projectId))
                },
                onNavigateToChat = { projectId, projectName ->
                    navController.navigate(Screen.ChatList.createRoute(projectId, projectName))
                }
            )
        }
        
        composable(
            route = Screen.Delegation.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            DelegationScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.ProductionHeadPendingApprovals.route) {
            ProductionHeadPendingApprovals(
                projectId = null, // Overall pending approvals
                onNavigateBack = { navController.popBackStack() },
                onReviewExpense = { expenseId ->
                    navController.navigate(Screen.ProductionHeadReviewExpense.createRoute(expenseId))
                },
                onNavigateToExpenseChat = { expenseId ->
                    navController.navigate(Screen.ApproverExpenseChat.createRoute(expenseId))
                }
            )
        }
        
        composable(
            route = Screen.ProductionHeadProjectPendingApprovals.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            ProductionHeadPendingApprovals(
                projectId = projectId, // Project-specific pending approvals
                onNavigateBack = { navController.popBackStack() },
                onReviewExpense = { expenseId ->
                    navController.navigate(Screen.ProductionHeadReviewExpense.createRoute(expenseId))
                },
                onNavigateToExpenseChat = { expenseId ->
                    navController.navigate(Screen.ApproverExpenseChat.createRoute(expenseId))
                }
            )
        }
        
        composable(
            route = Screen.ProductionHeadReviewExpense.route,
            arguments = listOf(navArgument("expenseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val expenseId = backStackEntry.arguments?.getString("expenseId") ?: ""
            ReviewExpenseScreen(
                expenseId = expenseId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.ProductionHeadReports.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            ProductionHeadReports(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.ProductionHeadAnalytics.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            ProductionHeadAnalytics(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = Screen.ProductionHeadCategoryDetail.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("categoryName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
            ProductionHeadCategoryDetail(
                projectId = projectId,
                categoryName = categoryName,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(Screen.ProductionHeadOverallReports.route) {
            ProductionHeadOverallReports(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToProject = { projectId ->
                    navController.navigate(Screen.ProductionHeadProjectDashboard.createRoute(projectId))
                }
            )
        }
        
        composable(Screen.CreateUser.route) {
            CreateUserScreen(
                onNavigateBack = { 
                    // Simply pop back to previous screen
                    navController.popBackStack()
                },
                onUserCreated = { 
                    // Navigate back to Production Head Dashboard after creating user
                    navController.navigate(Screen.ProductionHeadDashboard.route) {
                        popUpTo(Screen.ProductionHeadDashboard.route) { inclusive = false }
                    }
                }
            )
        }
        
        composable(Screen.ViewAllUsers.route) {
            ViewAllUsersScreen(
                onNavigateBack = { 
                    // Simply pop back to previous screen
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.RoleManagement.route) {
            RoleManagementScreen(
                onNavigateBack = { 
                    // Simply pop back to previous screen
                    navController.popBackStack()
                }
            )
        }
        
        // New Project with draft ID (for loading draft projects)
        // IMPORTANT: This must come BEFORE NewProjectWithId to avoid route conflicts
        composable(
            route = Screen.NewProjectWithDraft.route,
            arguments = listOf(navArgument("draftId") { type = NavType.StringType })
        ) { backStackEntry ->
            android.util.Log.d("AppNavHost", "🎯 NewProjectWithDraft composable called!")
            val draftId = backStackEntry.arguments?.getString("draftId")
            val viewModel: ProductionHeadViewModel = hiltViewModel()
            
            android.util.Log.d("AppNavHost", "📥 Loading NewProject with draft ID: $draftId")
            android.util.Log.d("AppNavHost", "📥 Route: ${backStackEntry.destination.route}")
            android.util.Log.d("AppNavHost", "📥 Arguments: ${backStackEntry.arguments}")
            android.util.Log.d("AppNavHost", "📥 Draft ID extracted: $draftId")
            
            NewProjectScreen(
                onNavigateBack = { navController.popBackStack() },
                onProjectCreated = { navController.popBackStack() },
                onNavigateToDraftProjects = {
                    navController.navigate(Screen.DraftProjects.route)
                },
                selectedDraftId = draftId,
                onNavigateToReview = { projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers ->
                    // Debug logging before storing
                    android.util.Log.d("AppNavHost", "🚀 Navigating to Review with ${phases.size} phases (Draft)")
                    phases.forEachIndexed { idx, phase ->
                        val phaseBudget = phase.departments.sumOf { it.totalBudget }
                        android.util.Log.d("AppNavHost", "  Phase ${idx + 1}: ${phase.phaseName}, Budget: $phaseBudget, Departments: ${phase.departments.size}")
                    }
                    
                    // Store data temporarily in ViewModel and navigate
                    viewModel.setReviewData(projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers)
                    navController.navigate(Screen.ReviewProject.route)
                },
                viewModel = viewModel
            )
        }
        
        // New Project with projectId (for resubmitting REVIEW REJECTED projects)
        composable(
            route = Screen.NewProjectWithId.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val viewModel: ProductionHeadViewModel = hiltViewModel()
            
            // Set projectIdForResubmission in ViewModel
            LaunchedEffect(projectId) {
                viewModel.projectIdForResubmission = projectId
            }
            
            NewProjectScreen(
                onNavigateBack = { navController.popBackStack() },
                onProjectCreated = {
                    navController.popBackStack()
                },
                onNavigateToDraftProjects = {
                    navController.navigate(Screen.DraftProjects.route)
                },
                projectIdForResubmission = projectId,
                onNavigateToReview = { projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers ->
                    // Debug logging before storing
                    android.util.Log.d("AppNavHost", "🚀 Navigating to Review with ${phases.size} phases (Resubmission)")
                    phases.forEachIndexed { idx, phase ->
                        val phaseBudget = phase.departments.sumOf { it.totalBudget }
                        android.util.Log.d("AppNavHost", "  Phase ${idx + 1}: ${phase.phaseName}, Budget: $phaseBudget, Departments: ${phase.departments.size}")
                    }
                    
                    // Store data temporarily in ViewModel and navigate
                    // Keep projectIdForResubmission in ViewModel so ReviewProjectScreen can use it
                    viewModel.setReviewData(projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers)
                    navController.navigate(Screen.ReviewProject.route)
                },
                viewModel = viewModel
            )
        }
        
        composable(Screen.NewProject.route) { backStackEntry ->
            android.util.Log.d("AppNavHost", "⚠️ Regular NewProject route called (not draft route)")
            // This ViewModel instance will be the source of truth for review data.
            val viewModel: ProductionHeadViewModel = hiltViewModel()
            val savedStateHandle = backStackEntry.savedStateHandle
            
            // Observe loadDraftId from savedStateHandle - use a key to force recomposition
            var loadDraftId by remember { mutableStateOf<String?>(null) }
            
            // Check for draft ID when screen becomes visible or recomposes
            LaunchedEffect(backStackEntry) {
                // Check immediately when composable is created
                val draftId = savedStateHandle.get<String>("loadDraftId")
                if (draftId != null) {
                    loadDraftId = draftId
                    android.util.Log.d("AppNavHost", "📥 Found draft ID in savedStateHandle: $draftId")
                    // Don't remove immediately - let NewProjectScreen handle it after loading
                }
            }
            
            // Also check when savedStateHandle might have changed (e.g., when returning from DraftProjects)
            LaunchedEffect(Unit) {
                // Re-check savedStateHandle periodically to catch updates
                kotlinx.coroutines.delay(100) // Small delay to ensure savedStateHandle is updated
                val draftId = savedStateHandle.get<String>("loadDraftId")
                if (draftId != null && draftId != loadDraftId) {
                    loadDraftId = draftId
                    android.util.Log.d("AppNavHost", "📥 Draft ID updated after delay: $draftId")
                }
            }
            
            NewProjectScreen(
                onNavigateBack = { navController.popBackStack() },
                onProjectCreated = { navController.popBackStack() },
                onNavigateToDraftProjects = {
                    navController.navigate(Screen.DraftProjects.route)
                },
                selectedDraftId = loadDraftId,
                onNavigateToReview = { projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers ->
                    // Debug logging before storing
                    android.util.Log.d("AppNavHost", "🚀 Navigating to Review with ${phases.size} phases")
                    phases.forEachIndexed { idx, phase ->
                        val phaseBudget = phase.departments.sumOf { it.totalBudget }
                        android.util.Log.d("AppNavHost", "  Phase ${idx + 1}: ${phase.phaseName}, Budget: $phaseBudget, Departments: ${phase.departments.size}")
                    }
                    
                    // Store data temporarily in ViewModel and navigate
                    viewModel.setReviewData(projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers)
                    navController.navigate(Screen.ReviewProject.route)
                },
                viewModel = viewModel
            )
        }
        
        composable(Screen.DraftProjects.route) {
            DraftProjectsScreen(
                onNavigateBack = { navController.popBackStack() },
                onDraftSelected = { draft ->
                    // Navigate directly to NewProject screen with draft ID in route
                    val route = Screen.NewProjectWithDraft.createRoute(draft.id)
                    android.util.Log.d("AppNavHost", "🚀 Navigating to NewProject with draft ID: ${draft.id}")
                    android.util.Log.d("AppNavHost", "🚀 Route: $route")
                    
                    // Navigate to NewProject screen with draft ID as route parameter
                    navController.navigate(route) {
                        // Pop back to remove DraftProjects screen from back stack
                        popUpTo(Screen.DraftProjects.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        
        // Select Template Screen
        composable(Screen.SelectTemplate.route) {
            val projectViewModel: ProjectViewModel = hiltViewModel()
            com.deeksha.avr.ui.view.productionhead.SelectTemplateScreen(
                onDismiss = { navController.popBackStack() },
                onTemplateSelected = { template ->
                    // Navigate to NewProject with template ID
                    navController.navigate(Screen.NewProjectWithTemplate.createRoute(template.id)) {
                        popUpTo(Screen.SelectTemplate.route) { inclusive = true }
                    }
                },
                onCreateNew = {
                    navController.navigate(Screen.NewProject.route) {
                        popUpTo(Screen.SelectTemplate.route) { inclusive = true }
                    }
                },
                projectRepository = projectViewModel.projectRepository
            )
        }
        
        // New Project with Template
        composable(
            route = Screen.NewProjectWithTemplate.route,
            arguments = listOf(navArgument("templateId") { type = NavType.StringType })
        ) { backStackEntry ->
            val templateId = backStackEntry.arguments?.getString("templateId") ?: ""
            val viewModel: ProductionHeadViewModel = hiltViewModel()
            
            // Find template and pre-fill NewProjectScreen
            val template = com.deeksha.avr.model.ProjectTemplates.templates.find { it.id == templateId }
            
            android.util.Log.d("AppNavHost", "📥 Loading template with ID: $templateId")
            android.util.Log.d("AppNavHost", "📥 Template found: ${template != null}")
            if (template != null) {
                android.util.Log.d("AppNavHost", "📥 Template name: ${template.name}, Phases: ${template.phases.size}")
            }
            
            NewProjectScreen(
                onNavigateBack = { navController.popBackStack() },
                onProjectCreated = { navController.popBackStack() },
                onNavigateToDraftProjects = {
                    navController.navigate(Screen.DraftProjects.route)
                },
                selectedTemplate = template,
                onNavigateToReview = { projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers ->
                    android.util.Log.d("AppNavHost", "🚀 Navigating to Review with ${phases.size} phases (Template)")
                    phases.forEachIndexed { idx, phase ->
                        val phaseBudget = phase.departments.sumOf { it.totalBudget }
                        android.util.Log.d("AppNavHost", "  Phase ${idx + 1}: ${phase.phaseName}, Budget: $phaseBudget, Departments: ${phase.departments.size}")
                    }
                    
                    viewModel.setReviewData(projectName, description, client, location, currency, plannedStartDate, handoverDate, maintenanceDate, phases, approver, teamMembers)
                    navController.navigate(Screen.ReviewProject.route)
                },
                viewModel = viewModel
            )
        }
        
        composable(Screen.ReviewProject.route) {
            // Scope to the NewProject destination so we share the SAME ViewModel instance
            // Try to get parent entry - could be NewProject or NewProjectWithId
            val parentEntry = remember(navController) { 
                try {
                    navController.getBackStackEntry(Screen.NewProject.route)
                } catch (e: Exception) {
                    try {
                        navController.getBackStackEntry(Screen.NewProjectWithId.route)
                    } catch (e2: Exception) {
                        navController.previousBackStackEntry ?: navController.currentBackStackEntry!!
                    }
                }
            }
            val viewModel: ProductionHeadViewModel = hiltViewModel(parentEntry)
            val reviewData by viewModel.reviewData.collectAsState()
            val projectIdForResubmission = viewModel.projectIdForResubmission
            
            // Ensure we have valid review data before rendering
            LaunchedEffect(Unit) {
                android.util.Log.d("AppNavHost", "📋 ReviewProject composable - Phases: ${reviewData.phases.size}")
                reviewData.phases.forEachIndexed { idx, phase ->
                    val phaseBudget = phase.departments.sumOf { it.totalBudget }
                    android.util.Log.d("AppNavHost", "  Phase ${idx + 1}: ${phase.phaseName}, Budget: $phaseBudget")
                }
            }
            
            ReviewProjectScreen(
                projectName = reviewData.projectName,
                description = reviewData.description,
                client = reviewData.client,
                location = reviewData.location,
                currency = reviewData.currency,
                plannedStartDate = reviewData.plannedStartDate,
                handoverDate = reviewData.handoverDate,
                maintenanceDate = reviewData.maintenanceDate,
                phases = reviewData.phases, // This will trigger recomposition when reviewData changes
                selectedApprover = reviewData.approver,
                selectedTeamMembers = reviewData.teamMembers,
                onNavigateBack = { navController.popBackStack() },
                onProjectCreated = {
                    // Clear projectIdForResubmission after successful resubmission
                    viewModel.projectIdForResubmission = null
                    navController.popBackStack()
                },
                projectIdForResubmission = projectIdForResubmission,
                viewModel = viewModel
            )
        }
        
        // Chat Screens
        composable(
            route = Screen.ChatList.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("projectName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val projectName = backStackEntry.arguments?.getString("projectName") ?: ""
            ChatListScreen(
                projectId = projectId,
                projectName = projectName,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToChat = { pId, chatId, otherUserId, otherUserName ->
                    navController.navigate(Screen.Chat.createRoute(pId, chatId, otherUserName))
                }
            )
        }
        
        composable(
            route = Screen.Chat.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("chatId") { type = NavType.StringType },
                navArgument("otherUserName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
            val otherUserName = backStackEntry.arguments?.getString("otherUserName") ?: ""
            ChatScreen(
                projectId = projectId,
                chatId = chatId,
                otherUserName = otherUserName,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
