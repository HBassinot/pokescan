package com.pokescan.app.data.api

import com.pokescan.app.data.model.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

interface TCGdexApi {

    @GET("series")
    suspend fun getSeries(): List<PokemonSerieBrief>

    @GET("series/{id}")
    suspend fun getSerie(
        @Path("id") id: String
    ): PokemonSerie

    @GET("sets/{id}")
    suspend fun getSet(
        @Path("id") id: String
    ): PokemonSetDetails

    @GET("cards/{id}")
    suspend fun getCard(
        @Path("id") id: String
    ): PokemonCardDetails

    companion object {

        val service: TCGdexApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://api.tcgdex.net/v2/fr/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TCGdexApi::class.java)
        }

        val serviceEn: TCGdexApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://api.tcgdex.net/v2/en/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TCGdexApi::class.java)
        }
    }
}