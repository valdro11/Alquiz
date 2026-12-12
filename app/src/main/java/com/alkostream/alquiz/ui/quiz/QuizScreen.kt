package com.alkostream.alquiz.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkostream.alquiz.data.model.LevelResult
import com.alkostream.alquiz.ui.components.XpChip
import com.alkostream.alquiz.ui.components.parseColor
import com.alkostream.alquiz.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.ceil
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.R
import com.alkostream.alquiz.ads.RewardedAdManager
import androidx.compose.ui.res.stringResource

private enum class OptionState { Idle, Correct, Wrong, Dimmed, Hidden }

@Composable
fun QuizScreen(
    onExit: () -> Unit,
    onFinished: (LevelResult) -> Unit,
    vm: QuizViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var showExit by remember { mutableStateOf(false) }

    // Timer-i ndalet kur aplikacioni shkon në prapavijë ose hapet dialogu
    val context = LocalContext.current
    val ads = remember { (context.applicationContext as AlquizApp).rewardedAds }
    var askAd by remember { mutableStateOf(false) }       // dritarja e konfirmimit
    var adShowing by remember { mutableStateOf(false) }   // reklama po shfaqet
    val paused = showExit || askAd || adShowing

// Reklama e radhës ngarkohet paraprakisht, që të jetë gati kur të duhet
    LaunchedEffect(Unit) { ads.preload() }

// Timer-i ndalet kur aplikacioni shkon në prapavijë, hapet dialog ose shfaqet reklama
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pauseTimer() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!paused) vm.resumeTimer() }
    LaunchedEffect(paused) { if (paused) vm.pauseTimer() else vm.resumeTimer() }

    val onFiftyClick: () -> Unit = {
        when {
            state.fiftyUses == 0 -> vm.useFiftyFifty()          // i pari falas
            ads.isReady -> askAd = true                          // reklama gati: pyet përdoruesin
            else -> {                                            // nuk ka reklamë: asgjë nuk jepet
                ads.preload()
                Toast.makeText(
                    context,
                    context.getString(R.string.fifty_ad_unavailable),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    BackHandler { showExit = true }

    LaunchedEffect(state.result) { state.result?.let(onFinished) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgDeep)))
            .systemBarsPadding()
    ) {
        when {
            state.loading -> CircularProgressIndicator(color = NeonPurple, modifier = Modifier.align(Alignment.Center))
            state.error != null -> Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.error!!, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onExit) { Text("Kthehu") }
            }
            else -> QuizContent(
                state = state,
                onClose = { showExit = true },
                onSelect = vm::selectAnswer,
                onFifty = onFiftyClick,
                onNext = vm::next
            )
        }
    }

    if (showExit) {
        AlertDialog(
            onDismissRequest = { showExit = false },
            containerColor = BgCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Dëshiron të dalësh?") },
            text = { Text("Progresi i këtij niveli do të humbasë.") },
            confirmButton = {
                TextButton(onClick = { showExit = false; onExit() }) { Text("Dil", color = WrongRed) }
            },
            dismissButton = {
                TextButton(onClick = { showExit = false }) { Text("Vazhdo lojën", color = ElectricBlue) }
            }
        )
    }
    if (askAd) {
        AlertDialog(
            onDismissRequest = { askAd = false },
            containerColor = BgCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(stringResource(R.string.fifty_ad_title)) },
            text = { Text(stringResource(R.string.fifty_ad_text)) },
            confirmButton = {
                TextButton(onClick = {
                    askAd = false
                    val activity = context.findActivity()
                    if (activity == null) {
                        vm.useFiftyFifty()
                    } else {
                        adShowing = true
                        ads.show(
                            activity = activity,
                            onRewarded = { vm.useFiftyFifty() },
                            onUnavailable = {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.fifty_ad_unavailable),
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (RewardedAdManager.GRANT_WHEN_UNAVAILABLE) vm.useFiftyFifty()
                            },
                            onFinished = { adShowing = false }
                        )
                    }
                }) { Text(stringResource(R.string.fifty_ad_watch), color = ElectricBlue) }
            },
            dismissButton = {
                TextButton(onClick = { askAd = false }) {
                    Text(stringResource(R.string.fifty_ad_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun QuizContent(
    state: QuizUiState,
    onClose: () -> Unit,
    onSelect: (Int) -> Unit,
    onFifty: () -> Unit,
    onNext: () -> Unit
) {
    val accent = parseColor(state.accentHex)
    val seconds = ceil(state.timeLeftMs / 1000f).toInt()
    val lowTime = seconds <= 5 && !state.answered

    val doneFraction = (state.questionNumber - 1 + if (state.answered) 1 else 0) /
            state.totalQuestions.coerceAtLeast(1).toFloat()
    val animatedDone by animateFloatAsState(doneFraction, label = "done")

    val scroll = rememberScrollState()
    LaunchedEffect(state.questionNumber) { scroll.scrollTo(0) }
    LaunchedEffect(state.answered) {
        if (state.answered) {
            delay(300)
            scroll.animateScrollTo(scroll.maxValue)
        }
    }

    Column(Modifier.fillMaxSize()) {

        // ---- Shiriti i sipërm: mbyll, titulli, zemrat, XP ----
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Dil", tint = TextPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text("Niveli ${state.level}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(state.categoryTitle, color = TextSecondary, fontSize = 12.sp)
            }
            Hearts(state.lives)
            Spacer(Modifier.width(10.dp))
            XpChip(state.xp)
            Spacer(Modifier.width(8.dp))
        }

        // ---- Progresi, timer-i dhe 50/50 ----
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                "Pyetja ${state.questionNumber} nga ${state.totalQuestions}",
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { animatedDone },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = BgLocked
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "⏱ ${seconds}s",
                    color = if (lowTime) WrongRed else GoldXp,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                val fiftyEnabled = state.hiddenPositions.isEmpty() && !state.answered
                OutlinedButton(
                    onClick = onFifty,
                    enabled = fiftyEnabled,
                    border = androidx.compose.foundation.BorderStroke(
                        1.5.dp,
                        if (fiftyEnabled) ElectricBlue else BgLocked
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (state.fiftyUses == 0) "50/50" else "🎬 50/50",
                        color = if (fiftyEnabled) ElectricBlue else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { state.timeLeftMs / QUESTION_TIME_MS.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (lowTime) WrongRed else ElectricBlue,
                trackColor = BgLocked
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- Pyetja, alternativat, shpjegimi ----
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp)
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = BgCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    state.questionText,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 28.sp,
                    modifier = Modifier.padding(20.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            state.options.forEachIndexed { pos, option ->
                val optionState = when {
                    pos in state.hiddenPositions -> OptionState.Hidden
                    state.answered && pos == state.correctPosition -> OptionState.Correct
                    state.answered && pos == state.selectedPosition -> OptionState.Wrong
                    state.answered -> OptionState.Dimmed
                    else -> OptionState.Idle
                }
                OptionButton(
                    letter = "ABCD"[pos].toString(),
                    text = option.text,
                    optionState = optionState,
                    accent = accent,
                    onClick = { onSelect(pos) }
                )
                Spacer(Modifier.height(10.dp))
            }

            AnimatedVisibility(
                visible = state.answered,
                enter = fadeIn() + expandVertically() + slideInVertically()
            ) {
                ExplanationCard(state)
            }

            Spacer(Modifier.height(12.dp))
        }

        // ---- Butoni "Vazhdo" ----
        AnimatedVisibility(visible = state.answered, enter = fadeIn() + expandVertically()) {
            Button(
                onClick = onNext,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(54.dp)
            ) {
                Text(
                    if (state.isLastStep || state.lives <= 0) "Përfundo" else "Vazhdo",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun Hearts(lives: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) { i ->
            val full = i < lives
            Icon(
                imageVector = if (full) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = null,
                tint = if (full) WrongRed else BgLocked,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun OptionButton(
    letter: String,
    text: String,
    optionState: OptionState,
    accent: Color,
    onClick: () -> Unit
) {
    val border by animateColorAsState(
        when (optionState) {
            OptionState.Idle -> accent.copy(alpha = 0.55f)
            OptionState.Correct -> CorrectGreen
            OptionState.Wrong -> WrongRed
            else -> BgLocked
        },
        label = "border"
    )
    val container by animateColorAsState(
        when (optionState) {
            OptionState.Correct -> CorrectGreen.copy(alpha = 0.18f)
            OptionState.Wrong -> WrongRed.copy(alpha = 0.18f)
            else -> BgCard
        },
        label = "container"
    )
    val alpha = when (optionState) {
        OptionState.Hidden -> 0.2f
        OptionState.Dimmed -> 0.55f
        else -> 1f
    }
    val shape = RoundedCornerShape(18.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .clip(shape)
            .background(container)
            .border(2.dp, border, shape)
            .clickable(enabled = optionState == OptionState.Idle, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .background(border.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(letter, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = TextPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
        when (optionState) {
            OptionState.Correct -> Icon(Icons.Rounded.Check, null, tint = CorrectGreen)
            OptionState.Wrong -> Icon(Icons.Rounded.Close, null, tint = WrongRed)
            else -> {}
        }
    }
}

@Composable
private fun ExplanationCard(state: QuizUiState) {
    val correct = state.selectedPosition == state.correctPosition
    val (title, color) = when {
        state.timedOut -> "⏰ Koha mbaroi!" to WrongRed
        correct -> "✅ Saktë!" to CorrectGreen
        else -> "❌ Gabim" to WrongRed
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, color.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Spacer(Modifier.height(10.dp))
            Text("💡 Pse është kështu?", color = GoldXp, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(state.explanation, color = TextPrimary, fontSize = 15.sp, lineHeight = 22.sp)
        }
    }
}
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}