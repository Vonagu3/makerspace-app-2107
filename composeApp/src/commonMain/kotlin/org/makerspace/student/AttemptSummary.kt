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

// MS-03. Длина списка или сообщение, если список пуст.
@Composable
internal fun AttemptSummary(attempts: List<Attempt>) {
    Text("MS-03 · Число запусков")
}
