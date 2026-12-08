package com.burhan.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burhan.app.data.repository.QuranRepository
import com.burhan.app.ui.theme.BurhanDimens
import kotlinx.coroutines.launch

@Composable
fun KhatmaScreen(
    userId: String,
    repository: QuranRepository
) {
    val deepNavy = Color(0xFF0A0E27)
    val ivory = Color(0xFFFDFBF7)
    val softGold = Color(0xFFD4AF37)

    val planFlow = remember(userId) { repository.getKhatmaPlan(userId) }
    val plan by planFlow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ivory)
            .padding(16.dp)
    ) {
        Text("خطة ختمة القرآن", color = softGold, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))

        plan?.let { currentPlan ->
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("خطة حالية", color = softGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2A4F))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("النوع: ${currentPlan.planType}", color = softGold, fontSize = 16.sp)
                        Text("صفحات في اليوم: ${currentPlan.pagesPerDay}", color = softGold, fontSize = 16.sp)
                        Text("الصفحات المكتملة: ${currentPlan.completedPages} / 604", color = ivory, fontSize = 14.sp)
                        Text("تاريخ البداية: ${formatDate(currentPlan.startDate)}", color = ivory, fontSize = 14.sp)
                    }
                }
                Button(
                    onClick = {
                        scope.launch { repository.saveKhatmaPlan(currentPlan.copy(completedPages = currentPlan.completedPages + 1)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = softGold, contentColor = deepNavy)
                ) {
                    Text("أكملت اليوم", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }.also {
            if (plan == null) {
                Text("لا توجد خطة ختمة نشطة", color = Color.Gray, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("بدء خطة جديدة", color = softGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        // خطة 30 يوم
        Button(
            onClick = {
                scope.launch {
                    val plan = com.burhan.app.data.local.quran.UserKhatmaPlanEntity(
                        userId = userId,
                        planType = "30 يوم",
                        pagesPerDay = 20,
                        completedPages = 0,
                        startDate = System.currentTimeMillis()
                    )
                    repository.saveKhatmaPlan(plan)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2A4F))
        ) {
            Text("خطة 30 يوم (20 صفحة/يوم)", fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        // خطة 60 يوم
        Button(
            onClick = {
                scope.launch {
                    val plan = com.burhan.app.data.local.quran.UserKhatmaPlanEntity(
                        userId = userId,
                        planType = "60 يوم",
                        pagesPerDay = 10,
                        completedPages = 0,
                        startDate = System.currentTimeMillis()
                    )
                    repository.saveKhatmaPlan(plan)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2A4F))
        ) {
            Text("خطة 60 يوم (10 صفحات/يوم)", fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        // خطة 90 يوم
        Button(
            onClick = {
                scope.launch {
                    val plan = com.burhan.app.data.local.quran.UserKhatmaPlanEntity(
                        userId = userId,
                        planType = "90 يوم",
                        pagesPerDay = 7,
                        completedPages = 0,
                        startDate = System.currentTimeMillis()
                    )
                    repository.saveKhatmaPlan(plan)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2A4F))
        ) {
            Text("خطة 90 يوم (7 صفحات/يوم)", fontSize = 16.sp)
        }
    }
}

private fun formatDate(timestamp: Long): String {
    return java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.getDefault()).format(java.util.Date(timestamp))
}
