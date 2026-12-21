package com.pokescan.app.data.model

data class PokemonCard(
    val id: String,
    val localId: String,
    val name: String,
    val image: String?,
    val rarity: String?
)