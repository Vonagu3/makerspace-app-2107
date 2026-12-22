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

// MS-01. Номер заявки и подпись детали. Используй partLabel.
@Composable
internal fun RequestHeader(request: Request) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("№ ${request.id}", fontWeight = FontWeight.Bold)
        Text(partLabel(request))
    }
}
