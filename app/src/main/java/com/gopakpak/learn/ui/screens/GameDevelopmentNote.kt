package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.ui.theme.LocalGplColors

@Composable
fun GameDevelopmentNote(
    modifier: Modifier = Modifier
) {
    val colors = LocalGplColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceAlt,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    text = "Pelestarian Bahasa & Budaya Pakpak",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
            }

            Text(
                text = "Setiap tahap dirancang untuk mengenalkan kosakata, seni, dan kearifan lokal Pakpak secara ringkas. Selesaikan tiap level dengan teliti untuk meraih bintang tertinggi.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 26.dp)
            )

            Text(
                text = "Njuah-njuah • Salam GO PAKPAK LEARN!",
                style = MaterialTheme.typography.labelMedium,
                color = colors.brandAccent,
                modifier = Modifier.padding(start = 26.dp)
            )
        }
    }
}

