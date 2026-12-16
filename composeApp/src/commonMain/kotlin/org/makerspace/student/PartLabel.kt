package org.makerspace.student

// MS-01. Покажи ещё и количество. Проверь заказы 27 и 29.
fun partLabel(request: Request): String {
    return request.partName + " · " +  "${request.quantity} шт."
}
