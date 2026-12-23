package com.edmedprices.app

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What edmedprices.com's public feed says (https://edmedprices.com/api/v1/app). The app carries a copy and reads the current one. */
@Serializable
data class Feed(val version: Int, val readOn: String, val medicines: List<Medicine>, val offers: List<Offer>) {
    /** FDA-approved medicines only, brand names and generics: this app lists nothing else. */
    fun approved(): Feed {
        val kept = offers.filter { it.kind == "generic" || it.kind == "brand" }
        val sold = kept.map { it.medicine }.toSet()
        return copy(medicines = medicines.filter { it.id in sold }, offers = kept)
    }

    companion object {
        const val KNOWN = 1
        private val json = Json { ignoreUnknownKeys = true }

        /** The feed when it is one this app can read, else null. */
        fun read(text: String): Feed? =
            runCatching { json.decodeFromString<Feed>(text) }.getOrNull()?.takeIf { it.version == KNOWN }?.approved()?.takeIf { it.offers.size > 50 }
    }
}

@Serializable
data class Medicine(val id: String, val name: String, val short: String, val unit: String, val about: String, val page: String) {
    val title get() = short.sentenceStart()
    val isDaily get() = unit == "month"

    /** The site's page on the medicine itself: what it is, its side effects and FDA's warnings. */
    val guide get() = "/drugs/" + if (isDaily) "tadalafil" else id
}

@Serializable
data class Offer(
    val id: String,
    val medicine: String,
    val seller: String,
    val sellerName: String,
    val product: String,
    val kind: String,
    val kindWords: String,
    val details: String,
    val price: String,
    val figure: String? = null,
    val cost: Double? = null,
    val perDose: Double? = null,
    val prescription: Boolean,
    val visitFeeUsd: Double = 0.0,
    val notIn: List<String> = emptyList(),
    val unstated: List<String> = emptyList(),
    val statesUnknown: Boolean = false,
    val readOn: String,
) {
    val isStarting get() = price.startsWith("from", ignoreCase = true)

    /** The figure sellers are compared by, else the price as the seller states it. */
    val headline get() = figure ?: price
}

enum class Prescription(val words: String) { Any("Any"), Included("I need one"), Have("I have one") }

/** What the reader is looking for. It stays on the phone. */
@Serializable
data class Choice(val state: String? = null, val prescription: Prescription = Prescription.Any) {
    fun keeps(offer: Offer): Boolean {
        if (state != null && state in offer.notIn) return false
        return when (prescription) {
            Prescription.Any -> true
            Prescription.Included -> offer.prescription
            Prescription.Have -> !offer.prescription
        }
    }

    val isEmpty get() = state == null && prescription == Prescription.Any

    /** "Ohio, prescription included" */
    val words
        get() = listOfNotNull(
            state?.let(States::name),
            when (prescription) {
                Prescription.Any -> null
                Prescription.Included -> "prescription included"
                Prescription.Have -> "you have a prescription"
            },
        ).joinToString(", ")
}

/** A price the reader saved, as it was that day, with an optional refill date (both days as 2026-12-21). */
@Serializable
data class SavedPrice(val offer: Offer, val savedOn: String, val refillOn: String? = null)

object States {
    val all = listOf(
        "AL" to "Alabama", "AK" to "Alaska", "AZ" to "Arizona", "AR" to "Arkansas", "CA" to "California", "CO" to "Colorado", "CT" to "Connecticut",
        "DE" to "Delaware", "DC" to "District of Columbia", "FL" to "Florida", "GA" to "Georgia", "HI" to "Hawaii", "ID" to "Idaho", "IL" to "Illinois",
        "IN" to "Indiana", "IA" to "Iowa", "KS" to "Kansas", "KY" to "Kentucky", "LA" to "Louisiana", "ME" to "Maine", "MD" to "Maryland",
        "MA" to "Massachusetts", "MI" to "Michigan", "MN" to "Minnesota", "MS" to "Mississippi", "MO" to "Missouri", "MT" to "Montana", "NE" to "Nebraska",
        "NV" to "Nevada", "NH" to "New Hampshire", "NJ" to "New Jersey", "NM" to "New Mexico", "NY" to "New York", "NC" to "North Carolina",
        "ND" to "North Dakota", "OH" to "Ohio", "OK" to "Oklahoma", "OR" to "Oregon", "PA" to "Pennsylvania", "PR" to "Puerto Rico", "RI" to "Rhode Island",
        "SC" to "South Carolina", "SD" to "South Dakota", "TN" to "Tennessee", "TX" to "Texas", "UT" to "Utah", "VT" to "Vermont", "VA" to "Virginia",
        "WA" to "Washington", "WV" to "West Virginia", "WI" to "Wisconsin", "WY" to "Wyoming",
    )
    private val names = all.toMap()
    fun name(code: String) = names[code] ?: code
}

/** With its first letter raised: "from $4 a dose" as "From $4 a dose". */
fun String.sentenceStart() = replaceFirstChar { it.uppercase(Locale.US) }

fun usd(value: Double): String {
    val cents = Math.round(value * 100)
    val digits = if (cents % 100 == 0L) 0 else 2
    val format = NumberFormat.getNumberInstance(Locale.US).apply { minimumFractionDigits = digits; maximumFractionDigits = digits }
    return "$" + format.format(cents / 100.0)
}

private val dayFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

/** "2026-12-21" as "Dec 21, 2026". */
fun dayWords(iso: String): String = try { LocalDate.parse(iso).format(dayFormat) } catch (_: DateTimeParseException) { iso }

/** "Florida", "Florida and Iowa", "Florida, Iowa and Ohio". */
fun List<String>.inWords() = if (size < 2) joinToString() else dropLast(1).joinToString() + " and " + last()
