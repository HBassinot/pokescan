package com.pokescan.app.data.model

data class PokemonCardDetails(
    val id: String,
    val localId: String,
    val name: String,
    val image: String?,
    val rarity: String?,
    val category: String?,
    val illustrator: String?,
    val hp: Int?,
    val types: List<String>?,
    val stage: String?,
    val evolveFrom: String?,
    val description: String?,
    val attacks: List<PokemonAttack>?,
    val set: PokemonSet?
)

data class PokemonAttack(
    val name: String?,
    val cost: List<String>?,
    val damage: String?,
    val effect: String?
)