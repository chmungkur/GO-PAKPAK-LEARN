package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.ui.theme.LocalGplColors

@Composable
fun GameDevelopmentNote(
    modifier: Modifier = Modifier
) {
    val colors = LocalGplColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier.size(18.dp)
            )

            Text(
                text = "Informasi Pengembangan",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary
            )
        }

        Text(
            text = "Game ini masih dalam tahap pengembangan. Kami terus berupaya menyempurnakan fitur, menambahkan konten, dan memperbaiki kekurangan agar pengalaman belajar menjadi lebih baik.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 26.dp)
        )

        Text(
            text = "Terima kasih, salam GO PAKPAK LEARN!",
            style = MaterialTheme.typography.labelMedium,
            color = colors.navy,
            modifier = Modifier.padding(start = 26.dp)
        )
    }
}
