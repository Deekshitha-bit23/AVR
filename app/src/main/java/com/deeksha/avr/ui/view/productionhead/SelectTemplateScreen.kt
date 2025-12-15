package com.deeksha.avr.ui.view.productionhead

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deeksha.avr.R
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.ProjectTemplate
import com.deeksha.avr.model.ProjectTemplates
import com.deeksha.avr.repository.ProjectRepository
import com.deeksha.avr.viewmodel.ProjectViewModel
import kotlinx.coroutines.launch
import android.util.Log
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectTemplateScreen(
    onDismiss: () -> Unit,
    onTemplateSelected: (ProjectTemplate) -> Unit,
    onCreateNew: () -> Unit,
    projectRepository: ProjectRepository,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var businessType by remember { mutableStateOf<String?>(null) }
    var isLoadingBusinessType by remember { mutableStateOf(true) }
    
    // Fetch customer's businessType
    LaunchedEffect(Unit) {
        try {
            businessType = projectRepository.getCustomerBusinessType()
            Log.d("SelectTemplateScreen", "📊 Customer business type: $businessType")
            Log.d("SelectTemplateScreen", "📋 Total templates available: ${ProjectTemplates.templates.size}")
            Log.d("SelectTemplateScreen", "📋 Templates by type:")
            ProjectTemplates.templates.groupBy { it.businessType }.forEach { (type, templates) ->
                Log.d("SelectTemplateScreen", "  $type: ${templates.size} templates")
            }
        } catch (e: Exception) {
            Log.e("SelectTemplateScreen", "❌ Error fetching business type: ${e.message}")
        } finally {
            isLoadingBusinessType = false
        }
    }
    
    // Use local templates for all business types (Construction, Media, Interior Design)
    // Show empty list while loading to prevent showing wrong templates
    val allTemplates = remember(ProjectTemplates.templates, businessType, isLoadingBusinessType) {
        if (isLoadingBusinessType) {
            // Show empty list while loading business type
            Log.d("SelectTemplateScreen", "⏳ Loading business type, showing empty list")
            emptyList()
        } else if (businessType != null) {
            val filtered = ProjectTemplates.templates.filter { 
                it.businessType == businessType 
            }
            Log.d("SelectTemplateScreen", "✅ Filtered ${filtered.size} templates for business type: $businessType")
            filtered.forEach { template ->
                Log.d("SelectTemplateScreen", "  - ${template.name} (${template.id})")
            }
            filtered
        } else {
            // If businessType is null after loading, show all templates as fallback
            Log.d("SelectTemplateScreen", "⚠️ Business type is null after loading, showing all templates")
            ProjectTemplates.templates
        }
    }
    
    val filteredTemplates = remember(searchQuery, allTemplates) {
        if (searchQuery.isBlank()) {
            allTemplates
        } else {
            allTemplates.filter { template ->
                template.name.contains(searchQuery, ignoreCase = true) ||
                template.description.contains(searchQuery, ignoreCase = true)
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    TextButton(onClick = onDismiss) {
                        Text(
                            "Cancel",
                            color = Color(0xFF8E8E93),
                            fontSize = 17.sp
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onCreateNew) {
                        Text(
                            "Create New",
                            color = Color(0xFF007AFF),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Normal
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
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFF5F5F5))
        ) {
            // Select Template Header
            Text(
                text = "Select Template",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            )
            
            // Search Bar - merged with background
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search templates...", color = Color(0xFF8E8E93)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFF5F5F5),
                    unfocusedContainerColor = Color(0xFFF5F5F5),
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                singleLine = true
            )
            
            // Template List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredTemplates) { template ->
                    TemplateCard(
                        template = template,
                        onClick = {
                            onTemplateSelected(template)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: ProjectTemplate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Icon
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            Color(0xFF007AFF),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (template.id == "road_infrastructure") {
                        Image(
                            painter = painterResource(id = R.drawable.ic_road_infrastructure),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            colorFilter = ColorFilter.tint(Color.White)
                        )
                    } else {
                        Icon(
                            imageVector = template.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                
                // Content
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = template.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    
                    Text(
                        text = template.description,
                        fontSize = 14.sp,
                        color = Color(0xFF8E8E93),
                        maxLines = 2
                    )
                }
                
                // Arrow Head Icon - aligned to top
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFF8E8E93),
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Divider line above phases and departments - full width
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFE5E5EA))
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Details Column - Department and Phase below, completely left-aligned
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Phases
                Row(
                    modifier = Modifier.wrapContentWidth(Alignment.Start),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${template.phaseCount} Phases",
                        fontSize = 13.sp,
                        color = Color(0xFF8E8E93),
                        fontWeight = FontWeight.Normal
                    )
                }
                
                // Departments
                Row(
                    modifier = Modifier.wrapContentWidth(Alignment.Start),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${template.departmentCount} Departments",
                        fontSize = 13.sp,
                        color = Color(0xFF8E8E93),
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

