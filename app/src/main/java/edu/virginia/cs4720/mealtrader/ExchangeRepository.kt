package edu.virginia.cs4720.mealtrader

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await

enum class ExchangeStatus {
    PENDING, ACCEPTED, DENIED, CANCELLED;

    /** The string stored in Firestore, e.g. "pending". */
    val value: String get() = name.lowercase()
}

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

object ExchangeRepository {
    private val exchanges = Firebase.firestore.collection("exchanges")

    suspend fun requestMeal(
        myUid: String,
        donorUid: String,
        note: String
    ) {
        require(myUid != donorUid) { "You can't request a meal from yourself" }

        val alreadyPending = exchanges
            .whereArrayContains("participants", myUid)
            .get()
            .await()
            .toObjects(MealExchange::class.java)
            .any {
                it.requesterId == myUid &&
                        it.donorId == donorUid &&
                        it.status == ExchangeStatus.PENDING.value
            }
        if (alreadyPending) {
            throw IllegalStateException("You already have a pending request with this user")
        }

        exchanges.add(
            mapOf(
                "requesterId" to myUid,
                "donorId" to donorUid,
                "participants" to listOf(myUid, donorUid).sorted(),
                "status" to ExchangeStatus.PENDING.value,
                "note" to note.trim(),
                "createdAt" to System.currentTimeMillis(),
                "respondedAt" to null
            )
        ).await()
    }

    suspend fun respond(
        exchangeId: String,
        accept: Boolean
    ) {
        val newStatus = if (accept) ExchangeStatus.ACCEPTED else ExchangeStatus.DENIED
        updatePendingStatus(exchangeId, newStatus) { exchange, myUid ->
            exchange.donorId == myUid
        }
    }

    suspend fun cancel(
        exchangeId: String
    ) {
        updatePendingStatus(exchangeId, ExchangeStatus.CANCELLED) { exchange, myUid ->
            exchange.requesterId == myUid
        }
    }

    private suspend fun updatePendingStatus(
        exchangeId: String,
        newStatus: ExchangeStatus,
        isAllowed: (MealExchange, String) -> Boolean
    ) {
        val myUid = Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("No authenticated user found")
        val ref = exchanges.document(exchangeId)

        Firebase.firestore.runTransaction { tx ->
            val exchange = tx.get(ref).toObject(MealExchange::class.java)
                ?: throw IllegalStateException("Exchange not found")
            if (!isAllowed(exchange, myUid)) {
                throw IllegalStateException("You can't change this request")
            }
            if (exchange.status != ExchangeStatus.PENDING.value) {
                throw IllegalStateException("This request was already ${exchange.status}")
            }
            tx.update(
                ref,
                mapOf(
                    "status" to newStatus.value,
                    "respondedAt" to System.currentTimeMillis()
                )
            )
        }.await()
    }

    fun listenToMyExchanges(
        myUid: String,
        onChange: (List<MealExchange>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        // Sorted client-side (like UsersViewModel) so no composite index is needed.
        exchanges.whereArrayContains("participants", myUid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    onChange(
                        snap.toObjects(MealExchange::class.java)
                            .sortedByDescending { it.createdAt }
                    )
                }
            }
}