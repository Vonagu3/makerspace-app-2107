package org.makerspace.student

// MS-02. Замени коды понятными подписями. Как поступить с новым кодом?
fun statusText(status: String): String {
    return when (status) {
        "queued" -> "В очереди"
        "printing" -> "Печатается"
        "completed" -> "Нужна проверка"
        "cancelled" -> "Отменена"
        "review" -> "Нужно решение"
        else -> "Неизвестный статус"
    }
}
