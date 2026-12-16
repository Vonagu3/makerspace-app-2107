package org.makerspace.student

data class Request(val id: Int, val partName: String, val quantity: Int, val status: String)
data class Attempt(val requestId: Int, val printer: String, val jobId: String, val status: String)

data class QueueData(
    val requests: List<Request>,
    val attempts: List<Attempt>,
    val source: String
)
