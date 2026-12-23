package com.edmedprices.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun CompareScreen(model: AppModel) {
    val prices = model.prices
    val medicine = prices.medicine(model.medicine) ?: prices.feed.medicines.first()
    val recommended = if (model.order == Order.Recommended) prices.recommended(medicine.id, model.choice) else emptyList()
    val lowest = if (model.order == Order.Lowest) prices.lowest(medicine.id, model.choice) else emptyList()
    Screen("ED med prices", model, actions = { FilterButton(model) }) {
        item("chips") { MedicineChips(prices.feed.medicines, medicine.id) { model.medicine = it } }
        item("about") { Note(medicine.about) }
        item("order") { Segments(Order.entries, model.order, { it.words }, Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) { model.order = it } }
        item("choice") { ChoiceLine(model) }
        if (recommended.isEmpty() && lowest.isEmpty()) nothing()
        if (recommended.isNotEmpty()) {
            item("count") { SectionTitle(if (recommended.size == 1) "1 seller" else "${recommended.size} sellers") }
            cardRows(recommended, { it.offer.id }, onClick = { model.show(it.offer) }) { OfferRow(it.offer, it.more) }
        }
        lowest.forEach { (kind, lines) ->
            item(kind.name) { SectionTitle(kind.words) }
            cardRows(lines, { it.offer.id }, onClick = { model.show(it.offer) }) { OfferRow(it.offer, it.more) }
            item(kind.name + "-note") { Note(kind.note) }
        }
        item("foot") {
            Column(Modifier.padding(top = 4.dp)) {
                Note("FDA-approved medicines only, at the price for people paying cash, read on each seller's own page. The day is on each price.")
                Note(Brand.PARTNER_LINE)
            }
        }
    }
}

private fun LazyListScope.nothing() = item("nothing") {
    Column(Modifier.padding(top = 14.dp)) {
        CardRow {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("No seller fits this search", style = MaterialTheme.typography.titleMedium)
                Soft("Clear a filter to see the sellers it leaves out.")
            }
        }
    }
}

/** One product at one seller: its price, what it is, who it serves, and the way to its page. */
@Composable
fun OfferScreen(model: AppModel, offer: Offer) {
    val context = LocalContext.current
    val prices = model.prices
    val saved = model.isSaved(offer)
    var doses by rememberSaveable { mutableStateOf(8) }
    Screen(
        offer.sellerName, model, back = model::back,
        actions = {
            IconButton(onClick = { model.toggle(offer) }) {
                Icon(painterResource(if (saved) R.drawable.ic_bookmark_fill else R.drawable.ic_bookmark), if (saved) "Saved" else "Save")
            }
        },
    ) {
        item("who") {
            CardRow(last = false) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    SellerMark(offer.seller, offer.sellerName, 52.dp)
                    Column {
                        Text(offer.sellerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Soft(offer.product)
                    }
                }
            }
            CardRow(first = false) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(offer.headline.sentenceStart(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    if (offer.figure != null && offer.figure != offer.price) Text(offer.price, style = MaterialTheme.typography.bodyLarge)
                    if (offer.visitFeeUsd > 0) Text("Plus a ${usd(offer.visitFeeUsd)} online visit", style = MaterialTheme.typography.bodyLarge)
                    Soft("Read on the seller's page ${dayWords(offer.readOn)}")
                }
            }
        }
        item("go") {
            Button(
                onClick = { context.browse(Brand.page(offer, model.choice.state)) },
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) { Text("See this price", style = MaterialTheme.typography.titleMedium) }
            Note("Opens ${offer.sellerName} on edmedprices.com, with its fees, terms and how to order. Prices can change, so check the total before you pay.")
        }
        item("what") {
            SectionTitle("What it is")
            CardRow {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(offer.details)
                    Text(
                        if (offer.kind == "brand") "The brand-name product, approved by FDA."
                        else "An FDA-approved generic: the same active ingredient and strength as the brand.",
                    )
                    Text(
                        if (offer.prescription) "The seller includes an online visit. A licensed clinician decides whether to prescribe."
                        else "A pharmacy price: you need a prescription from your own doctor or an online visit first.",
                    )
                    Text(serves(offer, model.choice.state))
                    prices.medicine(offer.medicine)?.let { medicine -> LinkText("Side effects and warnings") { context.browse(Brand.page(medicine.guide, "offer_guide")) } }
                }
            }
        }
        offer.perDose?.let { perDose ->
            item("sum") {
                SectionTitle("What it adds up to")
                CardRow(last = false) { Doses(doses) { doses = it } }
                CardRow(first = false, last = false) { Figure("A month", offer, perDose * doses) }
                CardRow(first = false) { Figure("A year", offer, perDose * doses * 12) }
                Note("At this price per dose. Sellers ship fixed quantities, so your order can be larger.")
            }
        }
        val others = prices.others(offer)
        if (others.isNotEmpty()) {
            item("more") { SectionTitle("More at ${offer.sellerName}") }
            cardRows(others, { it.id }, inset = 16.dp, onClick = model::show) { other ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(other.headline.sentenceStart(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(other.product, style = MaterialTheme.typography.bodyMedium)
                    Soft(if (other.figure == null || other.figure == other.price) other.kindWords else other.price)
                }
            }
        }
    }
}

