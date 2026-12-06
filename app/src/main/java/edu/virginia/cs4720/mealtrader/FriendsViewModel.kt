package edu.virginia.cs4720.mealtrader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FriendsUiState(
    val friends: List<AppUser> = emptyList(),
    val nonFriends: List<AppUser> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val message: String? = null
)

class FriendsViewModel : ViewModel() {
    val myUid: String = AuthRepository.currentUser.value?.uid ?: ""

    private val _uiState = MutableStateFlow(FriendsUiState())
    val uiState = _uiState.asStateFlow()

    private var friendIds: Set<String>? = null
    private var allUsers: List<AppUser>? = null

    private val friendsRegistration: ListenerRegistration =
        UserRepository.listenToFriendIds(
            myUid = myUid,
            onChange = { ids ->
                friendIds = ids
                publish()
            },
            onError = { setError() }
        )

    private val usersRegistration: ListenerRegistration =
        UserRepository.listenToOtherUsers(
            myUid = myUid,
            onChange = { list ->
                allUsers = list
                publish()
            },
            onError = { setError() }
        )

    private fun publish() {
        val ids = friendIds ?: return
        val users = allUsers ?: return
        val (friends, nonFriends) = users
            .sortedBy { it.displayName.lowercase() }
            .partition { it.uid in ids }
        _uiState.update {
            it.copy(friends = friends, nonFriends = nonFriends, isLoading = false, error = null)
        }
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

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun setError() {
        _uiState.update { it.copy(isLoading = false, error = "Couldn't load friends") }
    }

    override fun onCleared() {
        friendsRegistration.remove()
        usersRegistration.remove()
    }
}