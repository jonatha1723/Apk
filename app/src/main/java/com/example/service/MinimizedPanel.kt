package com.example.service

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MinimizedPanel(
    isChoking: Boolean,
    isServiceActive: Boolean,
    onDrag: (Int, Int) -> Unit,
    onExpand: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(4.dp)
            .size(58.dp)
            .clip(CircleShape)
            .background(if (isChoking) Color(0xFFFF9100) else Color(0xEB252936))
            .border(2.dp, if (isChoking) Color.White else Color(0xFF5D657A), CircleShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown()
                        var dragDistance = 0f
                        var isClick = true
                        val pointerId = down.id

                        while (true) {
                            val event = awaitPointerEvent()
                            val anyActive = event.changes.any { it.pressed }
                            if (!anyActive) break

                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change != null) {
                                val dx = change.position.x - change.previousPosition.x
                                val dy = change.position.y - change.previousPosition.y
                                if (kotlin.math.abs(dx) > 0.1f || kotlin.math.abs(dy) > 0.1f) {
                                    onDrag(dx.toInt(), dy.toInt())
                                    dragDistance += kotlin.math.sqrt(dx * dx + dy * dy)
                                    if (dragDistance > 12f) {
                                        isClick = false
                                    }
                                }
                                change.consume()
                            }
                        }
                        if (isClick) {
                            onExpand()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "NB",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isServiceActive) Color(0xFF00E676) else Color(0xFFFF5252))
            )
        }
    }
}
