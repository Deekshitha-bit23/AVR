package com.deeksha.avr.ui.view.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.ChatMember
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    projectId: String,
    projectName: String,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String, String, String, String) -> Unit, // projectId, chatId, userId, userName
    chatViewModel: ChatViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authState by authViewModel.authState.collectAsState()
    val chatState by chatViewModel.chatState.collectAsState()
    val currentUser = authState.user

    LaunchedEffect(projectId, currentUser?.phone) {
        android.util.Log.d("ChatListScreen", "LaunchedEffect triggered - projectId: $projectId, currentUser: ${currentUser?.uid}")
        android.util.Log.d("ChatListScreen", "Current user details - Name: ${currentUser?.name}, Role: ${currentUser?.role}, Phone: ${currentUser?.phone}")
        currentUser?.phone?.let { userPhone ->
            // Use phone number for comparison since Firestore uses phone numbers as IDs
            android.util.Log.d("ChatListScreen", "Loading team members for projectId: $projectId, userPhone: $userPhone")
            chatViewModel.loadTeamMembers(projectId, userPhone)
            // Also load user chats to get unread counts
            chatViewModel.loadUserChats(userPhone, projectId)
        } ?: run {
            android.util.Log.e("ChatListScreen", "Current user is null!")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Chats",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = "Project Team Chats",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
                .padding(paddingValues)
        ) {
            // Project Name Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = projectName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4CAF50))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Active",
                            fontSize = 14.sp,
                            color = Color(0xFF4CAF50),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Team Members List
            if (chatState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (chatState.error != null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Error loading team members",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = chatState.error ?: "Unknown error",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = {
                            currentUser?.phone?.let { userPhone ->
                                chatViewModel.loadTeamMembers(projectId, userPhone)
                            }
                        }) {
                            Text("Retry")
                        }
                    }
                }
            } else if (chatState.teamMembers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "No team members found",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Project ID: $projectId\nUser Phone: ${currentUser?.phone}",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    // Group Chat Item at the top
                    item {
                        val groupChatId = "group_chat_$projectId"
                        val groupChat = chatState.chats.find { it.id == groupChatId }
                        // Get unread count - try phone first, then UID
                        val groupUnreadCount = currentUser?.let { user ->
                            val phone = user.phone ?: ""
                            val uid = user.uid ?: ""
                            val count = (groupChat?.unreadCount?.get(phone) as? Number)?.toInt() 
                                ?: (groupChat?.unreadCount?.get(uid) as? Number)?.toInt() 
                                ?: 0
                            android.util.Log.d("ChatListScreen", "Group chat unread count: $count (phone: $phone, uid: $uid)")
                            count
                        } ?: 0
                        
                        GroupChatItem(
                            projectName = projectName,
                            memberCount = chatState.teamMembers.size,
                            unreadCount = groupUnreadCount,
                            onClick = {
                                currentUser?.let { user ->
                                    chatViewModel.startGroupChat(
                                        projectId = projectId,
                                        currentUserId = user.phone,
                                        onChatCreated = { chatId ->
                                            onNavigateToChat(projectId, chatId, "group", "Group Chat")
                                        }
                                    )
                                }
                            }
                        )
                    }
                    
                    // Individual team member chats
                    items(chatState.teamMembers) { member ->
                        // Find PRIVATE chat for this member (exactly 2 participants, not group chat)
                        val memberChat = chatState.chats.find { chat ->
                            // Exclude group chats
                            val participants = chat.participantsList
                            val isGroupChat = chat.id == "group_chat_$projectId" || 
                                            (participants.size > 2) // Group chats have more than 2 participants
                            
                            if (isGroupChat) {
                                return@find false
                            }
                            
                            // Check if this is a private chat (exactly 2 participants) containing both users
                            val isPrivateChat = participants.size == 2 // Private chats must have exactly 2 participants
                            
                            if (!isPrivateChat) {
                                return@find false
                            }
                            
                            val currentUserPhone = currentUser?.phone ?: ""
                            // Check if chat contains current user and member (by userId or phone)
                            val containsCurrentUser = participants.contains(currentUserPhone) || 
                                                      (currentUser?.uid != null && participants.contains(currentUser.uid))
                            val containsMember = participants.contains(member.userId) || 
                                                participants.contains(member.phone)
                            
                            // Only match if it's a private chat with exactly 2 participants
                            containsCurrentUser && containsMember
                        }
                        
                        // Get unread count - try phone first, then UID
                        val unreadCount = currentUser?.let { user ->
                            val phone = user.phone ?: ""
                            val uid = user.uid ?: ""
                            val count = (memberChat?.unreadCount?.get(phone) as? Number)?.toInt() 
                                ?: (memberChat?.unreadCount?.get(uid) as? Number)?.toInt() 
                                ?: 0
                            android.util.Log.d("ChatListScreen", "Chat with ${member.name} unread count: $count (phone: $phone, uid: $uid, chatId: ${memberChat?.id})")
                            count
                        } ?: 0
                        
                        TeamMemberChatItem(
                            member = member,
                            unreadCount = unreadCount,
                            onClick = {
                                currentUser?.let { user ->
                                    // Use phone numbers for both users since that's how IDs are stored
                                    chatViewModel.startChat(
                                        projectId = projectId,
                                        currentUserId = user.phone,
                                        otherUserId = member.userId,
                                        onChatCreated = { chatId ->
                                            onNavigateToChat(projectId, chatId, member.userId, member.name)
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GroupChatItem(
    projectName: String,
    memberCount: Int,
    unreadCount: Int = 0,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFE8F5E9), // Light green background for group chat
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Group Icon
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50)), // Green for group
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Group Info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Group Chat",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = "$memberCount members • All team members",
                    fontSize = 14.sp,
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Unread count badge
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF44336)), // Red badge
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            // Chevron
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.Gray
            )
        }
    }
}

@Composable
fun TeamMemberChatItem(
    member: ChatMember,
    unreadCount: Int = 0,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(getRoleColor(member.role)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // User Info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = member.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
                Text(
                    text = getRoleDisplayName(member.role),
                    fontSize = 14.sp,
                    color = getRoleColor(member.role),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Online Status and Last Seen
            Column(
                horizontalAlignment = Alignment.End
            ) {
                if (member.isOnline) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50))
                    )
                } else {
                    Text(
                        text = getLastSeenText(member.lastSeen),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Unread count badge
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF44336)), // Red badge
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            // Chevron
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.Gray
            )
        }
    }
}

private fun getRoleColor(role: UserRole): Color {
    return when (role) {
        UserRole.APPROVER -> Color(0xFFFF9800)
        UserRole.BUSINESS_HEAD -> Color(0xFF9C27B0)
        UserRole.ADMIN -> Color(0xFFF44336)
        UserRole.USER -> Color(0xFF2196F3)
    }
}

private fun getRoleDisplayName(role: UserRole): String {
    return when (role) {
        UserRole.APPROVER -> "Approver"
        UserRole.BUSINESS_HEAD -> "Production Head"
        UserRole.ADMIN -> "Admin"
        UserRole.USER -> "User"
    }
}

private fun getLastSeenText(timestamp: Long): String {
    if (timestamp == 0L) return ""
    
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    
    return when {
        diff < 60000 -> "Just now"
        diff < 3600000 -> "${diff / 60000}m ago"
        diff < 86400000 -> "${diff / 3600000}h ago"
        diff < 604800000 -> "${diff / 86400000}d ago"
        else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(timestamp))
    }
}
