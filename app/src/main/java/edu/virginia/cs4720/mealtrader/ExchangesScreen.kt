package edu.virginia.cs4720.mealtrader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val AcceptGreen = Color(0xFF43A047)
private val DeclineRed = Color(0xFFE53935)
private val AcceptTextLight = Color(0xFF2E7D32)
private val DeclineTextLight = Color(0xFFC62828)
private val AcceptTextDark = Color(0xFF81C784)
private val DeclineTextDark = Color(0xFFEF9A9A)

@Composable
fun ExchangesScreen(
    onUserClick: (AppUser) -> Unit,
    onBack: (() -> Unit)? = null,
    vm: ExchangesViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()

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
            ScreenHeader(if (showSearch) "Make a Request" else "Meal Requests", onBack)
            Spacer(Modifier.height(16.dp))

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    state.error != null -> Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    showSearch -> RequestPicker(
                        users = state.users.filter {
                            query.isEmpty() ||
                                    it.displayName.contains(query, ignoreCase = true) ||
                                    it.computingId.contains(query, ignoreCase = true)
                        },
                        friendIds = state.friendIds,
                        pendingDonorIds = state.pendingDonorIds,
                        requestingIds = state.requestingIds,
                        onRequest = { user ->
                            vm.requestMeal(user)
                            closeSearch()
                        }
                    )
                    else -> RequestLists(
                        state = state,
                        onUserClick = onUserClick,
                        onAccept = vm::accept,
                        onDecline = vm::deny,
                        onCancel = vm::cancel
                    )
                }
            }

            Box {
                if (!showSearch) {
                    MakeRequestCard(
                        enabled = !state.isLoading,
                        onClick = { showSearch = true }
                    )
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
private fun RequestLists(
    state: ExchangesUiState,
    onUserClick: (AppUser) -> Unit,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onCancel: (String) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        section(
            title = "Requested from you",
            emptyText = "No one has requested a meal from you yet",
            items = state.received
        ) { item ->
            ExchangeCard(item, onClick = { item.otherUser?.let(onUserClick) }) {
                if (item.exchange.status == ExchangeStatus.PENDING.value) {
                    val enabled = item.exchange.id !in state.busyIds
                    RespondButton(
                        onClick = { onAccept(item.exchange.id) },
                        enabled = enabled,
                        color = AcceptGreen
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Accept")
                    }
                    Spacer(Modifier.width(8.dp))
                    RespondButton(
                        onClick = { onDecline(item.exchange.id) },
                        enabled = enabled,
                        color = DeclineRed
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Decline")
                    }
                } else {
                    StatusText(item.exchange.status)
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }

        section(
            title = "Your requests",
            emptyText = "You haven't requested any meals yet",
            items = state.sent
        ) { item ->
            ExchangeCard(item, onClick = { item.otherUser?.let(onUserClick) }) {
                if (item.exchange.status == ExchangeStatus.PENDING.value) {
                    Column(horizontalAlignment = Alignment.End) {
                        StatusText(item.exchange.status)
                        TextButton(
                            onClick = { onCancel(item.exchange.id) },
                            enabled = item.exchange.id !in state.busyIds
                        ) { Text("Cancel") }
                    }
                } else {
                    StatusText(item.exchange.status)
                }
            }
        }
    }
}

@Composable
private fun RequestPicker(
    users: List<AppUser>,
    friendIds: Set<String>,
    pendingDonorIds: Set<String>,
    requestingIds: Set<String>,
    onRequest: (AppUser) -> Unit
) {
    if (users.isEmpty()) {
        Text("No matching users", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val (friends, others) = users.partition { it.uid in friendIds }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (friends.isNotEmpty()) {
            item(key = "header_friends") { SectionHeader("Friends") }
            items(friends, key = { it.uid }) { user ->
                RequestPickerRow(user, pendingDonorIds, requestingIds, onRequest)
            }
        }
        if (others.isNotEmpty()) {
            if (friends.isNotEmpty()) {
                item(key = "header_others") {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader("Other users")
                }
            }
            items(others, key = { it.uid }) { user ->
                RequestPickerRow(user, pendingDonorIds, requestingIds, onRequest)
            }
        }
    }
}

@Composable
private fun RequestPickerRow(
    user: AppUser,
    pendingDonorIds: Set<String>,
    requestingIds: Set<String>,
    onRequest: (AppUser) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            UserInfo(user, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            if (user.uid in pendingDonorIds) {
                StatusText(ExchangeStatus.PENDING.value)
            } else {
                FilledTonalButton(
                    onClick = { onRequest(user) },
                    enabled = user.uid !in requestingIds
                ) { Text("Request") }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun MakeRequestCard(enabled: Boolean, onClick: () -> Unit) {
    val dashColor = MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        enabled = enabled,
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
                "+ Make a Request",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun LazyListScope.section(
    title: String,
    emptyText: String,
    items: List<ExchangeItem>,
    row: @Composable (ExchangeItem) -> Unit
) {
    item { SectionHeader(title) }
    if (items.isEmpty()) {
        item {
            Text(
                emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(items, key = { it.exchange.id }) { row(it) }
    }
}

@Composable
private fun ExchangeCard(
    item: ExchangeItem,
    onClick: () -> Unit,
    trailing: @Composable RowScope.() -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val user = item.otherUser
                if (user != null) {
                    UserInfo(user)
                } else {
                    Text(
                        item.otherName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (item.exchange.note.isNotBlank()) {
                    Text(
                        "\"${item.exchange.note}\"",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun UserInfo(user: AppUser, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            user.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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

@Composable
private fun RespondButton(
    onClick: () -> Unit,
    enabled: Boolean,
    color: Color,
    icon: @Composable () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = color,
            contentColor = Color.White
        ),
        content = icon
    )
}

@Composable
private fun StatusText(status: String) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val (label, color) = when (status) {
        ExchangeStatus.ACCEPTED.value -> "Accepted" to (if (isDark) AcceptTextDark else AcceptTextLight)
        ExchangeStatus.DENIED.value -> "Declined" to (if (isDark) DeclineTextDark else DeclineTextLight)
        ExchangeStatus.CANCELLED.value -> "Cancelled" to MaterialTheme.colorScheme.onSurfaceVariant
        else -> "Pending" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = color
    )
}