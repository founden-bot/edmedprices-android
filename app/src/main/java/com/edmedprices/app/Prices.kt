package com.edmedprices.app

enum class Order(val words: String) { Recommended("Recommended"), Lowest("Lowest price") }

/** The two things a reader can buy. One list of both would set a pharmacy's few cents against prices that include a clinician. */
enum class Buying(val words: String, val note: String) {
    Visit("Prescription included", "Online clinics. The price includes the visit, and a clinician decides whether to prescribe."),
    Pharmacy("With your own prescription", "Pharmacies that fill a prescription you already have.");

    fun keeps(offer: Offer) = offer.prescription == (this == Visit)
}

/** One seller in a list: the offer that stands for it, and how many more it has here. */
data class SellerLine(val offer: Offer, val more: Int)

data class MonthLine(val offer: Offer, val month: Double)

/** Lists over one feed. The feed is in the Recommended order already. */
class Prices(val feed: Feed) {
    private val byId = feed.offers.associateBy { it.id }

    fun medicine(id: String) = feed.medicines.firstOrNull { it.id == id }
    fun offer(id: String) = byId[id]
    fun offers(medicine: String, choice: Choice) = feed.offers.filter { it.medicine == medicine && choice.keeps(it) }

    /** One line per seller, so one pharmacy's pack sizes never fill the screen. */
    fun recommended(medicine: String, choice: Choice) = perSeller(offers(medicine, choice))

    fun lowest(medicine: String, choice: Choice): List<Pair<Buying, List<SellerLine>>> {
        val all = lowestFirst(offers(medicine, choice))
        return Buying.entries.map { it to perSeller(all.filter(it::keeps)) }.filter { it.second.isNotEmpty() }
    }

    /** What a number of doses comes to in a month at every seller, lowest first. */
    fun months(medicine: String, choice: Choice, doses: Int): List<Pair<Buying, List<MonthLine>>> {
        val all = offers(medicine, choice).mapNotNull { offer -> offer.perDose?.let { MonthLine(offer, it * doses) } }.sortedBy { it.month }
        return Buying.entries.map { kind -> kind to all.filter { kind.keeps(it.offer) }.distinctBy { it.offer.seller } }.filter { it.second.isNotEmpty() }
    }

    /** The same seller's other prices for this medicine. */
    fun others(offer: Offer) = lowestFirst(feed.offers.filter { it.medicine == offer.medicine && it.seller == offer.seller && it.id != offer.id })

    companion object {
        fun lowestFirst(offers: List<Offer>) = offers.sortedBy { it.cost ?: Double.MAX_VALUE }

        private fun perSeller(offers: List<Offer>): List<SellerLine> {
            val counts = offers.groupingBy { it.seller }.eachCount()
            return offers.distinctBy { it.seller }.map { SellerLine(it, counts.getValue(it.seller) - 1) }
        }
    }
}
