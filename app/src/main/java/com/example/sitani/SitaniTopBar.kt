package com.example.sitani

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.Profile
import com.example.sitani.ui.theme.*

data class SitaniTopBarConfig(
    val key: String,
    val onBack: (() -> Unit)? = null,
    val actions: (@Composable RowScope.() -> Unit)? = null
)

class SitaniTopBarController {
    var config by mutableStateOf<SitaniTopBarConfig?>(null)
        private set

    fun update(config: SitaniTopBarConfig) {
        this.config = config
    }

    fun clear(key: String) {
        if (config?.key == key) config = null
    }
}

val LocalSitaniTopBarController = compositionLocalOf { SitaniTopBarController() }

@Composable
fun SitaniTopBar(
    title: String = "SITANI",
    profile: Profile? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    onLogout: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {}
) {
    var menuOpen by remember { mutableStateOf(false) }
    val initials = remember(profile?.nama) {
        val name = profile?.nama?.trim().orEmpty()
        if (name.isBlank()) "UT"
        else name.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "UT" }
    }

    Surface(color = BrandDark) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(BrandPrimary, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sitani_leaf),
                            contentDescription = "Logo SITANI",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()
                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BrandPrimary, CircleShape)
                            .clickable { menuOpen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = profile?.nama?.ifBlank { "-" } ?: "-",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = profile?.role?.ifBlank { "-" } ?: "-",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        HorizontalDivider(color = BorderDefault)
                        DropdownMenuItem(
                            text = { Text("Profil Saya") },
                            onClick = { menuOpen = false; onNavigateToProfile() }
                        )
                        DropdownMenuItem(
                            text = { Text("Pengaturan") },
                            onClick = { menuOpen = false; onNavigateToSettings() }
                        )
                        if (profile?.isSuperadmin == true) {
                            DropdownMenuItem(
                                text = { Text("Kelola User") },
                                onClick = { menuOpen = false; onNavigateToUserManagement() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Keluar", color = DangerStrong) },
                            onClick = { menuOpen = false; onLogout() }
                        )
                    }
                }
            }
        }
    }
}
