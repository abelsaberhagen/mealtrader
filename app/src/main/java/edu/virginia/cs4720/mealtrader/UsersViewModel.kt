package edu.virginia.cs4720.mealtrader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val QUERY_KEY = "users_query"

data class UsersUiState(
    val users: List<AppUser> = emptyList(),
    val previews: Map<String, ChatPreview> = emptyMap(),
    val friendIds: Set<String> = emptySet(),
    val availableOnly: Boolean = false,
    val query: String = "",
    val isLoading: Boolean = true,
    val error: String? = null,
    val message: String? = null
)

class UsersViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {
    val myUid: String = AuthRepository.currentUser.value?.uid ?: ""

    private val _uiState = MutableStateFlow(
        UsersUiState(query = savedStateHandle[QUERY_KEY] ?: "")
    )
    val uiState = _uiState.asStateFlow()

    private var rawUsers: List<AppUser>? = null
    private var previews: Map<String, ChatPreview> = emptyMap()
    private var settings: AppSettings = AppSettings()

    private val usersRegistration: ListenerRegistration =
        UserRepository.listenToOtherUsers(
            myUid = myUid,
            onChange = { list ->
                rawUsers = list
                publish()
            },
            onError = {
                _uiState.update { it.copy(isLoading = false, error = "Couldn't load users") }
            }
        )

    private val chatsRegistration: ListenerRegistration =
        ChatRepository.listenToMyChats(
            myUid = myUid,
            onChange = { map ->
                previews = map
                publish()
            },
            onError = { }
        )

    private val friendsRegistration: ListenerRegistration =
        UserRepository.listenToFriendIds(
            myUid = myUid,
            onChange = { ids -> _uiState.update { it.copy(friendIds = ids) } },
            onError = { }
        )

    init {
        viewModelScope.launch {
            SettingsRepository(application).settings.collect {
                settings = it
                publish()
            }
        }
    }

    fun onQueryChange(value: String) {
        savedStateHandle[QUERY_KEY] = value
        _uiState.update { it.copy(query = value) }
        publish()
    }

    fun addFriend(user: AppUser) {
        viewModelScope.launch {
            try {
                UserRepository.addFriend(user.uid)
                _uiState.update { it.copy(message = "Added ${user.displayName} as a friend") }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Couldn't add friend. Try again.") }
            }
        }
    }

    fun requestMeal(user: AppUser, note: String = "") {
        viewModelScope.launch {
            try {
                ExchangeRepository.requestMeal(myUid, user.uid, note)
                _uiState.update { it.copy(message = "Requested a meal from ${user.displayName}") }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = e.message ?: "Couldn't send request. Try again.") }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun publish() {
        val users = rawUsers ?: return
        val query = _uiState.value.query.trim()
        val available = if (settings.availableOnly) users.filter { it.availableToDonate } else users
        val matched = if (query.isEmpty()) available else available.filter {
            it.displayName.contains(query, ignoreCase = true) ||
                    it.computingId.contains(query, ignoreCase = true)
        }
        val sorted = when (settings.sortMode) {
            SortMode.RECENT -> matched.sortedWith(
                compareByDescending<AppUser> { previews[it.uid]?.updatedAt ?: 0L }
                    .thenBy { it.displayName.lowercase() }
            )
            SortMode.NAME -> matched.sortedBy { it.displayName.lowercase() }
        }
        _uiState.update {
            it.copy(
                users = sorted,
                previews = previews,
                availableOnly = settings.availableOnly,
                isLoading = false,
                error = null
            )
        }
    }

    override fun onCleared() {
        usersRegistration.remove()
        chatsRegistration.remove()
        friendsRegistration.remove()
    }
}