fun serves(offer: Offer, state: String?): String = when {
    state != null && !offer.statesUnknown && state in offer.unstated -> "The seller does not say whether it serves ${States.name(state)}. Check before you order."
    state != null && !offer.statesUnknown && state !in offer.notIn -> "The seller says it serves ${States.name(state)}."
    offer.statesUnknown -> "The seller does not list the states it serves. Check yours before you order."
    offer.notIn.isNotEmpty() -> "Not available in ${offer.notIn.map(States::name).inWords()}."
    offer.unstated.isEmpty() -> "The seller says it serves every state."
    else -> "Available in most states. Set yours in Filter to check it."
}

@Composable
private fun LinkText(words: String, open: () -> Unit) =
    TextButton(onClick = open, contentPadding = PaddingValues(0.dp)) { Text(words, style = MaterialTheme.typography.bodyLarge) }

private fun money(offer: Offer, value: Double) = (if (offer.isStarting) "from " else "") + usd(value)

@Composable
private fun Figure(label: String, offer: Offer, value: Double) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label)
    Text(money(offer, value), fontWeight = FontWeight.SemiBold)
}

/** A number of doses a month, one more or one fewer at a time. */
@Composable
private fun Doses(doses: Int, change: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(if (doses == 1) "1 dose a month" else "$doses doses a month", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
    FilledTonalIconButton(onClick = { change(doses - 1) }, enabled = doses > 1) { Icon(painterResource(R.drawable.ic_remove), "One dose fewer") }
    FilledTonalIconButton(onClick = { change(doses + 1) }, enabled = doses < 30) { Icon(painterResource(R.drawable.ic_add), "One dose more") }
}

/** What a number of doses a month adds up to at every seller, lowest first. */
@Composable
fun CostScreen(model: AppModel) {
    val prices = model.prices
    // A daily plan is not a number of doses.
    val medicines = prices.feed.medicines.filter { !it.isDaily }
    val medicine = medicines.firstOrNull { it.id == model.costMedicine } ?: medicines.first()
    val parts = prices.months(medicine.id, model.choice, model.doses)
    Screen("Monthly cost", model, actions = { FilterButton(model) }) {
        item("chips") { MedicineChips(medicines, medicine.id) { model.costMedicine = it } }
        item("doses") {
            Column(Modifier.padding(top = 14.dp)) {
                CardRow { Doses(model.doses) { model.doses = it } }
                Note("How many doses you use is between you and your clinician. This only adds up the price.")
            }
        }
        item("choice") { ChoiceLine(model) }
        if (parts.isEmpty()) nothing()
        parts.forEach { (kind, lines) ->
            item(kind.name) { SectionTitle(kind.words) }
            cardRows(lines, { it.offer.id }, onClick = { model.show(it.offer) }) { line ->
                OfferRow(
                    line.offer,
                    figure = money(line.offer, line.month) + " a month",
                    note = listOfNotNull(
                        money(line.offer, line.month * 12) + " a year",
                        line.offer.kindWords,
                        if (line.offer.visitFeeUsd > 0) "plus a ${usd(line.offer.visitFeeUsd)} visit" else null,
                    ).joinToString(" · "),
                )
            }
            item(kind.name + "-note") { Note("${kind.note} Lowest first: the price of one dose times the doses you chose. Sellers ship fixed quantities, so an order can be larger.") }
        }
        if (medicine.id == "tadalafil") {
            Prices.lowestFirst(prices.offers("daily-tadalafil", model.choice)).firstOrNull { it.cost != null }?.let { daily ->
                item("daily-title") { SectionTitle("Taken every day instead") }
                cardRows(listOf(daily), { it.id }, onClick = model::show) {
                    OfferRow(it, figure = money(it, it.cost ?: 0.0) + " a month", note = "Low-dose tadalafil every day · ${it.kindWords}")
                }
            }
        }
    }
}

@Composable
fun SavedScreen(model: AppModel) {
    var editing by remember { mutableStateOf<SavedPrice?>(null) }
    Screen("Saved", model) {
        if (model.saved.isEmpty()) item("empty") {
            CardRow {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Save a price to follow it", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Soft("Saved prices show whether they went up or down since you saved them. Add a refill date and your phone reminds you, without naming the medicine.")
                    Button(onClick = { model.tab = Tab.Compare }) { Text("Browse prices") }
                }
            }
        }
        model.saved.forEach { saved ->
            item(saved.offer.id) {
                val now = model.prices.offer(saved.offer.id)
                Column(Modifier.padding(bottom = 14.dp)) {
                    CardRow(last = false, onClick = if (now != null) ({ model.show(now) }) else null) { OfferRow(now ?: saved.offer, note = change(saved, now)) }
                    CardRow(first = false) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { editing = saved }, contentPadding = PaddingValues(0.dp)) {
                                Icon(painterResource(R.drawable.ic_notifications), null, Modifier.padding(end = 8.dp).size(20.dp))
                                Text(saved.refillOn?.let { "Refill due ${dayWords(it)}" } ?: "Add a refill reminder")
                            }
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { model.remove(saved.offer.id) }) { Icon(painterResource(R.drawable.ic_delete), "Remove ${saved.offer.sellerName}") }
                            }
                        }
                    }
                }
            }
        }
        if (model.saved.isNotEmpty()) item("stay") { Note("Saved prices and dates stay on this phone.") }
    }
    editing?.let { saved -> RefillDialog(model, saved) { editing = null } }
}

