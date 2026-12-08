package com.example.sitani.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.sp
import com.example.sitani.R
import com.example.sitani.data.Profile

@Composable
fun SitaniHeaderBar(
    title: String,
    profile: Profile?,
    modifier: Modifier = Modifier.statusBarsPadding(),
    titleColor: Color = Color(0xFF14231A),
    subtitle: String? = null,
    subtitleColor: Color = Color(0xFFA9BFB0),
    avatarBgColor: Color = Color(0xFF2D7A4F),
    avatarTextColor: Color = Color(0xFFF5F3EA),
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val initials = remember(profile?.nama) {
        val n = profile?.nama?.trim().orEmpty()
        if (n.isBlank()) "UT"
        else n.split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .map { it.first().uppercaseChar() }.joinToString("").ifBlank { "UT" }
    }

    var showProfileMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF2D7A4F),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sitani_leaf),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor,
                        lineHeight = 18.sp
                    )
                }
                Text(
                    text = title,
                    fontSize = if (subtitle != null) 20.sp else 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    lineHeight = if (subtitle != null) 26.sp else 34.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box {
            Surface(
                shape = CircleShape,
                color = avatarBgColor,
                modifier = Modifier
                    .size(44.dp)
                    .clickable { showProfileMenu = true }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initials,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = avatarTextColor,
                        lineHeight = 20.sp
                    )
                }
            }

            ProfileMenuDropdown(
                expanded = showProfileMenu,
                onDismissRequest = { showProfileMenu = false },
                profile = profile,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToSettings = onNavigateToSettings,
                onNavigateToExport = onNavigateToExport,
                onNavigateToUserManagement = onNavigateToUserManagement,
                onLogout = onLogout
            )
        }
    }
}
