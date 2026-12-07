package com.prism.music.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.prism.music.ui.components.Artwork
import com.prism.music.ui.theme.PrismIcons

/** Tiles on one page of the speed dial (3 × 3, as YouTube Music lays its own out). */
const val DIAL_PAGE = 9
private const val DIAL_COLUMNS = 3
/** Most pages the speed dial has (YouTube Music's has three). */
const val DIAL_PAGES = 3

/** The pages [items] make: nine tiles each, at most [DIAL_PAGES]. */
fun dialPages(items: List<TvItem>): List<List<TvItem>> = items.take(DIAL_PAGE * DIAL_PAGES).chunked(DIAL_PAGE)

/**
 * Where Left or Right from tile [slot] of page [page] goes, when it leaves the page: the page before (its right-hand
 * column, same row) or the page after (its left-hand column, same row, or its last tile on a short page). Null: the
 * key moves within the page, or there's no page that way (Left from the first page goes to the side navigation).
 */
fun dialTurn(page: Int, slot: Int, right: Boolean, pages: List<Int>): Pair<Int, Int>? {
    val row = slot / DIAL_COLUMNS
    val col = slot % DIAL_COLUMNS
    val size = pages.getOrNull(page) ?: return null
    return if (right) {
        val atEdge = col == DIAL_COLUMNS - 1 || slot == size - 1
        val next = pages.getOrNull(page + 1)
        if (!atEdge || next == null || next == 0) null else page + 1 to minOf(row * DIAL_COLUMNS, next - 1)
    } else {
        val before = pages.getOrNull(page - 1)
        if (col != 0 || before == null || before == 0) null else page - 1 to minOf(row * DIAL_COLUMNS + DIAL_COLUMNS - 1, before - 1)
    }
}

/**
 * Speed dial (TV): a 3 × 3 grid of big tiles, a page at a time, with the page dots under it. Each tile is its picture
 * with the title over the bottom, and a ">" when it opens a page (an album, playlist, mix or artist) rather than playing
 * a song. Left and Right past the grid's edge turn the page (and keep the row). OK is [onItem] with the tile's index in
 * [items]. [entry]: the first tile takes focus when Home opens.
 */
@Composable
fun TvSpeedDialGrid(items: List<TvItem>, onItem: (Int) -> Unit, modifier: Modifier = Modifier, entry: Boolean = false) {
    val pages = remember(items) { dialPages(items) }
    if (pages.isEmpty()) return
    var kept by rememberSaveable { mutableStateOf(0) }
    // Fewer pages than when it was left (tiles went): the last there is.
    val page = kept.coerceIn(0, pages.size - 1)
    val requesters = remember { List(DIAL_PAGE) { FocusRequester() } }
    var pending by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(page, pending) {
        val slot = pending ?: return@LaunchedEffect
        // The new page's tiles are placed on the next frame; ask until one takes it.
        repeat(10) {
            if (runCatching { requesters[slot].requestFocus() }.isSuccess) { pending = null; return@LaunchedEffect }
            kotlinx.coroutines.delay(16)
        }
        pending = null
    }
    val sizes = pages.map { it.size }
    val shown = pages[page]
    Column(modifier.padding(horizontal = 48.dp).testTag("$TAG_HOME/dial")) {
        Column(verticalArrangement = Arrangement.spacedBy(DIAL_GAP)) {
            shown.chunked(DIAL_COLUMNS).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(DIAL_GAP)) {
                    row.forEachIndexed { c, item ->
                        val slot = r * DIAL_COLUMNS + c
                        val index = page * DIAL_PAGE + slot
                        TvDialTile(
                            item, { onItem(index) },
                            Modifier
                                .onPreviewKeyEvent { e ->
                                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    val right = when (e.key) { Key.DirectionRight -> true; Key.DirectionLeft -> false; else -> return@onPreviewKeyEvent false }
                                    val (p, s) = dialTurn(page, slot, right, sizes) ?: return@onPreviewKeyEvent false
                                    pending = s
                                    kept = p
                                    true
                                }
                                .focusRequester(requesters[slot])
                                .tvItem("$TAG_HOME/dial/$slot", entry = entry && page == 0 && slot == 0),
                        )
                    }
                }
            }
        }
        if (pages.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.width(DIAL_TILE * DIAL_COLUMNS + DIAL_GAP * (DIAL_COLUMNS - 1)), horizontalArrangement = Arrangement.Center) {
                pages.indices.forEach { i ->
                    Box(
                        Modifier.padding(horizontal = 4.dp).size(8.dp)
                            .background(if (i == page) Color.White else Color.White.copy(alpha = 0.3f), CircleShape),
                    )
                }
            }
        }
    }
}

/** The space between tiles. */
private val DIAL_GAP = 12.dp

/** A speed dial tile's side: chips, the three rows and the dots fit on one TV screen. */
private val DIAL_TILE = 128.dp

/** One tile: the picture, the title over its bottom on a soft shade, and ">" when OK opens a page. */
@Composable
private fun TvDialTile(item: TvItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val opens = item.kind != TvItem.Kind.SONG && item.kind != TvItem.Kind.VIDEO
    Card(
        onClick = onClick,
        modifier = modifier.size(DIAL_TILE),
        shape = CardDefaults.shape(TvShapes.card),
        scale = CardDefaults.scale(focusedScale = 1.05f),
        border = CardDefaults.border(focusedBorder = tvFocusBorder(TvShapes.card)),
        colors = CardDefaults.colors(containerColor = Color.Transparent),
    ) {
        Box(Modifier.fillMaxSize()) {
            Artwork(item.art, Modifier.fillMaxSize(), shape = TvShapes.card, size = 360)
            Box(
                Modifier.fillMaxWidth().height(52.dp).align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))),
            )
            Row(
                Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(start = 10.dp, end = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    item.title, Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (opens) Icon(PrismIcons.ChevronRight, null, Modifier.size(16.dp), tint = Color.White)
            }
        }
    }
}

/**
 * Home's mood chips (TV): Energize, Workout, Relax… in a row the remote moves along. OK on one shows Home in that mood;
 * OK on the chosen one ([selected]) shows the whole Home again.
 */
@Composable
fun TvChipRow(chips: List<String>, selected: Int, onChip: (Int) -> Unit, modifier: Modifier = Modifier) {
    if (chips.isEmpty()) return
    LazyRow(
        modifier.rememberedFocus().testTag("$TAG_HOME/chips"),
        contentPadding = TvRowPadding,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        itemsIndexed(chips) { i, chip ->
            TvButton(chip, { onChip(i) }, Modifier.tvItem("$TAG_HOME/chip/$i"), primary = i == selected)
        }
    }
}
