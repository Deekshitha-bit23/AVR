package com.deeksha.avr.ui.view.businesshead

import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.ui.view.businesshead.reports.TracuraDashboardReports
import com.deeksha.avr.viewmodel.OverallReportsViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel

@Composable
fun BusinessHeadOverallReports(
    onNavigateBack: () -> Unit,
    onNavigateToProject: ((String) -> Unit)? = null,
    overallReportsViewModel: OverallReportsViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel()
) {
    TracuraDashboardReports(
        onNavigateBack = onNavigateBack,
        onNavigateToProject = onNavigateToProject,
        overallReportsViewModel = overallReportsViewModel,
        projectViewModel = projectViewModel
    )
} 