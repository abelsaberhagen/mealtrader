package edu.virginia.cs4720.mealtrader

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RecentChat(val user: AppUser, val preview: ChatPreview)

data class HomeUiState(
    val firstName: String = "",
    val donors: List<AppUser> = emptyList(),
    val recentChats: List<RecentChat> = emptyList(),
    val isLoading: Boolean = true
)

class HomeViewModel : ViewModel() {
    val myUid: String = AuthRepository.currentUser.value?.uid ?: ""

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    private var users: List<AppUser>? = null
    private var previews: Map<String, ChatPreview> = emptyMap()

    private val meRegistration: ListenerRegistration = UserRepository.listenToUser(
        uid = myUid,
        onChange = { me -> _uiState.update { it.copy(firstName = me?.firstName ?: "") } },
        onError = { }
    )

    private val usersRegistration: ListenerRegistration = UserRepository.listenToOtherUsers(
        myUid = myUid,
        onChange = { list ->
            users = list
            publish()
        },
        onError = { _uiState.update { it.copy(isLoading = false) } }
    )

    private val chatsRegistration: ListenerRegistration = ChatRepository.listenToMyChats(
        myUid = myUid,
        onChange = { map ->
            previews = map
            publish()
        },
        onError = { }
    )

    private fun publish() {
        val all = users ?: return
        val donors = all.filter { it.availableToDonate }
            .sortedBy { it.displayName.lowercase() }
            .take(5)
        val recent = all.mapNotNull { user ->
            previews[user.uid]
                ?.takeIf { it.lastMessage.isNotEmpty() }
                ?.let { RecentChat(user, it) }
        }
            .sortedByDescending { it.preview.updatedAt }
            .take(5)
        _uiState.update { it.copy(donors = donors, recentChats = recent, isLoading = false) }
    }

    override fun onCleared() {
        meRegistration.remove()
        usersRegistration.remove()
        chatsRegistration.remove()
    }
}

@Composable
fun HomeScreen(onOpenChat: (AppUser) -> Unit, vm: HomeViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                if (state.firstName.isNotBlank()) "Hi, ${state.firstName}" else "Welcome",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Find a swipe or help someone out",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }

        item { SectionTitle("Available to donate now") }
        if (state.donors.isEmpty()) {
            item { EmptyText("No one is offering swipes right now") }
        } else {
            items(state.donors, key = { "donor_${it.uid}" }) { user ->
                HomeRow(
                    title = user.displayName,
                    subtitle = listOf(user.year, user.computingId).filter { it.isNotBlank() }.joinToString(" · "),
                    onClick = { onOpenChat(user) }
                )
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            SectionTitle("Recent chats")
        }
        if (state.recentChats.isEmpty()) {
            item { EmptyText("No chats yet. Find someone in Browse.") }
        } else {
            items(state.recentChats, key = { "chat_${it.user.uid}" }) { chat ->
                val prefix = if (chat.preview.lastSenderId == vm.myUid) "You: " else ""
                HomeRow(
                    title = chat.user.displayName,
                    subtitle = prefix + chat.preview.lastMessage,
                    trailing = formatPreviewTime(chat.preview.updatedAt),
                    onClick = { onOpenChat(chat.user) }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun EmptyText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun HomeRow(title: String, subtitle: String, trailing: String = "", onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    trailing,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
