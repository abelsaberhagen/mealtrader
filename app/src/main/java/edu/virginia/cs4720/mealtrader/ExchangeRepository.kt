package edu.virginia.cs4720.mealtrader

import com.google.firebase.firestore.DocumentId

enum class ExchangeStatus { PENDING, ACCEPTED, DENIED, CANCELLED }

data class MealExchange(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val donorId: String = "",
    val participants: List<String> = emptyList(),
    val status: String = "pending",
    val note: String = "",
    val createdAt: Long = 0L,
    val respondedAt: Long? = null
)