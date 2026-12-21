package com.pokescan.app.data.repository

import android.content.Context

class CollectionRepository(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("pokescan_collection", Context.MODE_PRIVATE)

    fun getOwnedCardIds(): Set<String> {
        return preferences.getStringSet("owned_cards", emptySet())?.toSet()
            ?: emptySet()
    }

    fun isOwned(cardId: String): Boolean {
        return cardId in getOwnedCardIds()
    }

    fun setOwned(cardId: String, owned: Boolean): Set<String> {
        val updated = getOwnedCardIds().toMutableSet()

        if (owned) {
            updated.add(cardId)
        } else {
            updated.remove(cardId)
        }

        preferences.edit()
            .putStringSet("owned_cards", updated)
            .apply()

        return updated
    }
}