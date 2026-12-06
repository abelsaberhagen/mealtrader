package edu.virginia.cs4720.mealtrader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExchangeItem(
    val exchange: MealExchange,
    val otherUser: AppUser?
) {
    val otherName: String get() = otherUser?.displayName ?: "Unknown user"
}

data class ExchangesUiState(
    val received: List<ExchangeItem> = emptyList(),  // I'm the donor; pending ones first
    val sent: List<ExchangeItem> = emptyList(),      // I'm the requester; newest first
    val users: List<AppUser> = emptyList(),          // everyone I could request from, by name
    val pendingDonorIds: Set<String> = emptySet(),   // people I already have a pending request with
    val requestingIds: Set<String> = emptySet(),     // users with a request being sent
    val busyIds: Set<String> = emptySet(),           // exchanges with an action in flight
    val isLoading: Boolean = true,
    val error: String? = null,
    val message: String? = null
)

class ExchangesViewModel : ViewModel() {
    val myUid: String = AuthRepository.currentUser.value?.uid ?: ""

    private val _uiState = MutableStateFlow(ExchangesUiState())
    val uiState = _uiState.asStateFlow()

    private var exchanges: List<MealExchange>? = null
    private var usersById: Map<String, AppUser>? = null

    private val exchangesRegistration: ListenerRegistration =
        ExchangeRepository.listenToMyExchanges(
            myUid = myUid,
            onChange = { list ->
                exchanges = list
                publish()
            },
            onError = { setError() }
        )

    private val usersRegistration: ListenerRegistration =
        UserRepository.listenToOtherUsers(
            myUid = myUid,
            onChange = { list ->
                usersById = list.associateBy { it.uid }
                publish()
            },
            onError = { setError() }
        )

    fun accept(exchangeId: String) = runAction(exchangeId, "Request accepted") {
        ExchangeRepository.respond(exchangeId, accept = true)
    }

    fun deny(exchangeId: String) = runAction(exchangeId, "Request declined") {
        ExchangeRepository.respond(exchangeId, accept = false)
    }

    fun cancel(exchangeId: String) = runAction(exchangeId, "Request cancelled") {
        ExchangeRepository.cancel(exchangeId)
    }

    fun requestMeal(user: AppUser, note: String = "") {
        if (user.uid in _uiState.value.requestingIds) return
        _uiState.update { it.copy(requestingIds = it.requestingIds + user.uid) }
        viewModelScope.launch {
            val message = try {
                ExchangeRepository.requestMeal(myUid, user.uid, note)
                "Requested a meal from ${user.displayName}"
            } catch (e: Exception) {
                friendlyMessage(e)
            }
            _uiState.update { it.copy(requestingIds = it.requestingIds - user.uid, message = message) }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun runAction(exchangeId: String, successMessage: String, action: suspend () -> Unit) {
        if (exchangeId in _uiState.value.busyIds) return
        _uiState.update { it.copy(busyIds = it.busyIds + exchangeId) }
        viewModelScope.launch {
            val message = try {
                action()
                successMessage
            } catch (e: Exception) {
                friendlyMessage(e)
            }
            _uiState.update { it.copy(busyIds = it.busyIds - exchangeId, message = message) }
        }
    }

    private fun publish() {
        val list = exchanges ?: return
        val users = usersById ?: return

        val items = list.map { exchange ->
            val otherUid = if (exchange.requesterId == myUid) exchange.donorId else exchange.requesterId
            ExchangeItem(exchange, users[otherUid])
        }
        val pending = ExchangeStatus.PENDING.value

        _uiState.update {
            it.copy(
                // Items are already newest first; the stable sort keeps that order within each group.
                received = items
                    .filter { item -> item.exchange.donorId == myUid }
                    .sortedBy { item -> item.exchange.status != pending },
                sent = items.filter { item -> item.exchange.requesterId == myUid },
                users = users.values.sortedBy { user -> user.displayName.lowercase() },
                pendingDonorIds = list
                    .filter { e -> e.requesterId == myUid && e.status == pending }
                    .map { e -> e.donorId }
                    .toSet(),
                isLoading = false,
                error = null
            )
        }
    }

    private fun setError() {
        _uiState.update { it.copy(isLoading = false, error = "Couldn't load meal exchanges") }
    }

    override fun onCleared() {
        exchangesRegistration.remove()
        usersRegistration.remove()
    }
}

private fun friendlyMessage(e: Throwable): String {
    var current: Throwable? = e
    while (current != null) {
        if (current is IllegalStateException || current is IllegalArgumentException) {
            current.message?.let { return it }
        }
        current = current.cause
    }
    return "Something went wrong. Try again."
}
