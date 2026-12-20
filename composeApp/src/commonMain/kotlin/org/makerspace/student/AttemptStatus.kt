package org.makerspace.student

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// MS-05. Исход одного запуска. Его подписи отличаются от статусов заявки.
@Composable
internal fun AttemptStatus(attempt: Attempt) {
    Text("MS-05 · Статус запуска")
}
