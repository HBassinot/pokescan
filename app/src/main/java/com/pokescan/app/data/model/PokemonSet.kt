package com.pokescan.app.data.model

data class PokemonSet(
    val id: String,
    val name: String,
    val logo: String?,
    val symbol: String?,
    val cardCount: CardCount?
)

data class CardCount(
    val total: Int,
    val official: Int
)

data class PokemonSerieBrief(
    val id: String,
    val name: String,
    val logo: String?
)

data class PokemonSerie(
    val id: String,
    val name: String,
    val logo: String?,
    val sets: List<PokemonSet>
)

data class SetGroup(
    val serie: PokemonSerieBrief,
    val sets: List<PokemonSet>
)

data class PokemonSetDetails(
    val id: String,
    val name: String,
    val cards: List<PokemonCard>
)
