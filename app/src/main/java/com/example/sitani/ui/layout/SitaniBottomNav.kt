package com.example.sitani.ui.layout

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.R

data class NavItem(
    val route: String,
    val label: String,
    val title: String,
    @DrawableRes val icon: Int
)

val defaultNavItems = listOf(
    NavItem("dasbor", "Dasbor", "Dasbor", R.drawable.ic_tab_dasbor),
    NavItem("panen", "Penjualan", "Penjualan Hasil Panen", R.drawable.ic_tab_penjualan),
    NavItem("lahan", "Perawatan", "Perawatan Lahan", R.drawable.ic_tab_perawatan),
    NavItem("kepentingan", "Kepentingan\nUmum", "Kepentingan Umum", R.drawable.ic_tab_kepentingan),
    NavItem("pupuk", "Pupuk", "Pupuk", R.drawable.ic_tab_pupuk)
)

val defaultTabRoutes = mapOf(
    "panen" to setOf("panen", "panen/form", "panen/form/{id}"),
    "lahan" to setOf("lahan", "lahan/form", "lahan/form/{id}"),
    "kepentingan" to setOf(
        "kepentingan",
        "kepentingan/form",
        "kepentingan/form/{id}"
    ),
    "pupuk" to setOf(
        "pupuk",
        "pupuk/masuk/form",
        "pupuk/masuk/form/{id}",
        "pupuk/terpakai/form",
        "pupuk/terpakai/form/{id}"
    )
)

@Composable
fun SitaniBottomNav(
    currentRoute: String?,
    onNavigateToTab: (String) -> Unit,
    modifier: Modifier = Modifier,
    navItems: List<NavItem> = defaultNavItems,
    tabRoutes: Map<String, Set<String>> = defaultTabRoutes
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = Color(0xFFE3E9E5), thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                navItems.forEach { item ->
                    val isSelected = currentRoute == item.route ||
                        (currentRoute != null && currentRoute in tabRoutes[item.route].orEmpty())

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onNavigateToTab(item.route) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(60.dp)
                                .height(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) Color(0xFFE4F1E8) else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(item.icon),
                                contentDescription = item.label.replace("\n", " "),
                                tint = if (isSelected) Color(0xFF2D7A4F) else Color(0xFF5B6659),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color(0xFF2D7A4F) else Color(0xFF5B6659),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
