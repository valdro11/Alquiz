package com.alkostream.alquiz.ui.leaderboard

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkostream.alquiz.R
import com.alkostream.alquiz.data.model.LeaderboardEntry
import com.alkostream.alquiz.data.model.LeaderboardScope
import com.alkostream.alquiz.data.model.NicknameError
import com.alkostream.alquiz.data.model.NicknameResult
import com.alkostream.alquiz.ui.theme.*

@StringRes
private fun NicknameError.messageRes(): Int = when (this) {
    NicknameError.TOO_SHORT -> R.string.nickname_error_too_short
    NicknameError.TOO_LONG -> R.string.nickname_error_too_long
    NicknameError.INVALID_CHARS -> R.string.nickname_error_invalid_chars
    NicknameError.NOT_ALLOWED -> R.string.nickname_error_not_allowed
}

@Composable
fun LeaderboardScreen(
    onBack: () -> Unit,
    vm: LeaderboardViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgDeep)))
            .systemBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {

            // ---- Koka ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.leaderboard_back),
                        tint = TextPrimary
                    )
                }
                Text(
                    "🏆 " + stringResource(R.string.leaderboard_title),
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { editing = true }) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.leaderboard_change_nickname),
                        tint = TextSecondary
                    )
                }
            }

            // ---- Skedat ----
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    BoardChip(
                        label = stringResource(R.string.leaderboard_all),
                        selected = state.board == LeaderboardScope.Overall,
                        onClick = { vm.select(LeaderboardScope.Overall) }
                    )
                }
                items(state.categories, key = { it.id }) { c ->
                    BoardChip(
                        label = "${c.emoji} ${c.title}",
                        selected = state.board == LeaderboardScope.Category(c.id),
                        onClick = { vm.select(LeaderboardScope.Category(c.id)) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // ---- Njoftimi offline ----
            if (state.result?.fromCache == true) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .background(GoldXp.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CloudOff, null, tint = GoldXp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.leaderboard_offline), color = GoldXp, fontSize = 13.sp)
                }
            }

            // ---- Përmbajtja ----
            val result = state.result
            Box(Modifier.weight(1f)) {
                when {
                    result == null -> CircularProgressIndicator(
                        color = NeonPurple,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    result.error && result.entries.isEmpty() -> CenteredMessage(R.string.leaderboard_error)
                    result.entries.isEmpty() -> CenteredMessage(R.string.leaderboard_empty)
                    else -> LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(result.entries, key = { it.uid }) { PlayerRow(it) }
                    }
                }
            }

            // ---- Rreshti im, nëse nuk jam në listë ----
            val showMyRow = result != null && result.entries.none { it.isMe }
            if (showMyRow) {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    when {
                        state.myRank != null -> PlayerRow(
                            LeaderboardEntry(
                                rank = state.myRank!!,
                                uid = "me",
                                nickname = state.myNickname,
                                xp = state.myXp,
                                isMe = true
                            )
                        )
                        state.myXp <= 0 -> Text(
                            stringResource(R.string.leaderboard_play_hint),
                            color = TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (editing) {
        NicknameDialog(
            initial = state.myNickname,
            onDismiss = { editing = false },
            onSave = { raw, onError ->
                vm.saveNickname(raw) { r ->
                    when (r) {
                        is NicknameResult.Saved -> editing = false
                        is NicknameResult.Invalid -> onError(r.error)
                    }
                }
            }
        )
    }
}

@Composable
private fun BoardChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = FontWeight.Bold) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = BgCard,
            labelColor = TextSecondary,
            selectedContainerColor = NeonPurple.copy(alpha = 0.35f),
            selectedLabelColor = TextPrimary
        )
    )
}

@Composable
private fun CenteredMessage(@StringRes res: Int) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            stringResource(res),
            color = TextSecondary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(32.dp)
        )
    }
}

@Composable
private fun PlayerRow(entry: LeaderboardEntry) {
    val medal = when (entry.rank) {
        1 -> "🥇"
        2 -> "🥈"
        3 -> "🥉"
        else -> null
    }
    val shape = RoundedCornerShape(16.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (entry.isMe) GoldXp.copy(alpha = 0.12f) else BgCard
        ),
        border = if (entry.isMe) BorderStroke(1.5.dp, GoldXp) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
                if (medal != null) {
                    Text(medal, fontSize = 24.sp)
                } else {
                    Text(
                        "${entry.rank}",
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
            val name = if (entry.isMe) {
                "${entry.nickname} (${stringResource(R.string.leaderboard_you)})"
            } else entry.nickname
            Text(
                name,
                color = TextPrimary,
                fontWeight = if (entry.isMe) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.leaderboard_xp, entry.xp),
                color = GoldXp,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun NicknameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (raw: String, onError: (NicknameError) -> Unit) -> Unit
) {
    var input by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<NicknameError?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        titleContentColor = TextPrimary,
        title = { Text(stringResource(R.string.leaderboard_change_nickname)) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(24); error = null },
                singleLine = true,
                label = { Text(stringResource(R.string.nickname_hint)) },
                isError = error != null,
                supportingText = { error?.let { Text(stringResource(it.messageRes())) } },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = NeonPurple,
                    unfocusedBorderColor = TextSecondary,
                    focusedLabelColor = NeonPurple,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = NeonPurple,
                    errorBorderColor = WrongRed,
                    errorLabelColor = WrongRed,
                    errorSupportingTextColor = WrongRed,
                    errorTextColor = TextPrimary
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(input) { error = it } }) {
                Text(stringResource(R.string.leaderboard_save), color = NeonPurple)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.leaderboard_cancel), color = TextSecondary)
            }
        }
    )
}