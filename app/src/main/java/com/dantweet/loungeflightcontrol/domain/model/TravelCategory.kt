package com.dantweet.loungeflightcontrol.domain.model

import androidx.annotation.StringRes
import com.dantweet.loungeflightcontrol.R

// Declaration order = display order (Amigos, Casal, Lazer, Sozinho, Trabalho).
// Persistence is by enum `.name`, not ordinal, so reordering here never affects
// data already saved — see `String.toTravelCategories()` below.
enum class TravelCategory(@StringRes val labelResId: Int) {
    FRIENDS(R.string.travel_category_friends),
    COUPLE(R.string.travel_category_couple),
    FAMILY(R.string.travel_category_family),
    LEISURE(R.string.travel_category_leisure),
    ALONE(R.string.travel_category_alone),
    WORK(R.string.travel_category_work)
}

/** `TravelEntity.categories` is stored as a comma-separated list of enum names. */
fun String.toTravelCategories(): List<TravelCategory> =
    split(",").mapNotNull { code -> TravelCategory.entries.firstOrNull { it.name == code.trim() } }

fun Set<TravelCategory>.toTravelCategoriesString(): String = joinToString(",") { it.name }
