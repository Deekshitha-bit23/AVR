package com.deeksha.avr.ui.view.productionhead

import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.ui.view.productionhead.reports.TracuraDashboardReports
import com.deeksha.avr.viewmodel.OverallReportsViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel

@Composable
fun ProductionHeadOverallReports(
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