package com.pokescan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.pokescan.app.data.api.TCGdexApi
import com.pokescan.app.data.model.PokemonCardDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CardDetailScreen(
    cardId: String,
    isOwned: Boolean,
    onToggleOwned: () -> Unit,
    onBack: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null
) {
    var card by remember {
        mutableStateOf<PokemonCardDetails?>(null)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var showZoom by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(cardId) {
        loading = true
        error = null
        card = null
        showZoom = false

        try {
            card = withContext(Dispatchers.IO) {
                TCGdexApi.service.getCard(cardId)
            }
        } catch (e: Exception) {
            error = e.message ?: "Erreur inconnue"
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .pointerInput(cardId, showZoom) {

                if (!showZoom) {

                    var totalDrag = 0f

                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount
                        },
                        onDragEnd = {

                            val threshold = 80.dp.toPx()

                            when {
                                totalDrag < -threshold -> {
                                    onNext?.invoke()
                                }

                                totalDrag > threshold -> {
                                    onPrevious?.invoke()
                                }
                            }

                            totalDrag = 0f
                        },
                        onDragCancel = {
                            totalDrag = 0f
                        }
                    )
                }
            }
    ) {

        TextButton(onClick = onBack) {
            Text("← Retour")
        }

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

            card != null -> {

                val pokemon = card!!

                Text(
                    text = pokemon.name,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                AsyncImage(
                    model = pokemon.image?.let { "$it/high.png" },
                    contentDescription = "Agrandir ${pokemon.name}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .clickable {
                            showZoom = true
                        }
                )

                Text(
                    text = "Appuie sur la carte pour zoomer",
                    color = Color.LightGray,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onToggleOwned,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOwned) {
                            Color(0xFFC62828)
                        } else {
                            Color(0xFF2E7D32)
                        }
                    )
                ) {
                    Text(
                        text = if (isOwned) {
                            "RETIRER DE MA COLLECTION"
                        } else {
                            "AJOUTER À MA COLLECTION"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Informations",
                    color = Color(0xFFFFCB05),
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                DetailRow("ID", pokemon.id)
                DetailRow("Numéro", pokemon.localId)
                DetailRow("Catégorie", pokemon.category)
                DetailRow("Rareté", pokemon.rarity)
                DetailRow("PV", pokemon.hp?.toString())
                DetailRow("Types", pokemon.types?.joinToString(", "))
                DetailRow("Stade", pokemon.stage)
                DetailRow("Évolue de", pokemon.evolveFrom)
                DetailRow("Illustrateur", pokemon.illustrator)

                pokemon.description?.let {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Description",
                        color = Color(0xFFFFCB05),
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = it,
                        color = Color.White
                    )
                }

                pokemon.attacks?.forEach { attack ->

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = attack.name ?: "Attaque",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Coût : ${attack.cost?.joinToString(", ") ?: "-"}",
                        color = Color.LightGray
                    )

                    Text(
                        text = "Dégâts : ${attack.damage ?: "-"}",
                        color = Color.LightGray
                    )

                    attack.effect?.let {
                        Text(
                            text = it,
                            color = Color.LightGray
                        )
                    }
                }

                if (showZoom && pokemon.image != null) {
                    ZoomableCardImage(
                        imageUrl = "${pokemon.image}/high.png",
                        cardName = pokemon.name,
                        onClose = {
                            showZoom = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableCardImage(
    imageUrl: String,
    cardName: String,
    onClose: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {

            AsyncImage(
                model = imageUrl,
                contentDescription = cardName,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .aspectRatio(0.72f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->

                            val newScale = (scale * zoom)
                                .coerceIn(1f, 5f)

                            scale = newScale

                            if (scale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
            )

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .background(
                        Color.DarkGray,
                        shape = MaterialTheme.shapes.large
                    )
            ) {
                Text(
                    text = "✕",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Text(
                text = "Pince pour zoomer • Double-tap pour agrandir",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String?
) {
    if (value != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = "$label : ",
                color = Color.LightGray,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = value,
                color = Color.White
            )
        }
    }
}