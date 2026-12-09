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
    val received: List<ExchangeItem> = emptyList(),
    val sent: List<ExchangeItem> = emptyList(),
    val users: List<AppUser> = emptyList(),
    val friendIds: Set<String> = emptySet(),
    val pendingDonorIds: Set<String> = emptySet(),
    val requestingIds: Set<String> = emptySet(),
    val busyIds: Set<String> = emptySet(),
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
    private var friendIds: Set<String>? = null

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

    private val friendsRegistration: ListenerRegistration =
        UserRepository.listenToFriendIds(
            myUid = myUid,
            onChange = { ids ->
                friendIds = ids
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
        val friends = friendIds ?: return

        val items = list.map { exchange ->
            val otherUid = if (exchange.requesterId == myUid) exchange.donorId else exchange.requesterId
            ExchangeItem(exchange, users[otherUid])
        }
        val pending = ExchangeStatus.PENDING.value

        _uiState.update {
            it.copy(
                received = items
                    .filter { item -> item.exchange.donorId == myUid }
                    .sortedBy { item -> item.exchange.status != pending },
                sent = items.filter { item -> item.exchange.requesterId == myUid },
                users = users.values.sortedBy { user -> user.displayName.lowercase() },
                friendIds = friends,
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
        friendsRegistration.remove()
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