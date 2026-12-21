package com.pokescan.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.pokescan.app.data.api.TCGdexApi
import com.pokescan.app.data.model.PokemonCardDetails
import com.pokescan.app.data.model.PokemonSet
import com.pokescan.app.data.model.PokemonSetDetails
import com.pokescan.app.data.model.PokemonCard
import com.pokescan.app.data.repository.CollectionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CollectionScreen() {

    val context = LocalContext.current

    val repository = remember {
        CollectionRepository(context)
    }

    var ownedCardIds by remember {
        mutableStateOf(repository.getOwnedCardIds())
    }

    var cards by remember {
        mutableStateOf<List<PokemonCardDetails>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var selectedSetId by remember {
        mutableStateOf<String?>(null)
    }

    var selectedCardId by remember {
        mutableStateOf<String?>(null)
    }

    var selectedSetDetails by remember {
        mutableStateOf<PokemonSetDetails?>(null)
    }

    var loadingSet by remember {
        mutableStateOf(false)
    }

    var showOnlyOwned by remember {
        mutableStateOf(false)
    }

    var progressExpanded by remember {
        mutableStateOf(false)
    }

    var sortMode by remember {
        mutableStateOf("Progression")
    }

    var sortMenuExpanded by remember {
        mutableStateOf(false)
    }

    // Chargement des cartes possédées
    LaunchedEffect(Unit) {

        loading = true

        try {
            cards = withContext(Dispatchers.IO) {

                ownedCardIds.mapNotNull { cardId ->
                    try {
                        TCGdexApi.service.getCard(cardId)
                    } catch (e: Exception) {
                        null
                    }
                }
            }

        } catch (e: Exception) {
            error = e.message ?: "Erreur inconnue"
        } finally {
            loading = false
        }
    }

    // Chargement des cartes d'une extension
    LaunchedEffect(selectedSetId) {

        val setId = selectedSetId

        if (setId != null) {

            loadingSet = true
            selectedSetDetails = null
            showOnlyOwned = false
            progressExpanded = false

            try {
                selectedSetDetails = withContext(Dispatchers.IO) {
                    TCGdexApi.service.getSet(setId)
                }
            } catch (e: Exception) {
                error = e.message ?: "Impossible de charger l'extension"
            } finally {
                loadingSet = false
            }

        } else {
            selectedSetDetails = null
        }
    }

    // Fiche détaillée d'une carte
    selectedCardId?.let { cardId ->

        CardDetailScreen(
            cardId = cardId,
            isOwned = cardId in ownedCardIds,
            onToggleOwned = {

                val updated = repository.setOwned(
                    cardId,
                    cardId !in ownedCardIds
                )

                ownedCardIds = updated

                if (cardId !in updated) {
                    cards = cards.filterNot { it.id == cardId }
                } else {
                    // Recharger la carte ajoutée à la collection
                    // pour mettre à jour ses informations.
                    cards = cards
                }
            },
            onBack = {
                selectedCardId = null
            }
        )

        return
    }

    // Écran d'une extension
    selectedSetId?.let { setId ->

        val setCards = selectedSetDetails?.cards.orEmpty()
            .sortedWith(
                compareBy<PokemonCard> {
                    it.localId.toIntOrNull() ?: Int.MAX_VALUE
                }.thenBy {
                    it.localId
                }
            )

        val ownedSetCards = setCards.filter {
            it.id in ownedCardIds
        }

        val visibleCards = if (showOnlyOwned) {
            ownedSetCards
        } else {
            setCards
        }

        // Nombre de cartes officielles selon les informations TCGdex
        val officialCount = cards
            .firstOrNull { it.set?.id == setId }
            ?.set?.cardCount?.official ?: 0

        val totalCount = setCards.size

        val secretCount = (totalCount - officialCount).coerceAtLeast(0)

        val ownedSecret = ownedSetCards.count { card ->
            card.localId.toIntOrNull()?.let {
                it > officialCount
            } ?: false
        }

        val ownedOfficial = ownedSetCards.size - ownedSecret

        val officialProgress =
            if (officialCount > 0) {
                ownedOfficial.toFloat() / officialCount
            } else {
                0f
            }

        val secretProgress =
            if (secretCount > 0) {
                ownedSecret.toFloat() / secretCount
            } else {
                0f
            }

        val totalProgress =
            if (totalCount > 0) {
                ownedSetCards.size.toFloat() / totalCount
            } else {
                0f
            }

        val percentage = (totalProgress * 100).toInt()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {

            TextButton(
                onClick = {
                    selectedSetId = null
                }
            ) {
                Text("← Retour")
            }

            Text(
                text = selectedSetDetails?.name ?: setId,
                color = Color(0xFFFFCB05),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            if (loadingSet) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFFFFCB05)
                    )
                }

            } else {

                Text(
                    text = "${ownedSetCards.size} / $totalCount cartes possédées",
                    color = Color.LightGray
                )

                // Progression compacte et repliable
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            progressExpanded = !progressExpanded
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "$percentage % — ${ownedSetCards.size} / $totalCount cartes",
                        color = Color(0xFFFFCB05),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = if (progressExpanded) "▲" else "▼",
                        color = Color.LightGray
                    )
                }

                // Détail des trois progressions
                if (progressExpanded) {

                    Text(
                        text = "Cartes officielles : $ownedOfficial / $officialCount",
                        color = Color.White
                    )

                    LinearProgressIndicator(
                        progress = {
                            officialProgress.coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFFFCB05),
                        trackColor = Color(0xFF414B60)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Cartes secrètes : $ownedSecret / $secretCount",
                        color = Color.White
                    )

                    LinearProgressIndicator(
                        progress = {
                            secretProgress.coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF9C6ADE),
                        trackColor = Color(0xFF414B60)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Collection complète : ${ownedSetCards.size} / $totalCount",
                        color = Color.White
                    )

                    LinearProgressIndicator(
                        progress = {
                            totalProgress.coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF4CAF50),
                        trackColor = Color(0xFF414B60)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Filtres
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    FilterChip(
                        selected = !showOnlyOwned,
                        onClick = {
                            showOnlyOwned = false
                        },
                        label = {
                            Text("Toutes (${setCards.size})")
                        }
                    )

                    FilterChip(
                        selected = showOnlyOwned,
                        onClick = {
                            showOnlyOwned = true
                        },
                        label = {
                            Text("Possédées (${ownedSetCards.size})")
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Grille des cartes
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 140.dp)
                ) {

                    items(
                        items = visibleCards,
                        key = { card -> card.id }
                    ) { card ->

                        val isOwned = card.id in ownedCardIds

                        Column(
                            modifier = Modifier.clickable {
                                selectedCardId = card.id
                            }
                        ) {

                            AsyncImage(
                                model = card.image?.let {
                                    "$it/high.png"
                                },
                                contentDescription = card.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.72f)
                                    .then(
                                        if (isOwned) {
                                            Modifier
                                        } else {
                                            Modifier
                                                .blur(12.dp)
                                                .graphicsLayer {
                                                    alpha = 0.12f
                                                }
                                        }
                                    )
                            )

                            Text(
                                text = card.name,
                                color = if (isOwned) {
                                    Color.White
                                } else {
                                    Color.DarkGray
                                },
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "#${card.localId}",
                                color = if (isOwned) {
                                    Color.LightGray
                                } else {
                                    Color.DarkGray
                                }
                            )
                        }
                    }
                }
            }
        }

        return
    }

    // Regroupement des extensions possédées
    val setGroups = cards
        .filter { it.set != null }
        .groupBy { it.set!!.id }
        .mapNotNull { (_, setCards) ->

            val set = setCards.first().set
                ?: return@mapNotNull null

            set to setCards
        }
        .let { groups ->

            when (sortMode) {

                "Alphabétique" ->
                    groups.sortedBy {
                        it.first.name
                    }

                "Cartes possédées" ->
                    groups.sortedByDescending {
                        it.second.size
                    }

                else ->
                    groups.sortedByDescending { (set, ownedCards) ->

                        val total = set.cardCount?.total ?: 0

                        if (total > 0) {
                            ownedCards.size.toFloat() / total
                        } else {
                            0f
                        }
                    }
            }
        }

    val totalCards = ownedCardIds.size
    val totalSets = setGroups.size

    // Écran principal de la collection
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = "MA COLLECTION",
            color = Color(0xFFFFCB05),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF202635)
            )
        ) {

            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Text(
                    text = "$totalCards",
                    color = Color(0xFFFFCB05),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Cartes possédées",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "$totalSets extensions collectionnées",
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "MES EXTENSIONS",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Box {

            TextButton(
                onClick = {
                    sortMenuExpanded = true
                }
            ) {
                Text(
                    text = "Trier : $sortMode ▼",
                    color = Color(0xFFFFCB05)
                )
            }

            DropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = {
                    sortMenuExpanded = false
                }
            ) {

                listOf(
                    "Progression",
                    "Alphabétique",
                    "Cartes possédées"
                ).forEach { mode ->

                    DropdownMenuItem(
                        text = {
                            Text(mode)
                        },
                        onClick = {
                            sortMode = mode
                            sortMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {

            loading -> {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFFFFCB05)
                    )
                }
            }

            error != null -> {

                Text(
                    text = "Erreur : $error",
                    color = Color.Red
                )
            }

            ownedCardIds.isEmpty() -> {

                Text(
                    text = "Ta collection est vide.",
                    color = Color.LightGray
                )
            }

            setGroups.isEmpty() -> {

                Text(
                    text = "Impossible de récupérer les extensions des cartes.",
                    color = Color.LightGray
                )
            }

            else -> {

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    items(
                        items = setGroups,
                        key = {
                            it.first.id
                        }
                    ) { (set, setCards) ->

                        SetCollectionCard(
                            set = set,
                            ownedCount = setCards.size,
                            onClick = {
                                selectedSetId = set.id
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetCollectionCard(
    set: PokemonSet,
    ownedCount: Int,
    onClick: () -> Unit
) {

    val total = set.cardCount?.total ?: 0

    val progress = if (total > 0) {
        (ownedCount.toFloat() / total).coerceIn(0f, 1f)
    } else {
        0f
    }

    val percentage = (progress * 100).toInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            },
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF202635)
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            AsyncImage(
                model = set.logo?.let {
                    if (it.endsWith(".png")) it else "$it.png"
                },
                contentDescription = set.name,
                modifier = Modifier.size(85.dp, 60.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = set.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "$ownedCount / $total cartes",
                    color = Color.LightGray,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = {
                        progress
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFFCB05),
                    trackColor = Color(0xFF414B60)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "$percentage %",
                    color = Color(0xFFFFCB05),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}