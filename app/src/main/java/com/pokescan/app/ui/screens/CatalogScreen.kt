package com.pokescan.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pokescan.app.data.api.TCGdexApi
import com.pokescan.app.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.rememberLazyListState


@Composable
fun CatalogScreen() {

    val catalogListState = rememberLazyListState()

    var groups by remember {
        mutableStateOf<List<Pair<PokemonSerieBrief, List<PokemonSet>>>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var selectedSet by remember {
        mutableStateOf<Pair<String, String>?>(null)
    }

    LaunchedEffect(Unit) {
        try {
            groups = withContext(Dispatchers.IO) {

                val api = TCGdexApi.service

                val series = api.getSeries()

                series.map { serie ->

                    val details = api.getSerie(serie.id)

                    serie to details.sets.reversed()
                }.reversed()
            }

        } catch (e: Exception) {
            error = e.message ?: "Erreur inconnue"
        } finally {
            loading = false
        }
    }

    selectedSet?.let { (setId, setName) ->
        CardListScreen(
            setId = setId,
            setName = setName,
            onBack = {
                selectedSet = null
            },
            onCardClick = { cardId ->
                android.util.Log.d(
                    "PokeScan",
                    "Carte sélectionnée : $cardId"
                )
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Catalogue Pokémon",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(12.dp))

        when {

            loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            error != null -> {
                Text(
                    text = "Erreur : $error",
                    color = Color.Red
                )
            }

            else -> {

                val totalSets = groups.sumOf { it.second.size }

                Text(
                    text = "$totalSets extensions • ${groups.size} blocs",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    state = catalogListState,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    groups.forEach { (serie, serieSets) ->

                        stickyHeader {
                            Surface(
                                color = Color(0xFF10131C),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = serie.name,
                                    color = Color(0xFFFFCB05),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 14.dp)
                                )
                            }
                        }

                        items(
                            items = serieSets,
                            key = { it.id }
                        ) { set ->

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        android.util.Log.d(
                                            "PokeScan",
                                            "Extension : ${set.name} | ID : ${set.id}"
                                        )

                                        selectedSet = set.id to set.name
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF202635)
                                )
                            ) {

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    AsyncImage(
                                        model = set.logo?.let {
                                            if (it.endsWith(".png")) it
                                            else "$it.png"
                                        },
                                        contentDescription = set.name,
                                        modifier = Modifier.size(
                                            width = 110.dp,
                                            height = 65.dp
                                        )
                                    )

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column {
                                        Text(
                                            text = set.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(modifier = Modifier.height(5.dp))

                                        Text(
                                            text = "${set.cardCount?.total ?: 0} cartes",
                                            color = Color.LightGray,
                                            fontSize = 13.sp
                                        )

                                        Text(
                                            text = "ID : ${set.id}",
                                            color = Color.Gray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
