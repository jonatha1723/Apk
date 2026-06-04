package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.state.NetBufferState

@Composable
fun BlockModeSelectorCard(
    blockMode: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "MODO DE BLOQUEIO DO FILTRO",
            color = Color.LightGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF434958)),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFF5D657A))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                BlockModeItem(
                    title = "Reter Upload (Bloquear Envio do Celular)",
                    description = "O jogo continua recebendo movimentações dos outros players, mas você não envia suas ações.",
                    selected = blockMode == 0,
                    onClick = { NetBufferState.setBlockMode(0) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                BlockModeItem(
                    title = "Reter Download (Bloquear Recebimento)",
                    description = "Sua localização sobe ao servidor, mas você congela e não recebe os movimentos dos outros jogadores.",
                    selected = blockMode == 1,
                    onClick = { NetBufferState.setBlockMode(1) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                BlockModeItem(
                    title = "Bloqueio Total (UP & DOWN)",
                    description = "Habilita travamento bidirecional instantâneo.",
                    selected = blockMode == 2,
                    onClick = { NetBufferState.setBlockMode(2) }
                )
            }
        }
    }
}

@Composable
private fun BlockModeItem(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF00E676))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                color = Color.LightGray,
                fontSize = 10.sp
            )
        }
    }
}
