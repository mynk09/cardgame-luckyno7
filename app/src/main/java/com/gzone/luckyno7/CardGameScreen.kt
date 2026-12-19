package com.gzone.luckyno7

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private val gold = Color(0xFFFFD58C)
private val cream = Color(0xFFFFF6E9)
private val muted = Color(0xFFE5C1CA)
private val wine = Color(0xFF310D20)
private val line = gold.copy(alpha = .28f)
private val panel = RoundedCornerShape(24.dp)
private enum class Target { DECK, DISCARD }
private data class CardDrag(val rank: Value, val finger: Offset)

@Composable
fun CardGameScreen(viewModel: GameViewModel = viewModel()) {
    val game = viewModel
    var dialog by rememberSaveable { mutableStateOf("") }
    val player = game.active
    val playing = game.phase == Phase.PLAY
    val review = game.phase == Phase.REVIEW
    var rank by rememberSaveable(game.deal, game.round, player.id, game.phase) { mutableStateOf<Value?>(null) }
    var dragging by remember(game.phase, player.id) { mutableStateOf<CardDrag?>(null) }
    var deckBounds by remember { mutableStateOf(Rect.Zero) }
    var discardBounds by remember { mutableStateOf(Rect.Zero) }
    val selected = player.hand.filter { it.value == (dragging?.rank ?: rank) }.toSet()
    fun target(point: Offset): Target? = when {
        game.remaining > 0 && point in deckBounds -> Target.DECK
        game.available.isNotEmpty() && point in discardBounds -> Target.DISCARD
        else -> null
    }
    val hovered = dragging?.let { target(it.finger) }
    fun take(deck: Boolean) {
        game.discardAndDraw(selected, deck)
        rank = null
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(wine, Color(0xFF661532), wine))
    ).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        val height = maxHeight
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState()).heightIn(min = height)
            .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.app_name), color = gold, fontSize = 30.sp, fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { dialog = "Rules" }) { Text("Rules", color = cream) }
                TextButton(onClick = { dialog = "New game" }) { Text("New game", color = cream) }
            }
            if (game.phase == Phase.RESULTS) {
                Results(game) { rank = null }
            } else {
                if (game.testMode) {
                    TestHands(game)
                } else Row(Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly) {
                    game.players.filter { it != player }.forEach { other ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                for (i in -1..1) {
                                    Box(Modifier.offset((i * 11).dp, (if (i == 0) -3 else 0).dp)) {
                                        Back(24.dp)
                                    }
                                }
                            }
                            Text(other.name, color = cream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${other.hand.size} cards · ${other.penalty} pt", color = muted, fontSize = 11.sp)
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().background(Brush.radialGradient(
                    listOf(Color(0xFF9F3450), Color(0xFF68132F))), panel)
                    .border(1.dp, line, panel).padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("DEAL ${game.deal}    ♦    ROUND ${game.round}")
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        val ready = playing && selected.isNotEmpty()
                        Pile("Deck · ${game.remaining}", ready && game.remaining > 0, { take(true) },
                            hovered == Target.DECK, { deckBounds = it }) {
                            Back(72.dp)
                        }
                        val group = game.available
                        Pile(if (group.isEmpty()) "No discard" else "Discard · ${group.size}",
                            ready && group.isNotEmpty(), { take(false) },
                            hovered == Target.DISCARD, { discardBounds = it }) {
                            if (group.isEmpty()) {
                                Box(Modifier.size(72.dp, 100.dp).border(1.dp, line, RoundedCornerShape(7.dp)),
                                    contentAlignment = Alignment.Center) {
                                    Text("♠", color = line, fontSize = 40.sp)
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy((-56).dp)) {
                                    group.forEach { Face(it, 72.dp) }
                                }
                            }
                        }
                    }
                }
                if (game.phase == Phase.PASS) {
                    Heading("Pass to ${player.name}")
                    Text("Only ${player.name} should see this hand.", color = muted)
                    Action("Show my cards") { game.reveal() }
                } else {
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Heading(player.name + if (game.current == 0) " · Dealer" else "")
                            Text("${player.penalty} / 100 penalty points", color = muted, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Label("HAND   ${player.calculateScore()}")
                            Text("${player.hand.size} " + if (player.hand.size == 1) "card" else "cards",
                                color = muted, fontSize = 13.sp)
                        }
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp)) {
                        val count = player.hand.size
                        val w = ((maxWidth - 24.dp) / 5).coerceIn(52.dp, 90.dp)
                        // Overlap long hands while keeping each rank and suit visible.
                        val gap = if (count <= 1) 6.dp else
                            ((maxWidth - w) / (count - 1) - w).coerceIn(36.dp - w, 6.dp)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                            player.hand.forEach { card ->
                                val chosen = card in selected
                                val highlighted = chosen || card in game.drawn
                                val lift by animateDpAsState(if (highlighted) (-10).dp else 0.dp, label = "lift")
                                var origin by remember { mutableStateOf(Offset.Zero) }
                                Box(Modifier.onGloballyPositioned { origin = it.positionInRoot() }
                                    .pointerInput(card, playing, player) {
                                        if (!playing) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            // Leave horizontal swipes to the scrollable hand.
                                            val start = awaitVerticalTouchSlopOrCancellation(down.id) { change, dy ->
                                                if (dy < 0) change.consume()
                                            } ?: return@awaitEachGesture
                                            val cards = player.hand.filter { it.value == card.value }.toSet()
                                            dragging = CardDrag(card.value, origin + start.position)
                                            try {
                                                val released = drag(start.id) { change ->
                                                    change.consume()
                                                    dragging = CardDrag(card.value, origin + change.position)
                                                }
                                                val pile = dragging?.let { target(it.finger) }
                                                if (released && pile != null) {
                                                    game.discardAndDraw(cards, pile == Target.DECK)
                                                    rank = null
                                                }
                                            } finally {
                                                dragging = null
                                            }
                                        }
                                    }
                                    .alpha(if (chosen && dragging != null) .35f else 1f)
                                    .padding(top = 11.dp).offset(y = lift)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(if (highlighted) Modifier.border(3.dp, gold, RoundedCornerShape(6.dp)) else Modifier)
                                    .semantics { this.selected = chosen }
                                    .clickable(enabled = playing) {
                                        rank = if (chosen) null else card.value
                                    }) { Face(card, w) }
                            }
                        }
                    }
                    Text(when {
                        review -> "You picked up " + game.drawn.joinToString { it.value.display + it.suit.symbol }
                        hovered == Target.DECK -> "Release to draw one card"
                        hovered == Target.DISCARD -> "Release to take the whole discard"
                        dragging != null -> "Drag onto a highlighted pile"
                        selected.isEmpty() -> "Drag a card to a pile or tap to select its rank."
                        else -> "Discard ${selected.size} · Tap a highlighted pile to draw."
                    }, color = cream, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                    when {
                        review -> Action("End turn  →") { game.pass() }
                        rank != null -> Action("Clear selection") { rank = null }
                        game.canCheck -> Action("Call Check") { dialog = "Call Check?" }
                        else -> Text("Check unlocks in round 4", color = muted,
                            modifier = Modifier.padding(vertical = 14.dp))
                    }
                }
            }
        }
        dragging?.let { motion ->
            var origin by remember { mutableStateOf(Offset.Zero) }
            Box(Modifier.matchParentSize().onGloballyPositioned { origin = it.positionInRoot() }) {
                Row(Modifier.offset {
                    val point = motion.finger - origin
                    IntOffset(point.x.toInt() - (30 + 9 * (selected.size - 1)).dp.roundToPx(),
                        point.y.toInt() - 78.dp.roundToPx())
                }.clearAndSetSemantics {},
                    horizontalArrangement = Arrangement.spacedBy((-42).dp)) {
                    selected.forEach { Face(it, 60.dp) }
                }
            }
        }
    }
    if (dialog.isNotEmpty()) {
        GameDialog(dialog, game, { dialog = "" }, { rank = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestHands(game: GameViewModel) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Label("TEST MODE   ·   ${game.active.name.uppercase()} ACTIVE")
        game.players.filter { it != game.active }.forEach { other ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(76.dp)) {
                    Text(other.name, color = cream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("${other.penalty} penalty", color = muted, fontSize = 11.sp)
                }
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    other.hand.forEach { card ->
                        val red = card.suit == Suit.HEARTS || card.suit == Suit.DIAMONDS
                        Text(card.value.display + card.suit.symbol + "\uFE0E",
                            Modifier.background(cream, RoundedCornerShape(5.dp)).padding(5.dp),
                            color = if (red) Color(0xFFB01836) else Color.Black,
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                Text("${other.calculateScore()}", color = gold, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun Back(width: Dp) {
    Box(Modifier.width(width).aspectRatio(.72f).clip(RoundedCornerShape(width / 12))
        .background(cream).padding(width / 24).background(wine), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val step = size.width / 5
            for (i in -8..13) {
                val x = i * step
                for (sign in listOf(-1, 1)) {
                    drawLine(line, Offset(x, 0f), Offset(x + sign * size.height, size.height), 2f)
                }
            }
        }
        if (width > 40.dp) {
            Box(Modifier.size(42.dp).background(wine, CircleShape).border(1.dp, gold, CircleShape),
                contentAlignment = Alignment.Center) {
                Text("7", fontSize = 26.sp, fontFamily = FontFamily.Serif, color = gold)
            }
        }
    }
}

@Composable
private fun Face(card: Card, width: Dp) {
    val context = LocalContext.current
    val bitmap = remember(card, width) {
        val id = context.resources.getIdentifier(card.imageName(), "drawable", context.packageName)
        // The originals are 500px wide. Avoid density upscaling every card at showdown.
        BitmapFactory.decodeResource(context.resources, id, BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = if (width < 50.dp) 4 else 2
        }).asImageBitmap()
    }
    Image(bitmap, "${card.value.name} of ${card.suit.name}, ${card.getGameValue()} points",
        Modifier.width(width).aspectRatio(.72f).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.FillBounds)
}

@Composable
private fun Pile(title: String, enabled: Boolean, onClick: () -> Unit,
                 hovered: Boolean, onBounds: (Rect) -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.onGloballyPositioned { onBounds(it.boundsInRoot()) }
        .clip(panel).background(if (hovered) gold else Color.Transparent)
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.border(2.dp, if (enabled) gold else Color.Transparent, RoundedCornerShape(12.dp))
            .padding(6.dp)) { content() }
        Text(title, color = if (hovered) wine else if (enabled) gold else cream, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = gold, fontSize = 13.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Heading(text: String) {
    Text(text, fontSize = 24.sp, fontFamily = FontFamily.Serif, color = cream, fontWeight = FontWeight.Bold)
}

@Composable
private fun Action(text: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = wine)) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Results(game: GameViewModel, clear: () -> Unit) {
    val champion = game.survivors.singleOrNull()
    Heading(champion?.let { "${it.name} wins the game!" } ?: "Deal ${game.deal} results")
    val caller = game.results.first { it.player.id == game.active.id }
    Label(game.active.name + if (caller.won) " called correctly" else " failed Check  +50")
    game.results.sortedBy { !it.won }.forEach { result ->
        val p = result.player
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            val status = when {
                result.won -> " · Winner"
                p.penalty >= 100 -> " · Out"
                else -> ""
            }
            Text("${p.name}$status  ·  Hand ${p.calculateScore()}", color = if (result.won) gold else cream)
            Text("+${result.added} penalty   /   ${p.penalty} total", color = muted)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                p.hand.forEach { Face(it, 36.dp) }
            }
        }
    }
    Action(if (champion == null) "Next deal" else "Play again") {
        clear()
        if (champion == null) game.nextDeal() else game.resetGame()
    }
}

@Composable
private fun GameDialog(title: String, game: GameViewModel, close: () -> Unit, clear: () -> Unit) {
    var seats by rememberSaveable { mutableIntStateOf(game.count) }
    var testMode by rememberSaveable { mutableStateOf(game.testMode) }
    AlertDialog(onDismissRequest = close, containerColor = wine, title = { Heading(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                when (title) {
                    "Rules" -> Text("""A random dealer starts. Each deal’s winner starts the next deal.

Aim for the lowest total. Aces count 1, Jacks 11, Queens 12 and Kings 13. Sevens are worth zero.

Drag a card onto the deck for one fresh card or onto the previous discard to take the whole group. All cards of the same rank move together. You can also tap a card and then a pile. Swipe sideways to see long hands.

From round 4, call Check before playing. You must beat everyone. A tie or a higher total costs you 50 points.

Winners add zero, including tied opponents. Everyone else adds their hand total. At 100 points you're out. Last player standing wins.""", color = cream)
                    "New game" -> {
                        Text("Starting over clears all hands and penalties.", color = cream)
                        Row(Modifier.fillMaxWidth().clickable { testMode = !testMode },
                            verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(testMode, null, Modifier.padding(12.dp),
                                colors = CheckboxDefaults.colors(checkedColor = gold,
                                    uncheckedColor = cream, checkmarkColor = wine))
                            Text("Test mode · Show all hands", color = cream)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (n in 4..5) {
                                FilterChip(seats == n, { seats = n },
                                    { Text("$n players", color = if (seats == n) wine else cream) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = gold))
                            }
                        }
                    }
                    else -> Text("Your total is ${game.active.calculateScore()}. If anyone ties or beats you, you get 50 penalty points.", color = cream)
                }
            }
        },
        confirmButton = {
            Action(when (title) {
                "Rules" -> "Got it"
                "New game" -> "Start new game"
                else -> "Call Check"
            }) {
                when (title) {
                    "New game" -> { clear(); game.resetGame(seats, testMode) }
                    "Call Check?" -> game.callCheck()
                }
                close()
            }
        },
        dismissButton = {
            if (title != "Rules") TextButton(onClick = close) { Text("Cancel", color = cream) }
        })
}
