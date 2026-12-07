package com.prism.music.ui.tv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.prism.music.ui.components.Artwork
import com.prism.music.ui.theme.PrismIcons
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/** Most covers the cover flow holds (more is a long walk with a remote). */
const val DIAL_MAX = 27

/** Covers drawn on each side of the centre one (the rest are off screen). */
private const val SIDE_COVERS = 4

/** Where the cover flow opens: the middle cover. */
fun coverFlowStart(count: Int): Int = if (count <= 0) 0 else (count - 1) / 2

/**
 * How a cover [d] places from the centre (fractions allowed while it flows) sits: its sideways offset in cover widths,
 * its turn about the vertical axis in degrees (the left ones face right, the right ones face left), its scale and its
 * opacity. The centre cover faces you, full size; the next ones stand turned and pushed out by [GAP_FIRST], the rest
 * stacked [GAP_REST] apart behind them, fading at the edges.
 */
data class CoverPose(val x: Float, val rotation: Float, val scale: Float, val alpha: Float)

private const val GAP_FIRST = 0.78f
private const val GAP_REST = 0.32f
private const val TURN = 62f

fun coverPose(d: Float): CoverPose {
    val a = abs(d)
    val s = sign(d)
    val near = min(a, 1f)
    val x = s * (near * GAP_FIRST + maxOf(a - 1f, 0f) * GAP_REST)
    val rotation = -s * near * TURN
    val scale = 1f - 0.18f * near
    val alpha = when {
        a <= SIDE_COVERS - 1 -> 1f
        a >= SIDE_COVERS + 0.5f -> 0f
        else -> 1f - (a - (SIDE_COVERS - 1)) / 1.5f
    }
    return CoverPose(x, rotation, scale, alpha)
}

/** A cover's side in the cover flow. */
private val COVER = 220.dp

/** How much of each cover's reflection shows. */
private val REFLECTION = 56.dp

/**
 * Speed dial (TV) as a cover flow: the covers in a row, the centre one facing you with its title and second line below,
 * the others turned away on either side with a soft reflection under each, as an iPod's. It opens on the middle cover.
 * Left and Right flow along (Left from the first cover goes to the side navigation); OK is [onItem] with the centre
 * cover's index in [items]. [entry]: it takes focus when Home opens.
 */
@Composable
fun TvCoverFlow(items: List<TvItem>, onItem: (Int) -> Unit, modifier: Modifier = Modifier, entry: Boolean = false) {
    if (items.isEmpty()) return
    var selected by rememberSaveable { mutableIntStateOf(coverFlowStart(items.size)) }
    val at = selected.coerceIn(0, items.size - 1)
    val flow by animateFloatAsState(at.toFloat(), tween(durationMillis = 260), label = "coverflow")
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val coverPx = with(LocalDensity.current) { COVER.toPx() }
    val centre = items[at]
    val page = MaterialTheme.colorScheme.background
    Column(modifier.fillMaxWidth().testTag("$TAG_HOME/coverflow"), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(COVER + REFLECTION)
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (e.key) {
                        Key.DirectionLeft -> if (at > 0) { selected = at - 1; true } else false
                        Key.DirectionRight -> { if (at < items.size - 1) selected = at + 1; true }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { onItem(at); true }
                        else -> false
                    }
                }
                .tvItem("$TAG_HOME/coverflow", entry = entry)
                .focusable(interactionSource = interaction),
            contentAlignment = Alignment.TopCenter,
        ) {
            val from = maxOf(0, at - SIDE_COVERS - 1)
            val to = minOf(items.size - 1, at + SIDE_COVERS + 1)
            for (i in from..to) {
                val pose = coverPose(i - flow)
                if (pose.alpha <= 0f) continue
                val isCentre = i == at
                Column(
                    Modifier
                        .zIndex(-abs(i - flow))
                        .graphicsLayer {
                            translationX = pose.x * coverPx
                            rotationY = pose.rotation
                            scaleX = pose.scale
                            scaleY = pose.scale
                            alpha = pose.alpha
                            cameraDistance = 12f * density
                        },
                ) {
                    Box(
                        Modifier.size(COVER).clip(TvShapes.card)
                            .then(if (isCentre && focused) Modifier.border(TV_RING, Color.White, TvShapes.card) else Modifier),
                    ) {
                        Artwork(items[i].art, Modifier.fillMaxSize(), shape = TvShapes.card, size = 360)
                    }
                    // The reflection: the cover upside down, fading into the page.
                    Box(Modifier.size(COVER, REFLECTION).clip(TvShapes.card)) {
                        Artwork(
                            items[i].art,
                            Modifier.size(COVER).graphicsLayer { scaleY = -1f; alpha = 0.32f },
                            shape = TvShapes.card, size = 360,
                        )
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, page))))
                    }
                }
            }
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                centre.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (centre.kind != TvItem.Kind.SONG && centre.kind != TvItem.Kind.VIDEO) {
                Spacer(Modifier.size(6.dp))
                Icon(PrismIcons.ChevronRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        centre.subtitle?.let {
            Text(
                it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            )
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
