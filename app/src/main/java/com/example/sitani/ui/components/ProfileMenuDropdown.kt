package com.example.sitani.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.Profile

@Composable
fun ProfileMenuDropdown(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    profile: Profile?,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onLogout: () -> Unit = {},
    offset: DpOffset = DpOffset(0.dp, 10.dp)
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        modifier = Modifier
            .width(200.dp)
            .background(Color.White, RoundedCornerShape(24.dp))
    ) {
        // User Name & Role Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = profile?.nama?.ifBlank { "Pengguna" } ?: "Pengguna",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 20.sp
            )
            Text(
                text = when (profile?.role) {
                    "superadmin" -> "Superadmin"
                    "admin" -> "Admin"
                    else -> profile?.role?.ifBlank { "Pengguna" } ?: "Pengguna"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF5B6659),
                lineHeight = 16.sp
            )
        }

        HorizontalDivider(color = Color(0xFFE3E9E5))

        // Menu Option 1: Profil Saya
        DropdownMenuItem(
            text = {
                Text(
                    text = "Profil Saya",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF14231A)
                )
            },
            onClick = {
                onDismissRequest()
                onNavigateToProfile()
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        )

        // Menu Option 2: Sinkronisasi
        DropdownMenuItem(
            text = {
                Text(
                    text = "Sinkronisasi",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF14231A)
                )
            },
            onClick = {
                onDismissRequest()
                onNavigateToSettings()
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        )

        // Menu Option 3: Export Data
        DropdownMenuItem(
            text = {
                Text(
                    text = "Export Data",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF14231A)
                )
            },
            onClick = {
                onDismissRequest()
                onNavigateToExport()
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        )

        // Menu Option 4: Kelola User (Superadmin)
        if (profile?.role == "superadmin") {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Kelola User",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF14231A)
                    )
                },
                onClick = {
                    onDismissRequest()
                    onNavigateToUserManagement()
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        // Menu Option 5: Keluar
        DropdownMenuItem(
            text = {
                Text(
                    text = "Keluar",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFB3261E)
                )
            },
            onClick = {
                onDismissRequest()
                onLogout()
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        )
    }
}
