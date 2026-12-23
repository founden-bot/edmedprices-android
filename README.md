# EDmedPrices.com for Android

The Android app of [EDmedPrices.com](https://edmedprices.com): what US online clinics and pharmacies charge for FDA-approved ED medicines when you pay cash.

- **Compare**: sildenafil, tadalafil, daily tadalafil, vardenafil and avanafil, brand names and generics, by the price of a dose or a month. Filter by state and by whether the prescription is included.
- **Cost**: what a number of doses adds up to in a month and a year.
- **Saved**: prices you follow, and refill reminders that name no medicine.

Kotlin and Jetpack Compose, Android 8 and later, no accounts, no ads, no tracking. It compares prices and gives no medical advice.

## Data

The app carries a copy of the site's prices (`app/src/main/assets/feed.json`, FDA-approved medicines only) and refreshes it from the public feed, `https://edmedprices.com/api/v1/app`. Each price is read on the seller's own page and carries the day it was read.

## Build

`gradle assembleDebug` with Gradle 9.9 and JDK 21. Every push runs the tests, builds the release, walks through it on an emulator (`scripts/walk.py`) and keeps the unsigned bundle and the pictures as a release.
