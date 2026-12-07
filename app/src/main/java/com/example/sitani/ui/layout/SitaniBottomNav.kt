package com.example.sitani.ui.layout

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.sitani.ui.theme.BorderDefault
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.SuccessBg
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextSecondary

data class NavItem(
    val route: String,
    val label: String,
    val title: String,
    @DrawableRes val icon: Int
)

val defaultNavItems = listOf(
    NavItem("dasbor", "Dasbor", "Dasbor", R.drawable.ic_tab_dasbor),
    NavItem("panen", "Panen", "Penjualan Hasil Panen", R.drawable.ic_tab_penjualan),
    NavItem("lahan", "Lahan", "Perawatan Lahan", R.drawable.ic_tab_perawatan),
    NavItem("pupuk", "Pupuk", "Pupuk", R.drawable.ic_tab_pupuk),
    NavItem("kepentingan", "Menu", "Kepentingan Umum", R.drawable.ic_tab_kepentingan)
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
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val isSelected = currentRoute == item.route ||
                        (currentRoute != null && currentRoute in tabRoutes[item.route].orEmpty())

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color(0xFFE4F1E8) else Color.Transparent)
                            .clickable { onNavigateToTab(item.route) }
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(item.icon),
                                contentDescription = item.label,
                                tint = if (isSelected) Color(0xFF2D7A4F) else Color(0xFF5B6659),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFF2D7A4F) else Color(0xFF5B6659),
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}