package com.pokescan.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import com.pokescan.app.data.api.TCGdexApi
import com.pokescan.app.data.model.PokemonCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

@Composable
fun CardListScreen(
    setId: String,
    setName: String,
    onBack: () -> Unit,
    onCardClick: (String) -> Unit
) {
    var cards by remember {
        mutableStateOf<List<PokemonCard>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences("pokescan_collection", Context.MODE_PRIVATE)
    }

    var ownedCardIds by remember {
        mutableStateOf(
            preferences.getStringSet("owned_cards", emptySet())?.toSet()
                ?: emptySet()
        )
    }

    val gridState = rememberLazyGridState()

    fun updateCardStatus(cardId: String, owned: Boolean) {
        val updated = if (owned) {
            ownedCardIds + cardId
        } else {
            ownedCardIds - cardId
        }

        ownedCardIds = updated

        preferences.edit()
            .putStringSet("owned_cards", updated)
            .apply()
    }

    var selectedCardId by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(setId) {
        loading = true
        error = null

        try {
            val details = withContext(Dispatchers.IO) {
                TCGdexApi.service.getSet(setId)
            }

            cards = details.cards

            android.util.Log.d("PokeScan", "Extension : $setName")
            android.util.Log.d("PokeScan", "ID : $setId")
            android.util.Log.d(
                "PokeScan",
                "Nombre de cartes : ${details.cards.size}"
            )

            details.cards.take(5).forEach { card ->
                android.util.Log.d(
                    "PokeScan",
                    "Carte : ${card.name} | ID : ${card.id} | Image : ${card.image}"
                )
            }
        } catch (e: Exception) {
            error = e.message ?: "Erreur inconnue"
        } finally {
            loading = false
        }
    }

    selectedCardId?.let { cardId ->

        val currentIndex = cards.indexOfFirst {
            it.id == cardId
        }

        CardDetailScreen(
            cardId = cardId,
            isOwned = cardId in ownedCardIds,

            onToggleOwned = {
                updateCardStatus(
                    cardId,
                    cardId !in ownedCardIds
                )
            },

            onBack = {
                selectedCardId = null
            },

            onPrevious = {
                if (currentIndex > 0) {
                    selectedCardId = cards[currentIndex - 1].id
                }
            },

            onNext = {
                if (currentIndex >= 0 && currentIndex < cards.lastIndex) {
                    selectedCardId = cards[currentIndex + 1].id
                }
            }
        )

        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {

            TextButton(onClick = onBack) {
                Text("← Retour")
            }

            Text(
                text = setName,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        when {

            loading -> CircularProgressIndicator()

            error != null -> Text(
                text = "Erreur : $error",
                color = Color.Red
            )

            else -> {

                Text(
                    text = "${cards.size} cartes",
                    color = Color.LightGray
                )

                if (cards.isEmpty()) {

                    Text(
                        text = "Aucune carte disponible dans la base TCGdex.",
                        color = Color.LightGray,
                        modifier = Modifier.padding(top = 20.dp)
                    )

                } else {

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        items(
                            items = cards,
                            key = { card -> card.id }
                        ) { card ->

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCardId = card.id
                                    }
                            ) {

                                Box {

                                    AsyncImage(
                                        model = card.image?.let {
                                            "$it/high.png"
                                        },
                                        contentDescription = card.name,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.72f)
                                    )

                                    Surface(
                                        color = if (card.id in ownedCardIds) {
                                            Color(0xFF2E7D32)
                                        } else {
                                            Color(0xFFC62828)
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                    ) {

                                        Text(
                                            text = if (card.id in ownedCardIds) {
                                                "POSSÉDÉE"
                                            } else {
                                                "MANQUANTE"
                                            },
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(
                                                horizontal = 6.dp,
                                                vertical = 4.dp
                                            )
                                        )
                                    }
                                }

                                Text(
                                    text = card.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "#${card.localId}",
                                    color = Color.LightGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}