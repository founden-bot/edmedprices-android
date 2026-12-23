package com.edmedprices.app

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val Side = 16.dp

/** One screen: its title, its list, and a pull for the current prices. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Screen(
    title: String,
    model: AppModel,
    back: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val bar = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(bar.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { if (back != null) IconButton(onClick = back) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") } },
                actions = actions,
                scrollBehavior = bar,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { room ->
        PullToRefreshBox(
            isRefreshing = model.refreshing,
            onRefresh = { model.refresh(force = true) },
            modifier = Modifier.padding(room).fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                content = content,
            )
        }
    }
}

/** One row of a white card made of several, the first and last with the card's corners. */
@Composable
fun CardRow(first: Boolean = true, last: Boolean = true, inset: Dp = Side, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val top = if (first) 16.dp else 0.dp
    val bottom = if (last) 16.dp else 0.dp
    val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Side).clip(shape).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column {
            Box(Modifier.fillMaxWidth().padding(horizontal = Side, vertical = 13.dp)) { content() }
            if (!last) HorizontalDivider(Modifier.padding(start = inset), color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** A card of rows that all open something. */
fun <T> LazyListScope.cardRows(rows: List<T>, key: (T) -> Any, inset: Dp = 72.dp, onClick: (T) -> Unit, row: @Composable (T) -> Unit) =
    itemsIndexed(rows, key = { _, item -> key(item) }) { i, item ->
        CardRow(first = i == 0, last = i == rows.lastIndex, inset = inset, onClick = { onClick(item) }) { row(item) }
    }

@Composable
fun SectionTitle(words: String) = Text(
    words,
    modifier = Modifier.padding(start = Side + 4.dp, end = Side, top = 22.dp, bottom = 8.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.SemiBold,
)

@Composable
fun Note(words: String) = Text(
    words,
    modifier = Modifier.padding(start = Side + 4.dp, end = Side + 4.dp, top = 8.dp),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun Soft(words: String, maxLines: Int = Int.MAX_VALUE) =
    Text(words, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = maxLines, overflow = TextOverflow.Ellipsis)

/** The seller's own mark on a white tile, or its first letters when it has none here. */
@Composable
fun SellerMark(slug: String, name: String, size: Dp = 44.dp) {
    val context = LocalContext.current
    val image = remember(slug) {
        runCatching { context.assets.open("logos/$slug.png").use(BitmapFactory::decodeStream)?.asImageBitmap() }.getOrNull()
    }
    val shape = RoundedCornerShape(size * 0.24f)
    Box(
        modifier = Modifier.size(size).clip(shape).background(if (image != null) Color.White else MaterialTheme.colorScheme.surfaceVariant)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, shape).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(image, contentDescription = null, modifier = Modifier.fillMaxSize().padding(size * 0.1f))
        } else {
            val letters = name.split(' ', '.', '/', '-', '(').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
            Text(letters, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One seller's line: who, what, how much. */
@Composable
fun OfferRow(offer: Offer, more: Int = 0, figure: String? = null, note: String? = null) {
    val facts = listOfNotNull(
        if (offer.kind == "brand") "Brand name" else "Generic",
        if (offer.prescription) "prescription included" else "needs a prescription",
        if (more > 0) "$more more" else null,
    ).joinToString(" · ")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SellerMark(offer.seller, offer.sellerName)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Soft(offer.sellerName, maxLines = 1)
            Text((figure ?: offer.headline).sentenceStart(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(offer.product, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(note ?: facts, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The medicines as a row of chips. */
@Composable
fun MedicineChips(medicines: List<Medicine>, selected: String, choose: (String) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (medicines.indexOfFirst { it.id == selected } - 1).coerceAtLeast(0))
    LazyRow(state = state, contentPadding = PaddingValues(horizontal = Side), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(medicines, key = { it.id }) { medicine ->
            val on = medicine.id == selected
            Surface(
                modifier = Modifier.clip(CircleShape).selectable(selected = on, role = Role.Tab, onClick = { choose(medicine.id) }),
                shape = CircleShape,
                color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            ) {
                Text(
                    medicine.title,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Segments(options: List<T>, selected: T, words: (T) -> String, modifier: Modifier = Modifier, choose: (T) -> Unit) =
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { i, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { choose(option) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) { Text(words(option), maxLines = 1) }
        }
    }

@Composable
fun FilterButton(model: AppModel) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        BadgedBox(badge = { if (!model.choice.isEmpty) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
            Icon(painterResource(R.drawable.ic_tune), "Filter")
        }
    }
    if (open) FilterSheet(model) { open = false }
}

/** The reader's state and whether he has a prescription. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(model: AppModel, close: () -> Unit) {
    var states by remember { mutableStateOf(false) }
    val choice = model.choice
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your search", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { states = true }.padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Your state", style = MaterialTheme.typography.titleMedium)
                Text(choice.state?.let(States::name) ?: "Any state", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
            }
            Soft("Leaves out sellers that say they do not serve your state.")
            Text("Prescription", Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleMedium)
            Segments(Prescription.entries, choice.prescription, { it.words }) { model.choice = choice.copy(prescription = it) }
            Soft("An online clinic includes the visit and, if it is right for you, the prescription. A pharmacy fills one you already have.")
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { model.choice = Choice() }, enabled = !choice.isEmpty) { Text("Show everything") }
                Button(onClick = close) { Text("Done") }
            }
        }
    }
    if (states) StateDialog(choice.state, close = { states = false }) { model.choice = choice.copy(state = it); states = false }
}

@Composable
private fun StateDialog(selected: String?, close: () -> Unit, choose: (String?) -> Unit) {
    val options = remember { listOf<Pair<String?, String>>(null to "Any state") + States.all }
    val at = options.indexOfFirst { it.first == selected }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Your state") },
        text = {
            LazyColumn(state = rememberLazyListState((at - 3).coerceAtLeast(0))) {
                items(options, key = { it.second }) { (code, name) ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = code == selected, role = Role.RadioButton, onClick = { choose(code) }).padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = code == selected, onClick = null)
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Cancel") } },
    )
}

/** What the filters leave out, with a way back. */
@Composable
fun ChoiceLine(model: AppModel) {
    if (model.choice.isEmpty) return
    Row(Modifier.fillMaxWidth().padding(start = Side + 4.dp, end = Side), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Soft(model.choice.words.sentenceStart()) }
        TextButton(onClick = { model.choice = Choice() }) { Text("Clear") }
    }
}
