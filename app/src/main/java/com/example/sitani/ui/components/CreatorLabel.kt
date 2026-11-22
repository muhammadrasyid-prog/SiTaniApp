package com.example.sitani.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.TextSecondary

@Composable
fun CreatorLabel(name: String?, modifier: Modifier = Modifier) {
    Text(
        text = "Dicatat oleh: ${name?.ifBlank { "-" } ?: "-"}",
        fontSize = 12.sp,
        color = TextSecondary,
        modifier = modifier
    )
}
