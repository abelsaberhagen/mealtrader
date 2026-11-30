package edu.virginia.cs4720.mealtrader

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.mealtrader.ui.theme.NavyBackground
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun FriendsScreen(
    onFriendClick: (AppUser) -> Unit,
    onBack: (() -> Unit)? = null,
    vm: FriendsViewModel = viewModel()
) {

    val state by vm.uiState.collectAsStateWithLifecycle()
    var showSearch by remember { mutableStateOf(false) }
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString()
    val results = state.nonFriends.filter {
        query.isNotBlank() && it.computingId.contains(query, ignoreCase = true)
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Friends", onBack)
        Spacer(Modifier.height(16.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.error != null -> Text(state.error!!, color = MaterialTheme.colorScheme.error)
                state.friends.isEmpty() -> Text("No friends yet")
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.friends, key = { it.uid }) { friend ->
                        Card(onClick = { onFriendClick(friend) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    friend.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    listOf(friend.year, friend.computingId)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (friend.availableToDonate) {
                                    Text(
                                        "Available to donate",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Box {
            if(!showSearch) {
                val dashColor = if (isSystemInDarkTheme()) Color.White else NavyBackground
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
            }
            else {
                TextField(
                    state = searchState,
                    label = { Text("Enter Computing ID") },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    trailingIcon = {
                        TextButton(onClick = {
                            searchState.clearText()
                            showSearch = false
                        }) { Text("Cancel") }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}