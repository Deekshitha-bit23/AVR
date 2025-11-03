package com.deeksha.avr.ui.view.common

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    onNavigateNext: () -> Unit
) {
    var isLoading by remember { mutableStateOf(true) }
    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    LaunchedEffect(Unit) {
        // Show splash for 2.5 seconds
        delay(2500)
        isLoading = false
        onNavigateNext()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 40.dp)
        ) {
            // TR Logo with gradient - Stylized intertwined letters
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Letter T - Purple with flowing curves
                    val tPath = Path().apply {
                        // Flowing vertical stroke (curved)
                        moveTo(size.width * 0.3f, size.height * 0.2f)
                        cubicTo(
                            size.width * 0.28f, size.height * 0.3f,
                            size.width * 0.32f, size.height * 0.5f,
                            size.width * 0.35f, size.height * 0.7f
                        )
                        // Horizontal bar (extends over R)
                        moveTo(size.width * 0.1f, size.height * 0.35f)
                        cubicTo(
                            size.width * 0.25f, size.height * 0.33f,
                            size.width * 0.75f, size.height * 0.33f,
                            size.width * 0.85f, size.height * 0.35f
                        )
                    }
                    
                    // Letter R - Teal, nestled within T
                    val rPath = Path().apply {
                        // Vertical stroke
                        moveTo(size.width * 0.55f, size.height * 0.35f)
                        lineTo(size.width * 0.55f, size.height * 0.85f)
                        
                        // Top curved loop
                        moveTo(size.width * 0.55f, size.height * 0.35f)
                        cubicTo(
                            size.width * 0.62f, size.height * 0.32f,
                            size.width * 0.72f, size.height * 0.38f,
                            size.width * 0.75f, size.height * 0.45f
                        )
                        cubicTo(
                            size.width * 0.75f, size.height * 0.52f,
                            size.width * 0.68f, size.height * 0.55f,
                            size.width * 0.62f, size.height * 0.53f
                        )
                        lineTo(size.width * 0.55f, size.height * 0.5f)
                        
                        // Bottom diagonal leg
                        moveTo(size.width * 0.55f, size.height * 0.58f)
                        cubicTo(
                            size.width * 0.6f, size.height * 0.7f,
                            size.width * 0.68f, size.height * 0.8f,
                            size.width * 0.75f, size.height * 0.85f
                        )
                    }
                    
                    // Draw with stroke width for visibility
                    drawPath(
                        path = tPath,
                        color = Color(0xFF6A4C93), // Purple
                        style = Stroke(width = 14.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    )
                    
                    drawPath(
                        path = rPath,
                        color = Color(0xFF26A69A), // Teal
                        style = Stroke(width = 14.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    )
                    
                    // Add subtle outline for depth
                    drawPath(
                        path = tPath,
                        color = Color(0xFF4A148C).copy(alpha = 0.3f),
                        style = Stroke(width = 16.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    )
                    drawPath(
                        path = rPath,
                        color = Color(0xFF00796B).copy(alpha = 0.3f),
                        style = Stroke(width = 16.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Tracura Text
            Text(
                text = "Tracura",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle
            Text(
                text = "Project Management System",
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF8E8E93)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Loading Spinner
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val radius = size.minDimension / 2 - 4.dp.toPx()
                    
                    rotate(rotationAngle, center) {
                        for (i in 0 until 8) {
                            val angle = (i * 360f / 8f) * (kotlin.math.PI.toFloat() / 180f)
                            val x = center.x + radius * cos(angle)
                            val y = center.y + radius * sin(angle)
                            val alpha = (i.toFloat() / 8f) * 0.8f + 0.2f
                            drawCircle(
                                color = Color(0xFF8E8E93).copy(alpha = alpha),
                                radius = 3.dp.toPx(),
                                center = Offset(x, y)
                            )
                        }
                    }
                }
            }
        }
    }
}

