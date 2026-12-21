package com.pokescan.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import androidx.camera.view.transform.OutputTransform
import androidx.camera.view.TransformExperimental
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pokescan.app.scanner.CardOcrParser
import com.pokescan.app.data.repository.CardSearchRepository
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay
import android.util.Size
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy


@OptIn(ExperimentalGetImage::class, TransformExperimental::class)
@Composable
fun ScannerScreen(modifier: Modifier = Modifier) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var previewViewRef by remember {
        mutableStateOf<PreviewView?>(null)
    }

    var previewTransform by remember {
        mutableStateOf<OutputTransform?>(null)
    }

    var cardFrameBounds by remember {
        mutableStateOf<RectF?>(null)
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var detectedText by remember { mutableStateOf("") }
    var detectedSetCode by remember { mutableStateOf<String?>(null) }

    // Bitmap utilisé uniquement pour l'aperçu visuel.
    var mewPreviewBitmap by remember {
        mutableStateOf<Bitmap?>(null)
    }

    var searchStatus by remember {
        mutableStateOf("En attente d'une carte...")
    }

    var matchedCard by remember {
        mutableStateOf<com.pokescan.app.data.model.PokemonCardDetails?>(null)
    }

    val cardInfo = remember(detectedText) {
        CardOcrParser.parse(detectedText)
    }

    val searchRepository = remember {
        CardSearchRepository()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val recognizer = remember {
        TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )
    }

    val cameraExecutor = remember {
        Executors.newSingleThreadExecutor()
    }

    val imageTransformFactory = remember {
        ImageProxyTransformFactory().apply {
            setUsingCropRect(true)
            setUsingRotationDegrees(true)
        }
    }

    // Limite l'actualisation de l'aperçu à environ une fois par seconde.
    val lastPreviewUpdate = remember {
        AtomicLong(0L)
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(detectedText, detectedSetCode) {

        if (detectedText.isBlank()) {
            searchStatus = "En attente du texte OCR..."
            matchedCard = null
            return@LaunchedEffect
        }

        delay(1200)

        val info = CardOcrParser.parse(detectedText)
        val number = info.cardNumber

        if (number.isNullOrBlank()) {
            searchStatus = "Numéro de carte non détecté."
            matchedCard = null
            return@LaunchedEffect
        }

        searchStatus = if (detectedSetCode != null) {
            "Carte détectée : $detectedSetCode $number/${info.totalCards}"
        } else {
            "Numéro détecté : $number — extension à identifier."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recognizer.close()
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        if (hasCameraPermission) {

            AndroidView(
                factory = { ctx ->

                    val previewView = PreviewView(ctx)
                    previewViewRef = previewView

                    previewView.postDelayed({

                        previewTransform = previewView.outputTransform

                        android.util.Log.d(
                            "POKESCAN_CAMERA",
                            "Transformation disponible : ${previewTransform != null}"
                        )

                    }, 1500)

                    val cameraProviderFuture =
                        ProcessCameraProvider.getInstance(ctx)

                    cameraProviderFuture.addListener({

                        val cameraProvider = cameraProviderFuture.get()

                        val preview = Preview.Builder()
                            .build()
                            .also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }

                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(1920, 1440),
                                    ResolutionStrategy
                                        .FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            )
                            .build()

                        val imageAnalysis = ImageAnalysis.Builder()
                            .setResolutionSelector(resolutionSelector)
                            .setBackpressureStrategy(
                                ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                            )
                            .build()

                        val isProcessing = AtomicBoolean(false)

                        imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            android.util.Log.d(
                                "POKESCAN_CAMERA",
                                "Résolution analyse : ${imageProxy.width} x ${imageProxy.height}"
                            )
                            val mediaImage = imageProxy.image

                            if (
                                mediaImage == null ||
                                !isProcessing.compareAndSet(false, true)
                            ) {
                                imageProxy.close()
                            } else {

                                try {

                                    val currentTransform = previewTransform
                                    val currentFrame = cardFrameBounds

                                    var mewBitmap: Bitmap? = null

                                    if (
                                        currentTransform != null &&
                                        currentFrame != null
                                    ) {

                                        val imageTransform =
                                            imageTransformFactory.getOutputTransform(
                                                imageProxy
                                            )

                                        val coordinateTransform =
                                            CoordinateTransform(
                                                currentTransform,
                                                imageTransform
                                            )

                                        val mewRect = RectF(
                                            currentFrame.left +
                                                    currentFrame.width() * 0.05f,
                                            currentFrame.top +
                                                    currentFrame.height() * 0.92f,
                                            currentFrame.left +
                                                    currentFrame.width() * 0.25f,
                                            currentFrame.top +
                                                    currentFrame.height() * 0.99f
                                        )

                                        coordinateTransform.mapRect(mewRect)

                                        android.util.Log.d(
                                            "POKESCAN_CAMERA",
                                            "Zone MEW : $mewRect"
                                        )

                                        // Conversion YUV vers RGB.
                                        val originalBitmap =
                                            imageProxy.toBitmap()

                                        // Application de la rotation caméra.
                                        val matrix = Matrix().apply {
                                            postRotate(
                                                imageProxy.imageInfo.rotationDegrees.toFloat()
                                            )
                                        }

                                        val rotatedBitmap =
                                            Bitmap.createBitmap(
                                                originalBitmap,
                                                0,
                                                0,
                                                originalBitmap.width,
                                                originalBitmap.height,
                                                matrix,
                                                true
                                            )

                                        if (rotatedBitmap !== originalBitmap) {
                                            originalBitmap.recycle()
                                        }

                                        // Limiter le rectangle aux dimensions du bitmap.
                                        val left = mewRect.left
                                            .toInt()
                                            .coerceIn(0, rotatedBitmap.width - 1)

                                        val top = mewRect.top
                                            .toInt()
                                            .coerceIn(0, rotatedBitmap.height - 1)

                                        val right = mewRect.right
                                            .toInt()
                                            .coerceIn(left + 1, rotatedBitmap.width)

                                        val bottom = mewRect.bottom
                                            .toInt()
                                            .coerceIn(top + 1, rotatedBitmap.height)

                                        // Découpage de la zone d'extension.
                                        val croppedBitmap = Bitmap.createBitmap(
                                            rotatedBitmap,
                                            left,
                                            top,
                                            right - left,
                                            bottom - top
                                        )

                                        if (croppedBitmap !== rotatedBitmap) {
                                            rotatedBitmap.recycle()
                                        }

                                        // Agrandissement x5.
                                        mewBitmap = Bitmap.createScaledBitmap(
                                            croppedBitmap,
                                            croppedBitmap.width * 5,
                                            croppedBitmap.height * 5,
                                            true
                                        )

                                        if (mewBitmap !== croppedBitmap) {
                                            croppedBitmap.recycle()
                                        }

                                        android.util.Log.d(
                                            "POKESCAN_CAMERA",
                                            "Crop MEW : ${mewBitmap?.width} x ${mewBitmap?.height}"
                                        )

                                        // Création d'une copie pour l'aperçu.
                                        val now = System.currentTimeMillis()

                                        if (
                                            now - lastPreviewUpdate.get() >= 1000L &&
                                            lastPreviewUpdate.compareAndSet(
                                                lastPreviewUpdate.get(),
                                                now
                                            )
                                        ) {

                                            val previewCopy =
                                                mewBitmap?.copy(
                                                    Bitmap.Config.ARGB_8888,
                                                    false
                                                )

                                            if (previewCopy != null) {
                                                ContextCompat.getMainExecutor(context).execute {
                                                    mewPreviewBitmap = previewCopy
                                                }
                                            }
                                        }
                                    }

                                    // Premier OCR : image complète.
                                    val fullImage = InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )

                                    recognizer.process(fullImage)
                                        .addOnSuccessListener { result ->

                                            val text = result.text.trim()

                                            if (text.isNotEmpty()) {

                                                val info =
                                                    CardOcrParser.parse(text)

                                                if (
                                                    info.cardNumber != null &&
                                                    info.totalCards != null
                                                ) {
                                                    detectedText = text
                                                }
                                            }
                                        }
                                        .addOnCompleteListener {

                                            val crop = mewBitmap

                                            if (crop == null) {
                                                imageProxy.close()
                                                isProcessing.set(false)
                                            } else {

                                                // Deuxième OCR : zone d'extension.
                                                val cropImage =
                                                    InputImage.fromBitmap(
                                                        crop,
                                                        0
                                                    )

                                                recognizer.process(cropImage)
                                                    .addOnSuccessListener { result ->

                                                        val extensionText =
                                                            result.text.trim()

                                                        android.util.Log.d(
                                                            "POKESCAN_OCR",
                                                            "OCR EXTENSION : $extensionText"
                                                        )

                                                        val possibleCode =
                                                            Regex(
                                                                """\b(MEW|SV\d*|SWSH\d*|SM\d*|XY\d*)\b""",
                                                                RegexOption.IGNORE_CASE
                                                            ).find(extensionText)

                                                        detectedSetCode =
                                                            possibleCode
                                                                ?.value
                                                                ?.uppercase()
                                                    }
                                                    .addOnCompleteListener {

                                                        crop.recycle()
                                                        imageProxy.close()
                                                        isProcessing.set(false)
                                                    }
                                            }
                                        }

                                } catch (e: Exception) {

                                    android.util.Log.e(
                                        "POKESCAN_CAMERA",
                                        "Erreur traitement image",
                                        e
                                    )

                                    imageProxy.close()
                                    isProcessing.set(false)
                                }
                            }
                        }

                        try {

                            cameraProvider.unbindAll()

                            val camera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )

                            // Activation de l'autofocus continu.
                            val cameraControl = camera.cameraControl

                            val cameraInfo = camera.cameraInfo

                            val focusMeteringAction =
                                androidx.camera.core.FocusMeteringAction.Builder(
                                    previewView.meteringPointFactory.createPoint(
                                        previewView.width / 2f,
                                        previewView.height / 2f
                                    )
                                )
                                    .setAutoCancelDuration(
                                        5,
                                        java.util.concurrent.TimeUnit.SECONDS
                                    )
                                    .build()

                            cameraControl.startFocusAndMetering(focusMeteringAction)

                            android.util.Log.d(
                                "POKESCAN_CAMERA",
                                "Autofocus central activé"
                            )

                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                    }, ContextCompat.getMainExecutor(ctx))

                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // Cadre de positionnement de la carte.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp)
                    .fillMaxWidth(0.78f)
                    .aspectRatio(63f / 88f)
                    .onGloballyPositioned { coordinates ->

                        val bounds = coordinates.boundsInWindow()
                        val previewView = previewViewRef

                        if (previewView != null) {

                            val location = IntArray(2)
                            previewView.getLocationInWindow(location)

                            cardFrameBounds = RectF(
                                bounds.left - location[0],
                                bounds.top - location[1],
                                bounds.right - location[0],
                                bounds.bottom - location[1]
                            )
                        }
                    }
                    .border(
                        width = 3.dp,
                        color = Color(0xFFFFCB05),
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {

                Text(
                    text = "Placez votre carte dans le cadre",
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp),
                    style = MaterialTheme.typography.labelLarge
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .background(
                            Color.Black.copy(alpha = 0.75f),
                            RoundedCornerShape(6.dp)
                        )
                        .border(
                            1.dp,
                            Color(0xFFFFCB05),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {

                    Text(
                        text = "EXTENSION",
                        color = Color(0xFFFFCB05),
                        style = MaterialTheme.typography.labelSmall
                    )

                    Text(
                        text = "MEW 111/165",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Panneau OCR.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.40f)
                    .background(Color.Black.copy(alpha = 0.92f))
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {

                Text(
                    text = "RECONNAISSANCE OCR",
                    color = Color(0xFFFFCB05),
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Nom : Non utilisé",
                    color = Color.LightGray
                )

                Text(
                    text = "Numéro : ${cardInfo.cardNumber ?: "Recherche..."}",
                    color = Color.White
                )

                Text(
                    text = "Extension : ${detectedSetCode ?: "Recherche..."}",
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = Color.Gray)

                Spacer(modifier = Modifier.height(12.dp))

                // Aperçu du recadrage envoyé au deuxième OCR.
                Text(
                    text = "APERÇU DU RECADRAGE MEW",
                    color = Color(0xFFFFCB05),
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(
                            Color(0xFF252525),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            Color(0xFFFFCB05),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {

                    val bitmap = mewPreviewBitmap

                    if (bitmap != null) {

                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Zone recadrée pour la reconnaissance de l'extension",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )

                    } else {

                        Text(
                            text = "En attente du recadrage...",
                            color = Color.LightGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = Color.Gray)

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "RECHERCHE TCGDEX",
                    color = Color(0xFFFFCB05),
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = searchStatus,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                matchedCard?.let { card ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF202635)
                        )
                    ) {

                        Column(modifier = Modifier.padding(16.dp)) {

                            Text(
                                text = card.name,
                                color = Color(0xFFFFCB05),
                                style = MaterialTheme.typography.titleLarge
                            )

                            Text(
                                text = "Numéro : ${card.localId}",
                                color = Color.White
                            )

                            Text(
                                text = "ID TCGdex : ${card.id}",
                                color = Color.LightGray
                            )

                            Text(
                                text = "Rareté : ${card.rarity ?: "Inconnue"}",
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = Color.Gray)

                Text(
                    text = "TEXTE COMPLET DÉTECTÉ",
                    color = Color(0xFFFFCB05),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    text = detectedText.ifEmpty {
                        "En attente de texte..."
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

        } else {

            Button(
                onClick = {
                    permissionLauncher.launch(
                        Manifest.permission.CAMERA
                    )
                }
            ) {
                Text("Autoriser la caméra")
            }
        }
    }
}