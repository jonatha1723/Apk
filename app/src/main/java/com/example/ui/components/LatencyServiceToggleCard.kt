package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LatencyServiceToggleCard(
    isServiceActive: Boolean,
    onToggleFilter: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF434958)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF5D657A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Filtro de Latência",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Simula latência e variação de pacotes rede",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = isServiceActive,
                onToggleFilter,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF00E676),
                    checkedTrackColor = Color(0xFF1E4C38),
                    uncheckedThumbColor = Color.LightGray,
                    uncheckedTrackColor = Color(0xFF323645)
                )
            )
        }
    }
}

// Inline compatibility wrapper
@Composable
private fun Switch(
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    colors: SwitchColors
) {
    Switch(
        checked = checked,
        onCheckedChange = { onToggle(it) },
        colors = colors
    )
}
