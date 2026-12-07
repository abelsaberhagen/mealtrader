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
            } catch (e: Exception)