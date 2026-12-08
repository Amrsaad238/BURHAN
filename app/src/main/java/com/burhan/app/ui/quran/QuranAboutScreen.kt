package com.burhan.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QuranAboutScreen(onBack: () -> Unit) {
    val deepNavy = Color(0xFF0A0E27)
    val ivory = Color(0xFFFDFBF7)
    val softGold = Color(0xFFD4AF37)

    Column(
        modifier = Modifier.fillMaxSize().background(deepNavy).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text("عن تطبيق بُرهان", color = softGold, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text("القرآن الكريم", color = ivory, fontSize = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "تطبيق بُرهان يوفر لك القرآن الكريم بالتلاوة والتفسير، مع مواقيت الصلاة والأذكار، في واجهة عربية سهلة وبسيطة.",
            color = ivory,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "مصادر البيانات:\n• النص القرآني: تنزيل (Tanzil) - CC BY 3.0\n• التفاسير: تفسير ابن كثير\n• الصوتيات: Islamic Network (cdn.islamic.network)\n• مواقيت الصلاة: مكتبة Adhan (Batoul Apps)",
            color = ivory,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "الإصدار 0.4.0\nمرحلة 4 - القرآن الكريم",
            color = softGold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = softGold, contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth(0.5f)
        ) {
            Text("رجوع", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}
