package com.example.sitani.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.motion.SitaniHapticType
import com.example.sitani.ui.motion.sitaniPressable
import com.example.sitani.ui.theme.SurfaceWhite

@Composable
fun SitaniSummaryCard(
    leftLabel: String,
    leftAmount: String,
    rightLabel: String,
    rightValue: String,
    rightSubtitle: String,
    modifier: Modifier = Modifier,
    leftAmountColor: Color = Color(0xFF2D7A4F)
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
        modifier = modifier
            .fillMaxWidth()
            .sitaniPressable(pressedScale = 0.99f, hapticType = SitaniHapticType.None)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = leftLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF5B6659),
                    lineHeight = 18.sp
                )
                ResponsiveMoneyText(
                    text = leftAmount,
                    maxFontSize = 26.sp,
                    minFontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = leftAmountColor,
                    letterSpacing = (-0.5).sp
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(44.dp)
                    .background(Color(0xFFE3E9E5))
            )

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier.widthIn(max = 152.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = rightLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF5B6659),
                    lineHeight = 18.sp
                )
                Text(
                    text = rightValue,
                    fontSize = if (rightValue.length > 10) 15.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14231A),
                    lineHeight = if (rightValue.length > 10) 20.sp else 26.sp,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = rightSubtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF5B6659),
                    lineHeight = 16.sp
                )
            }
        }
    }
}
