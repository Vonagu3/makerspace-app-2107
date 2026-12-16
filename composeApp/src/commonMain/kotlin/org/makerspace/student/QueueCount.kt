package org.makerspace.student

// MS-03. Сейчас считаются все заявки. Оставь только заявки в очереди.
fun queueCount(requests: List<Request>): Int {
    return requests.size
}
