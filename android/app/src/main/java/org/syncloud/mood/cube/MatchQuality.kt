package org.syncloud.mood.cube

object MatchQuality {

    fun text(exact: Int, relaxed: Int, count: Int, continuous: Boolean): String = when {
        count <= 0 -> ""
        continuous && exact == 0 && relaxed == 0 -> ""
        exact >= count -> "$count exact"
        exact > 0 -> "$exact exact + closest"
        else -> "no exact match, closest"
    }
}
