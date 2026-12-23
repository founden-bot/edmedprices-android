package com.edmedprices.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PricesTest {
    private val text = File("src/main/assets/feed.json").readText()
    private val prices = Prices(checkNotNull(Feed.read(text)))
    private val all = Choice()

    @Test fun listsOnlyApprovedMedicines() {
        assertTrue(prices.feed.offers.all { it.kind == "generic" || it.kind == "brand" })
        assertEquals(listOf("sildenafil", "tadalafil", "daily-tadalafil", "vardenafil", "avanafil"), prices.feed.medicines.map { it.id })
        assertTrue(prices.feed.offers.none { "compounded" in (it.product + it.details + it.kindWords).lowercase() })
    }

    @Test fun refusesAFeedItCannotRead() {
        assertNull(Feed.read("<html>"))
        assertNull(Feed.read(text.replaceFirst("\"version\":1", "\"version\":2")))
        assertNull(Feed.read("""{"version":1,"readOn":"2026-12-22","medicines":[],"offers":[]}"""))
        assertNotNull(Feed.read(text.replaceFirst("\"version\":1", "\"version\":1,\"later\":true")))
    }

    @Test fun oneLinePerSeller() {
        for (medicine in prices.feed.medicines) {
            val lines = prices.recommended(medicine.id, all)
            assertEquals(lines.size, lines.map { it.offer.seller }.toSet().size)
            assertEquals(prices.offers(medicine.id, all).size, lines.sumOf { it.more + 1 })
        }
    }

    @Test fun lowestNeverMixesVisitsAndPharmacies() {
        for ((kind, lines) in prices.lowest("sildenafil", all)) {
            assertTrue(lines.all { it.offer.prescription == (kind == Buying.Visit) })
            val costs = lines.mapNotNull { it.offer.cost }
            assertEquals(costs.sorted(), costs)
        }
    }

    @Test fun aStateLeavesOutSellersThatSayNo() {
        val out = prices.feed.offers.first { it.notIn.isNotEmpty() }
        assertTrue(prices.offers(out.medicine, Choice(state = out.notIn.first())).none { it.id == out.id })
        assertEquals("Not available in ${out.notIn.map(States::name).inWords()}.", serves(out, null))
    }

    @Test fun everyRowHasWhatItShows() {
        val dollars = Regex("\\$\\d")
        for (offer in prices.feed.offers) {
            assertTrue(offer.id, dollars.containsMatchIn(offer.headline))
            assertNotNull(offer.id, prices.medicine(offer.medicine))
            assertTrue(offer.id, dayWords(offer.readOn).endsWith("2026") || dayWords(offer.readOn).endsWith("2027"))
        }
    }

    @Test fun words() {
        assertEquals("$1,234", usd(1234.0))
        assertEquals("$2.27", usd(2.27))
        assertEquals("$18.20", usd(2.275 * 8))
        assertEquals("Dec 21, 2026", dayWords("2026-12-21"))
        assertEquals("From $4 a dose", "from $4 a dose".sentenceStart())
        assertEquals("Ohio, prescription included", Choice("OH", Prescription.Included).words)
        assertEquals("Florida, Iowa and Ohio", listOf("Florida", "Iowa", "Ohio").inWords())
    }

    @Test fun savedPriceSaysWhichWayItWent() {
        val now = prices.feed.offers.first { it.cost != null }
        fun was(price: String, cost: Double) = SavedPrice(now.copy(price = price, cost = cost, figure = price), "2026-12-01")
        assertEquals("Down from $99 a dose on Dec 1, 2026", change(was("$99 a dose", 99.0), now))
        assertEquals("Up from $0.01 a dose on Dec 1, 2026", change(was("$0.01 a dose", 0.01), now))
        assertEquals("Same price as when you saved it, Dec 1, 2026", change(SavedPrice(now, "2026-12-01"), now))
        assertEquals("No longer listed. Saved Dec 1, 2026", change(SavedPrice(now, "2026-12-01"), null))
    }
}
