package com.pokescan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokescan.app.ui.screens.CatalogScreen
import androidx.compose.foundation.clickable
import com.pokescan.app.ui.screens.CollectionScreen
import com.pokescan.app.ui.screens.ScannerScreen


private val DarkBackground = Color(0xFF10131C)
private val CardBackground = Color(0xFF202635)
private val PokemonYellow = Color(0xFFFFCB05)
private val TextWhite = Color(0xFFF5F5F5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PokéScanApp()
        }
    }
}

@Composable
fun PokéScanApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = PokemonYellow,
            background = DarkBackground,
            surface = CardBackground
        )
    ) {
        Scaffold(
            containerColor = DarkBackground,
            bottomBar = {
                NavigationBar(
                    containerColor = CardBackground
                ) {
                    val tabs = listOf(
                        "Accueil" to Icons.Default.Home,
                        "Scanner" to Icons.Default.CameraAlt,
                        "Collection" to Icons.Default.Collections,
                        "Catalogue" to Icons.Default.Style
                    )

                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(tab.second, contentDescription = tab.first)
                            },
                            label = { Text(tab.first) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PokemonYellow,
                                selectedTextColor = PokemonYellow,
                                indicatorColor = Color(0xFF414B60),
                                unselectedIconColor = Color.LightGray,
                                unselectedTextColor = Color.LightGray
                            )
                        )
                    }
                }
            }
        ) { padding ->

            when (selectedTab) {
                0 -> HomeScreen(
                    modifier = Modifier.padding(padding),
                    onNavigate = { selectedTab = it }
                )
                1 -> ScannerScreen(
                    modifier = Modifier.padding(padding)
                )
                2 -> CollectionScreen()
                3 -> CatalogScreen()
            }
        }
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onNavigate: (Int) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            text = "PokéScan",
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = PokemonYellow
        )

        Text(
            text = "Ton univers Pokémon TCG",
            color = Color.LightGray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(35.dp))

        Text(
            text = "Bienvenue !",
            color = TextWhite,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = CardBackground
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = PokemonYellow,
                    modifier = Modifier.size(55.dp)
                )

                Spacer(modifier = Modifier.height(15.dp))

                Text(
                    text = "Scanner une carte",
                    color = TextWhite,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Identifie tes cartes Pokémon en quelques secondes.",
                    color = Color.LightGray,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onNavigate(1) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PokemonYellow,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "COMMENCER",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(25.dp))

        Text(
            text = "Accès rapide",
            color = TextWhite,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(15.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickCard(
                "Ma collection",
                Icons.Default.Collections,
                Modifier.weight(1f),
                onClick = { onNavigate(2) }
            )

            QuickCard(
                "Catalogue",
                Icons.Default.Style,
                Modifier.weight(1f),
                onClick = { onNavigate(3) }
            )
        }
    }
}

@Composable
fun QuickCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(120.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = CardBackground
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = PokemonYellow,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(title, color = TextWhite)
        }
    }
}

@Composable
fun SimpleScreen(title: String, description: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            color = PokemonYellow,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(description, color = TextWhite)
    }
}
