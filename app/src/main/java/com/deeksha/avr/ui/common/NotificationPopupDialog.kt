package com.deeksha.avr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.deeksha.avr.model.Notification
import com.deeksha.avr.model.Project
import com.deeksha.avr.utils.FormatUtils
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Comprehensive notification popup dialog for project selection view
 * Shows Phase Requests, Declined Projects, and Notifications sections
 * Matches the screenshot design with scrolling and proper layout
 */
@Composable
fun NotificationPopupDialog(
    notifications: List<Notification>,
    declinedProjects: List<Project> = emptyList(),
    phaseRequests: List<Map<String, Any>> = emptyList(),
    rejectedByNames: Map<String, String> = emptyMap(),
    userRole: String = "",
    isLoadingPhaseRequests: Boolean = false,
    onDismiss: () -> Unit,
    onNotificationClick: (Notification) -> Unit = {},
    onDeclinedProjectClick: (String) -> Unit = {},
    onPhaseRequestClick: (String) -> Unit = {},
    onViewAllClick: () -> Unit = {},
    onMarkAsRead: (String) -> Unit = {}
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header - "Notifications" title centered
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Notifications",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                
                Divider(color = Color.LightGray.copy(alpha = 0.3f))
                
                // Scrollable content
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Section 1: PHASE REQUESTS (for Production Head)
                    if (userRole == "PRODUCTION_HEAD" && (phaseRequests.isNotEmpty() || isLoadingPhaseRequests)) {
                        item {
                            SectionHeader(
                                title = "PHASE REQUESTS",
                                badgeCount = phaseRequests.size,
                                badgeColor = Color(0xFFFF9800) // Orange
                            )
                        }
                        
                        if (isLoadingPhaseRequests) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = Color(0xFFFF9800)
                                    )
                                }
                            }
                        } else {
                            items(phaseRequests) { request ->
                                PhaseRequestPopupItem(
                                    request = request,
                                    onClick = {
                                        val projectId = (request["projectId"] as? String) ?: ""
                                        if (projectId.isNotEmpty()) {
                                            onPhaseRequestClick(projectId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                    
                    // Section 2: DECLINED PROJECTS (for Production Head)
                    if (userRole == "PRODUCTION_HEAD" && declinedProjects.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "DECLINED PROJECTS",
                                badgeCount = declinedProjects.size,
                                badgeColor = Color(0xFFF44336) // Red
                            )
                        }
                        
                        items(declinedProjects) { project ->
                            DeclinedProjectPopupItem(
                                project = project,
                                rejectedByName = rejectedByNames[project.rejectedBy] ?: "Unknown",
                                onClick = {
                                    project.id?.let { onDeclinedProjectClick(it) }
                                }
                            )
                        }
                    }
                    
                    // Section 3: NOTIFICATIONS (only unread)
                    val unreadNotifications = notifications.filter { !it.isRead }
                    if (unreadNotifications.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "NOTIFICATIONS",
                                badgeCount = unreadNotifications.size,
                                badgeColor = Color(0xFF4285F4) // Blue
                            )
                        }
                        
                        items(unreadNotifications.sortedByDescending { it.createdAt.seconds }) { notification ->
                            NotificationPopupItem(
                                notification = notification,
                                onClick = {
                                    onNotificationClick(notification)
                                    if (!notification.isRead) {
                                        onMarkAsRead(notification.id)
                                    }
                                }
                            )
                        }
                    }
                    
                    // Empty state
                    if (phaseRequests.isEmpty() && declinedProjects.isEmpty() && unreadNotifications.isEmpty() && !isLoadingPhaseRequests) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.Notifications,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "No Notifications",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                    
                    // Spacer before buttons
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                
                // Bottom buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // View All button (if there are notifications)
                    if (notifications.isNotEmpty()) {
                        TextButton(
                            onClick = onViewAllClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "View All (${notifications.size})",
                                color = Color(0xFF4285F4),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    
                    // Close button
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4285F4)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Close",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    badgeCount: Int,
    badgeColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            if (badgeCount > 0) {
                Badge(
                    containerColor = badgeColor,
                    contentColor = Color.White
                ) {
                    Text(
                        text = badgeCount.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PhaseRequestPopupItem(
    request: Map<String, Any>,
    onClick: () -> Unit
) {
    val phaseName = (request["phaseName"] as? String) ?: "Phase"
    val userID = (request["userID"] as? String) ?: ""
    val extendedDate = (request["extendedDate"] as? String) ?: ""
    val createdAt = request["createdAt"] as? com.google.firebase.Timestamp
    
    val dateText = if (extendedDate.isNotEmpty()) {
        try {
            val dateParts = extendedDate.split("/")
            if (dateParts.size == 3) {
                val day = dateParts[0].toInt()
                val month = dateParts[1].toInt()
                val year = dateParts[2].toInt()
                val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                val date = java.util.Calendar.getInstance().apply {
                    set(year, month - 1, day)
                }.time
                dateFormatter.format(date)
            } else {
                extendedDate
            }
        } catch (e: Exception) {
            extendedDate
        }
    } else {
        createdAt?.let { FormatUtils.formatTimeAgo(it) } ?: "Recently"
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Orange clock icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = Color(0xFFFF9800).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = phaseName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = userID,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (extendedDate.isNotEmpty()) {
                    Text(
                        text = "Extend to: $extendedDate",
                        fontSize = 14.sp,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            // Date on right
            Text(
                text = dateText,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun DeclinedProjectPopupItem(
    project: Project,
    rejectedByName: String,
    onClick: () -> Unit
) {
    val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val rejectedDate = dateFormatter.format(project.updatedAt.toDate())
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Project Name
            Text(
                text = project.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            
            // Rejection Reason (in red)
            if (!project.rejectionReason.isNullOrBlank()) {
                Text(
                    text = project.rejectionReason ?: "",
                    fontSize = 14.sp,
                    color = Color(0xFFF44336), // Red color
                    lineHeight = 20.sp
                )
            }
            
            // Date Rejected and Rejected By
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Date Rejected
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = rejectedDate,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                
                // Rejected By
                if (!project.rejectedBy.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Rejected by: $rejectedByName",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPopupItem(
    notification: Notification,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) Color.White else Color(0xFFF0F8FF)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Gray bell icon
            Icon(
                Icons.Default.Notifications,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Notification content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = notification.title,
                    fontSize = 14.sp,
                    fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = notification.message,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Time on right
            Text(
                text = FormatUtils.formatTimeAgo(notification.createdAt),
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

