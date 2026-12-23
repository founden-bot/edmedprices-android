package com.edmedprices.app

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
    }
}

object Brand {
    const val PARTNER_LINE = "Some of the links are from our partners. We might earn a commission if you click one."
    val privacy: Uri = "https://edmedprices.com/legal/privacy".toUri()

    /** A page of edmedprices.com, marked as opened from this app. */
    fun page(path: String, place: String, vararg extra: Pair<String, String>): Uri = "https://edmedprices.com$path".toUri().buildUpon().apply {
        extra.forEach { (name, value) -> appendQueryParameter(name, value) }
        appendQueryParameter("utm_source", "android_app")
        appendQueryParameter("utm_medium", "app")
        appendQueryParameter("utm_campaign", place)
    }.build()

    /** The seller's page on edmedprices.com with this product chosen. */
    fun page(offer: Offer, state: String?): Uri =
        page("/providers/${offer.seller}", "offer", *listOfNotNull("offer" to offer.id, state?.let { "offer_state" to it }).toTypedArray())
}

/** Opens a page of the site in the reader's own browser. */
fun Context.browse(page: Uri) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, page))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, "No browser on this phone opens $page", Toast.LENGTH_LONG).show()
    }
}