fun change(saved: SavedPrice, now: Offer?): String {
    val day = dayWords(saved.savedOn)
    if (now == null) return "No longer listed. Saved $day"
    if (now.price == saved.offer.price) return "Same price as when you saved it, $day"
    val was = saved.offer.cost
    val cost = now.cost
    if (was == null || cost == null || was == cost) return "Was ${saved.offer.headline} on $day"
    return "${if (cost < was) "Down" else "Up"} from ${saved.offer.headline} on $day"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefillDialog(model: AppModel, saved: SavedPrice, close: () -> Unit) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var blocked by remember { mutableStateOf(false) }
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = (saved.refillOn?.let(LocalDate::parse) ?: today.plusDays(30)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = today.year..today.year + 1,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = !day(utcTimeMillis).isBefore(today)
        },
    )
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes -> if (yes) close() else blocked = true }
    if (blocked) {
        AlertDialog(
            onDismissRequest = close,
            title = { Text("Notifications are off") },
            text = { Text("The date is saved. To be reminded, allow notifications for ED Med Prices in your phone's settings.") },
            confirmButton = { TextButton(onClick = close) { Text("OK") } },
        )
        return
    }
    DatePickerDialog(
        onDismissRequest = close,
        confirmButton = {
            TextButton(
                enabled = picker.selectedDateMillis != null,
                onClick = {
                    model.setRefill(saved.offer.id, day(picker.selectedDateMillis ?: return@TextButton))
                    if (Reminders.allowed(context)) close() else ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            ) { Text("Save") }
        },
        dismissButton = {
            if (saved.refillOn != null) TextButton(onClick = { model.setRefill(saved.offer.id, null); close() }) { Text("Remove") }
            TextButton(onClick = close) { Text("Cancel") }
        },
    ) {
        DatePicker(
            state = picker,
            showModeToggle = false,
            title = {
                Text(
                    "Reminds you five days before and on the day, at 10 in the morning. It names no medicine and no seller.",
                    Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
        )
    }
}

private fun day(utcMillis: Long): LocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
fun AboutScreen(model: AppModel) {
    val context = LocalContext.current
    val open = { path: String -> context.browse(Brand.page(path, "about")) }
    Screen("About", model) {
        item("intro") { CardRow { Text("What US online clinics and pharmacies charge for FDA-approved ED medicines when you pay cash, side by side.") } }
        item("before") {
            SectionTitle("Before you order")
            CardRow(last = false) { Text("Talk to a doctor or pharmacist before taking any ED medicine. This app compares prices. It does not say which medicine or dose suits you.") }
            CardRow(first = false, last = false) { Text("FDA's labels say never to take these medicines with nitrates, such as nitroglycerin for chest pain: blood pressure can fall to an unsafe level.") }
            val guides = listOf("sildenafil", "tadalafil", "vardenafil", "avanafil")
            guides.forEach { CardRow(first = false, last = it == guides.last(), onClick = { open("/drugs/$it") }) { Blue("${it.sentenceStart()}: side effects and warnings") } }
        }
        item("source") {
            SectionTitle("Where the prices come from")
            CardRow(last = false) { Text("Each price is read on the seller's own page and carries the day it was read. A price per dose is the seller's own figure, or its charge divided by the doses it buys.") }
            CardRow(first = false, last = false) { Text("Only FDA-approved medicines are listed: brand names and generics. Each one needs a prescription.") }
            CardRow(first = false, last = false) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Latest price read"); Soft(dayWords(model.prices.feed.readOn)) }
            }
            CardRow(first = false, onClick = { open("/methodology") }) { Blue("How we compare") }
        }
        item("who") {
            SectionTitle("Who we are")
            CardRow(last = false) { Text("EDmedPrices.com is an independent price comparison. It is not a clinic, a pharmacy or a medical provider, and sells nothing itself. This app is not a medical device and does not diagnose, treat, cure or prevent any medical condition.") }
            CardRow(first = false, last = false, onClick = { open("/") }) { Blue("edmedprices.com") }
            CardRow(first = false, onClick = { open("/contact") }) { Blue("Contact us") }
        }
        item("privacy") {
            SectionTitle("Privacy")
            CardRow(last = false) { Text("No account, no ads and no tracking in this app. What you filter, save and set a reminder for stays on this phone.") }
            CardRow(first = false, onClick = { context.browse(Brand.privacy) }) { Blue("Privacy policy") }
        }
    }
}

@Composable
private fun Blue(words: String) = Text(words, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge)
