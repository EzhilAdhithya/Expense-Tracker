package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetracker.ui.IconTile
import com.example.expensetracker.ui.PrimaryButton
import com.example.expensetracker.ui.pal

@Composable
fun OnboardingScreen(start: () -> Unit, haveAccount: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(Modifier.padding(top = 56.dp).size(300.dp, 230.dp)) {
            Box(Modifier.offset(8.dp, 80.dp)) { IconTile("edu", 96) }
            Box(Modifier.offset(112.dp, 4.dp)) { IconTile("food", 84) }
            Box(Modifier.offset(196.dp, 86.dp)) { IconTile("trip", 100) }
            Box(Modifier.offset(92.dp, 132.dp)) { IconTile("pocket", 76) }
            Box(Modifier.offset(200.dp, 6.dp)) { IconTile("goal", 68) }
        }
        Text("Know where every rupee goes", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = pal.ink, textAlign = TextAlign.Center, lineHeight = 36.sp)
        Text("Track spending, plan trips and goals, and see what is safe to spend each day.", fontSize = 15.sp, color = pal.sub, textAlign = TextAlign.Center)
        Box(Modifier.weight(1f)) {}
        PrimaryButton("Get started", onClick = start)
        Text("I already have an account", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = pal.teal,
            modifier = Modifier.clickable(onClick = haveAccount).padding(10.dp))
    }
}
