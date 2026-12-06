package edu.virginia.cs4720.mealtrader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun FriendsScreen(
    onFriendClick: (AppUser) -> Unit,
    onBack: (() -> Unit)? = null,
    vm: FriendsViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()
    val results = state.nonFriends.filter {
        query.isNotEmpty() && (
                it.displayName.contains(query, ignoreCase = true) ||
                        it.computingId.contains(query, ignoreCase = true)
                )
    }

    fun closeSearch() {
        searchState.clearText()
        showSearch = false
    }

    BackHandler(enabled = showSearch) { closeSearch() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.messageShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            ScreenHeader(if (showSearch) "Add a Friend" else "Friends", onBack)
            Spacer(Modifier.height(16.dp))

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    state.error != null -> Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    showSearch -> when {
                        query.isEmpty() -> Text(
                            "Type a name or computing ID below",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        results.isEmpty() -> Text(
                            "No matching users",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(results, key = { it.uid }) { user ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        FriendInfo(user, Modifier.weight(1f))
                                        Spacer(Modifier.width(12.dp))
                                        FilledTonalButton(onClick = {
                                            vm.addFriend(user)
                                            closeSearch()
                                        }) { Text("Add") }
                                    }
                                }
                            }
                        }
                    }
                    state.friends.isEmpty() -> Text(
                        "No friends yet",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.friends, key = { it.uid }) { friend ->
                            Card(onClick = { onFriendClick(friend) }, modifier = Modifier.fillMaxWidth()) {
                                FriendInfo(friend, Modifier.padding(16.dp))
                            }
                        }
                    }
                }
            }

            Box {
                if (!showSearch) {
                    val dashColor = MaterialTheme.colorScheme.primary
                    Card(
                        onClick = { showSearch = true },
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .drawWithContent {
                                drawContent()
                                val strokeWidth = 2.dp.toPx()
                                val radius = 12.dp.toPx()
                                drawRoundRect(
                                    color = dashColor,
                                    topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                                    cornerRadius = CornerRadius(radius),
                                    style = Stroke(
                                        width = strokeWidth,
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(10.dp.toPx(), 6.dp.toPx())
                                        )
                                    )
                                )
                            }
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "+ Add Friend",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    TextField(
                        state = searchState,
                        label = { Text("Search by name or computing ID") },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        trailingIcon = {
                            TextButton(onClick = { closeSearch() }) { Text("Cancel") }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun FriendInfo(user: AppUser, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            user.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            listOf(user.year, user.computingId)
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (user.availableToDonate) {
            Text(
                "Available to donate",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}