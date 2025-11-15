package com.deeksha.avr.ui.view.productionhead

import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.ui.view.productionhead.reports.TracuraDashboardReports
import com.deeksha.avr.viewmodel.OverallReportsViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel

@Composable
fun ProductionHeadOverallReports(
    onNavigateBack: () -> Unit,
    overallReportsViewModel: OverallReportsViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel()
) {
    TracuraDashboardReports(
        onNavigateBack = onNavigateBack,
        overallReportsViewModel = overallReportsViewModel,
        projectViewModel = projectViewModel
    )
} 