package com.pokescan.app.data.repository

import com.pokescan.app.data.api.TCGdexApi
import com.pokescan.app.data.model.PokemonCardDetails

class CardSearchRepository {

    suspend fun findCard(
        setId: String,
        localId: String
    ): PokemonCardDetails? {

        // Recherche dans le catalogue anglais
        try {
            val englishSet = TCGdexApi.serviceEn.getSet(setId)

            val englishCard = englishSet.cards.firstOrNull {
                it.localId == localId
            }

            if (englishCard != null) {
                return TCGdexApi.serviceEn.getCard(englishCard.id)
            }

        } catch (e: Exception) {
            // On essaie ensuite le catalogue français
        }

        // Recherche dans le catalogue français
        val frenchSet = TCGdexApi.service.getSet(setId)

        val frenchCard = frenchSet.cards.firstOrNull {
            it.localId == localId
        } ?: return null

        return TCGdexApi.service.getCard(frenchCard.id)
    }
}