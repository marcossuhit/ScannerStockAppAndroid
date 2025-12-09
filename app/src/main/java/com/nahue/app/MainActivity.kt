package com.nahue.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.core.CameraSelector
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.nahue.app.R
import com.nahue.app.article.ArticleViewModel
import com.nahue.app.model.Article
import com.nahue.app.ui.theme.NahueAppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()
    private val articleViewModel: ArticleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val signInOptions = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestIdToken(getString(R.string.default_web_client_id))
            .build()
        val client = GoogleSignIn.getClient(this, signInOptions)

        authViewModel.configure(client)
        authViewModel.restoreLastSignedAccount(GoogleSignIn.getLastSignedInAccount(this))

        setContent {
            val state by authViewModel.uiState.collectAsState()
            val articles by articleViewModel.articles.collectAsState()
            NahueAppTheme {
                AppBackground {
                    val launcher = rememberLauncherForActivityResult(
                        ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                        authViewModel.handleSignInResult(task)
                    }
                    LoginScreen(
                        state = state,
                        onSignIn = { launcher.launch(authViewModel.signInIntent()) },
                        onSignOut = { authViewModel.signOut() },
                        articles = articles,
                        onSaveArticle = { id, barcode, name, description, stock, price, price24h ->
                            articleViewModel.saveArticle(
                                id = id,
                                barcode = barcode,
                                name = name,
                                description = description,
                                stock = stock,
                                price = price,
                                price24Hours = price24h
                            )
                        },
                        onDeleteArticle = { articleViewModel.deleteArticle(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginScreen(
    state: AuthUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    articles: List<Article>,
    onSaveArticle: (Long?, String, String, String, Int, Double, Double) -> Unit,
    onDeleteArticle: (Long) -> Unit
) {
    when (state) {
        AuthUiState.Loading -> CenteredLoader()
        AuthUiState.SignedOut -> SignedOutContent(onSignIn = onSignIn)
        is AuthUiState.SignedIn -> {
            val displayName = state.user.displayName ?: state.user.email
            SignedInHome(
                displayName = displayName,
                onSignOut = onSignOut,
                articles = articles,
                onSaveArticle = onSaveArticle,
                onDeleteArticle = onDeleteArticle
            )
        }
        is AuthUiState.Error -> SignInError(message = state.message, onRetry = onSignIn)
    }
}

@Composable
private fun CenteredLoader() {
    AuthBackground {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
    }
}

@Composable
private fun SignedOutContent(onSignIn: () -> Unit) {
    AuthBackground {
        LoginCard(
            title = "Bienvenido",
            description = "Inicia sesión con tu cuenta de Google para comenzar a registrar artículos.",
            primaryActionLabel = "Continuar",
            onPrimaryAction = onSignIn
        )
    }
}

@Composable
private fun SignInError(message: String, onRetry: () -> Unit) {
    AuthBackground {
        LoginCard(
            title = "No pudimos iniciar sesión",
            description = message.ifBlank { "Inténtalo de nuevo en unos segundos." },
            primaryActionLabel = "Reintentar",
            onPrimaryAction = onRetry
        )
    }
}

private enum class HomeDestination { Home, Scanner, Saved, Cart }

private data class CartLine(
    val article: Article,
    val barcode: String,
    val quantity: Int
)

private enum class ArticleFormMode { New, AttachExisting }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignedInHome(
    displayName: String?,
    onSignOut: () -> Unit,
    articles: List<Article>,
    onSaveArticle: (Long?, String, String, String, Int, Double, Double) -> Unit,
    onDeleteArticle: (Long) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var destination by rememberSaveable { mutableStateOf(HomeDestination.Home) }
    var scannerEnabled by rememberSaveable { mutableStateOf(false) }
    var recentlySavedName by rememberSaveable { mutableStateOf<String?>(null) }
    var manualEditArticle by remember { mutableStateOf<Article?>(null) }
    var savedSearchQuery by rememberSaveable { mutableStateOf("") }
    val cartLines = remember { mutableStateListOf<CartLine>() }
    var cartScannerEnabled by rememberSaveable { mutableStateOf(false) }
    var cartInfoMessage by remember { mutableStateOf<String?>(null) }
    var cartErrorMessage by remember { mutableStateOf<String?>(null) }
    var lastCartBarcode by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val filteredArticles = remember(articles, savedSearchQuery) {
        if (savedSearchQuery.isBlank()) {
            articles
        } else {
            val normalized = savedSearchQuery.trim().lowercase()
            articles.filter { article ->
                article.name.lowercase().contains(normalized) ||
                    article.description.lowercase().contains(normalized) ||
                    article.codes.any { code -> code.code.lowercase().contains(normalized) }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Menú principal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                NavigationDrawerItem(
                    label = { Text(text = "Inicio") },
                    selected = destination == HomeDestination.Home,
                    onClick = {
                        destination = HomeDestination.Home
                        scannerEnabled = false
                        cartScannerEnabled = false
                        manualEditArticle = null
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    label = { Text(text = "Agregar artículo") },
                    selected = destination == HomeDestination.Scanner,
                    onClick = {
                        destination = HomeDestination.Scanner
                        scannerEnabled = true
                        cartScannerEnabled = false
                        recentlySavedName = null
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    label = { Text(text = "Artículos guardados") },
                    selected = destination == HomeDestination.Saved,
                    onClick = {
                        destination = HomeDestination.Saved
                        scannerEnabled = false
                        cartScannerEnabled = false
                        recentlySavedName = null
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    label = { Text(text = "Carrito de ventas") },
                    selected = destination == HomeDestination.Cart,
                    onClick = {
                        destination = HomeDestination.Cart
                        scannerEnabled = false
                        cartScannerEnabled = true
                        recentlySavedName = null
                        scope.launch { drawerState.close() }
                    }
                )
                NavigationDrawerItem(
                    label = { Text(text = "Cerrar sesión") },
                    selected = false,
                    onClick = {
                        destination = HomeDestination.Home
                        scannerEnabled = false
                        cartScannerEnabled = false
                        recentlySavedName = null
                        manualEditArticle = null
                        savedSearchQuery = ""
                        cartLines.clear()
                        cartInfoMessage = null
                        cartErrorMessage = null
                        lastCartBarcode = null
                        scope.launch {
                            drawerState.close()
                            onSignOut()
                        }
                    }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = "RINGKO APP") },
                    colors = TopAppBarDefaults.topAppBarColors(),
                    navigationIcon = {
                        IconButton(onClick = openDrawer) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Abrir menú"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        destination = HomeDestination.Scanner
                        scannerEnabled = true
                        cartScannerEnabled = false
                        manualEditArticle = null
                        recentlySavedName = null
                        scope.launch { drawerState.close() }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Agregar artículo"
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.End,
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Bienvenido${displayName?.let { ", $it" } ?: ""}!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(24.dp))
                when (destination) {
                    HomeDestination.Home -> HomeScreen(
                        lastSavedMessage = recentlySavedName,
                        onAddArticle = {
                            destination = HomeDestination.Scanner
                            scannerEnabled = true
                            cartScannerEnabled = false
                            recentlySavedName = null
                            manualEditArticle = null
                        },
                        onViewSaved = {
                            destination = HomeDestination.Saved
                            scannerEnabled = false
                            cartScannerEnabled = false
                        },
                        onOpenCart = {
                            destination = HomeDestination.Cart
                            scannerEnabled = false
                            cartScannerEnabled = true
                        },
                        onSignOutClick = {
                            destination = HomeDestination.Home
                            scannerEnabled = false
                            cartScannerEnabled = false
                            recentlySavedName = null
                            manualEditArticle = null
                            savedSearchQuery = ""
                            cartLines.clear()
                            cartInfoMessage = null
                            cartErrorMessage = null
                            lastCartBarcode = null
                            onSignOut()
                        }
                    )
                    HomeDestination.Scanner -> AddArticleContent(
                        active = scannerEnabled,
                        articles = articles,
                        manualArticle = manualEditArticle,
                        onManualArticleConsumed = { manualEditArticle = null },
                        onOpenDrawer = openDrawer,
                        onBackToHome = {
                            destination = HomeDestination.Home
                            scannerEnabled = false
                            cartScannerEnabled = false
                        },
                        onSaveArticle = onSaveArticle,
                        onArticleSaved = { savedName ->
                            recentlySavedName = if (!savedName.isNullOrBlank()) {
                                "Artículo \"$savedName\" guardado."
                            } else {
                                "Artículo guardado."
                            }
                            destination = HomeDestination.Home
                            scannerEnabled = false
                        }
                    )
                    HomeDestination.Saved -> SavedArticlesContent(
                        articles = filteredArticles,
                        searchQuery = savedSearchQuery,
                        onSearchQueryChange = { savedSearchQuery = it },
                        onEditArticle = { article ->
                            manualEditArticle = article
                            destination = HomeDestination.Scanner
                            scannerEnabled = true
                            cartScannerEnabled = false
                            recentlySavedName = null
                        },
                        onDeleteArticle = onDeleteArticle,
                        onBackToHome = {
                            destination = HomeDestination.Home
                            scannerEnabled = false
                            cartScannerEnabled = false
                        },
                        onOpenDrawer = openDrawer
                    )
                    HomeDestination.Cart -> CartScreen(
                        cartLines = cartLines,
                        scannerActive = cartScannerEnabled,
                        infoMessage = cartInfoMessage,
                        errorMessage = cartErrorMessage,
                        onDismissInfo = { cartInfoMessage = null },
                        onDismissError = { cartErrorMessage = null },
                        onToggleScanner = { enabled ->
                            cartScannerEnabled = enabled
                            if (!enabled) {
                                lastCartBarcode = null
                            }
                        },
                        onBarcodeDetected = { rawCode ->
                            if (!cartScannerEnabled) return@CartScreen
                            val barcode = rawCode.trim()
                            if (barcode.isEmpty()) return@CartScreen
                            if (barcode == lastCartBarcode) return@CartScreen

                            val matchedArticle = articles.firstOrNull { article ->
                                article.codes.any { it.code == barcode }
                            }

                            if (matchedArticle != null) {
                                cartErrorMessage = null
                                val index = cartLines.indexOfFirst { it.article.id == matchedArticle.id }
                                if (index >= 0) {
                                    val current = cartLines[index]
                                    cartLines[index] = current.copy(quantity = current.quantity + 1)
                                    cartInfoMessage = "Cantidad de \"${matchedArticle.name.ifBlank { "Artículo" }}\" actualizada."
                                } else {
                                    cartLines += CartLine(
                                        article = matchedArticle,
                                        barcode = barcode,
                                        quantity = 1
                                    )
                                    cartInfoMessage = "\"${matchedArticle.name.ifBlank { "Artículo" }}\" agregado al carrito."
                                }
                            } else {
                                cartInfoMessage = null
                                cartErrorMessage = "No encontramos un artículo con el código $barcode."
                            }

                            lastCartBarcode = barcode
                            scope.launch {
                                cartScannerEnabled = false
                                delay(750)
                                lastCartBarcode = null
                                if (destination == HomeDestination.Cart) {
                                    cartScannerEnabled = true
                                }
                            }
                        },
                        onIncreaseQuantity = { line ->
                            val index = cartLines.indexOf(line)
                            if (index >= 0) {
                                val updated = cartLines[index].copy(quantity = cartLines[index].quantity + 1)
                                cartLines[index] = updated
                                cartInfoMessage = "Cantidad de \"${updated.article.name.ifBlank { "Artículo" }}\" actualizada."
                            }
                        },
                        onDecreaseQuantity = { line ->
                            val index = cartLines.indexOf(line)
                            if (index >= 0) {
                                val current = cartLines[index]
                                val newQuantity = (current.quantity - 1).coerceAtLeast(1)
                                if (newQuantity != current.quantity) {
                                    val updated = current.copy(quantity = newQuantity)
                                    cartLines[index] = updated
                                    cartInfoMessage = "Cantidad de \"${updated.article.name.ifBlank { "Artículo" }}\" actualizada."
                                }
                            }
                        },
                        onRemoveLine = { line ->
                            if (cartLines.remove(line)) {
                                cartInfoMessage = "Se eliminó \"${line.article.name.ifBlank { "Artículo" }}\" del carrito."
                            }
                        },
                        onClearCart = {
                            cartLines.clear()
                            cartInfoMessage = "Carrito vacío."
                            cartErrorMessage = null
                            lastCartBarcode = null
                        },
                        onBackToHome = {
                            destination = HomeDestination.Home
                            scannerEnabled = false
                            cartScannerEnabled = false
                            lastCartBarcode = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    lastSavedMessage: String?,
    onAddArticle: () -> Unit,
    onViewSaved: () -> Unit,
    onOpenCart: () -> Unit,
    onSignOutClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (lastSavedMessage != null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = lastSavedMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HomeActionCard(
                title = "Agregar artículo",
                description = "Escanea o carga manualmente",
                icon = Icons.Filled.Add,
                onClick = onAddArticle,
                modifier = Modifier.weight(1f)
            )
            HomeActionCard(
                title = "Artículos guardados",
                description = "Consulta y edita tu inventario",
                icon = Icons.AutoMirrored.Filled.List,
                onClick = onViewSaved,
                modifier = Modifier.weight(1f)
            )
        }

        HomeActionCard(
            title = "Carrito de venta",
            description = "Escanea productos y gestiona cantidades",
            icon = Icons.Filled.ShoppingCart,
            onClick = onOpenCart,
            modifier = Modifier.fillMaxWidth()
        )

        HomeActionCard(
            title = "Cerrar sesión",
            description = "Salir de tu cuenta",
            icon = Icons.AutoMirrored.Filled.Logout,
            onClick = onSignOutClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HomeActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .heightIn(min = 140.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun CartScreen(
    cartLines: List<CartLine>,
    scannerActive: Boolean,
    infoMessage: String?,
    errorMessage: String?,
    onDismissInfo: () -> Unit,
    onDismissError: () -> Unit,
    onToggleScanner: (Boolean) -> Unit,
    onBarcodeDetected: (String) -> Unit,
    onIncreaseQuantity: (CartLine) -> Unit,
    onDecreaseQuantity: (CartLine) -> Unit,
    onRemoveLine: (CartLine) -> Unit,
    onClearCart: () -> Unit,
    onBackToHome: () -> Unit
) {
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance() }
    val total = cartLines.sumOf { it.article.price * it.quantity }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = onBackToHome) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver al inicio"
                    )
                }
                Text(
                    text = "Carrito de venta",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (infoMessage != null) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = infoMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissInfo) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar mensaje",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar error",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Escanea artículos",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    BarcodeScannerView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        analysisEnabled = scannerActive,
                        onBarcodeDetected = onBarcodeDetected
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val status = if (scannerActive) "Cámara activa" else "Cámara en pausa"
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { onToggleScanner(!scannerActive) }) {
                            Text(text = if (scannerActive) "Pausar" else "Reanudar")
                        }
                    }
                }
            }
        }

        if (cartLines.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Aún no hay productos en el carrito",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Escanea cada artículo para agregarlo automáticamente y ajusta las cantidades según tus necesidades.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { onToggleScanner(true) }) {
                            Text(text = "Activar cámara")
                        }
                    }
                }
            }
        } else {
            items(cartLines, key = { line -> "${line.article.id}_${line.barcode}" }) { line ->
                CartLineItem(
                    line = line,
                    currencyFormatter = currencyFormatter,
                    onIncrease = { onIncreaseQuantity(line) },
                    onDecrease = { onDecreaseQuantity(line) },
                    onRemove = { onRemoveLine(line) }
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Total del carrito",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = currencyFormatter.format(total),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    if (cartLines.isNotEmpty()) {
                        OutlinedButton(onClick = onClearCart) {
                            Text(text = "Vaciar carrito")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartLineItem(
    line: CartLine,
    currencyFormatter: NumberFormat,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    val lineTotal = line.article.price * line.quantity
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = line.article.name.ifBlank { "Sin nombre" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Código detectado: ${line.barcode}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Precio unitario: ${currencyFormatter.format(line.article.price)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDecrease) {
                        Icon(imageVector = Icons.Filled.Remove, contentDescription = "Disminuir")
                    }
                    Text(
                        text = line.quantity.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = onIncrease) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "Incrementar")
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Subtotal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = currencyFormatter.format(lineTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            TextButton(onClick = onRemove) {
                Text(text = "Eliminar del carrito")
            }
        }
    }
}

@Composable
private fun AddArticleContent(
    active: Boolean,
    articles: List<Article>,
    manualArticle: Article?,
    onManualArticleConsumed: () -> Unit,
    onOpenDrawer: () -> Unit,
    onBackToHome: () -> Unit,
    onSaveArticle: (Long?, String, String, String, Int, Double, Double) -> Unit,
    onArticleSaved: (String?) -> Unit
) {
    var scannedCode by rememberSaveable { mutableStateOf<String?>(null) }
    var scanningEnabled by remember { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var stock by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var price24Hours by rememberSaveable { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var editingArticleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var formModeState by rememberSaveable { mutableStateOf(ArticleFormMode.New.name) }
    val formMode = remember(formModeState) { ArticleFormMode.valueOf(formModeState) }
    var attachSearchQuery by rememberSaveable { mutableStateOf("") }
    var shouldPrefillFromArticle by remember { mutableStateOf(false) }

    val selectedArticle = remember(editingArticleId, articles) {
        editingArticleId?.let { id -> articles.firstOrNull { it.id == id } }
    }

    val normalizedScannedCode = scannedCode?.takeIf { it.isNotBlank() }
    val scannedMatchesExisting = remember(normalizedScannedCode, articles) {
        val code = normalizedScannedCode ?: return@remember false
        articles.any { article -> article.codes.any { it.code == code } }
    }

    LaunchedEffect(active) {
        if (active) {
            scanningEnabled = true
        } else {
            scanningEnabled = false
            scannedCode = null
            name = ""
            description = ""
            stock = ""
            price = ""
            price24Hours = ""
            errorMessage = null
            editingArticleId = null
            formModeState = ArticleFormMode.New.name
            attachSearchQuery = ""
            shouldPrefillFromArticle = false
        }
    }

    LaunchedEffect(normalizedScannedCode, articles) {
        val code = normalizedScannedCode ?: return@LaunchedEffect
        val existing = articles.firstOrNull { article -> article.codes.any { it.code == code } }
        if (existing != null) {
            editingArticleId = existing.id
            formModeState = ArticleFormMode.AttachExisting.name
            shouldPrefillFromArticle = true
        } else {
            if (formMode != ArticleFormMode.AttachExisting) {
                formModeState = ArticleFormMode.New.name
            }
            editingArticleId = null
        }
        errorMessage = null
    }

    LaunchedEffect(manualArticle) {
        manualArticle?.let { article ->
            scannedCode = article.codes.firstOrNull()?.code ?: ""
            editingArticleId = article.id
            formModeState = ArticleFormMode.AttachExisting.name
            shouldPrefillFromArticle = true
            scanningEnabled = false
            errorMessage = null
            onManualArticleConsumed()
        }
    }

    LaunchedEffect(selectedArticle, shouldPrefillFromArticle) {
        if (shouldPrefillFromArticle && selectedArticle != null) {
            name = selectedArticle.name
            description = selectedArticle.description
            stock = selectedArticle.stock.toString()
            price = selectedArticle.price.toString()
            price24Hours = selectedArticle.price24Hours.toString()
            shouldPrefillFromArticle = false
        }
    }

    val filteredAttachCandidates = remember(articles, attachSearchQuery) {
        if (attachSearchQuery.isBlank()) {
            articles
        } else {
            val normalized = attachSearchQuery.trim().lowercase()
            articles.filter { article ->
                article.name.lowercase().contains(normalized) ||
                    article.description.lowercase().contains(normalized) ||
                    article.codes.any { it.code.lowercase().contains(normalized) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = onBackToHome) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver al inicio"
                )
            }
            Text(
                text = "Agregar artículo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (!active) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Escáner inactivo",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Abre el menú lateral y elige \"Agregar artículo\" para activar la cámara.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Button(onClick = onOpenDrawer) {
                        Text(text = "Abrir menú")
                    }
                }
            }
        } else {
            if (normalizedScannedCode == null) {
                BarcodeScannerView(
                    analysisEnabled = scanningEnabled,
                    onBarcodeDetected = { value ->
                        if (scanningEnabled) {
                            scannedCode = value
                            scanningEnabled = false
                        }
                    }
                )
                Text(
                    text = "Apunta la cámara al código de barras para capturarlo automáticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "¡Artículo detectado!",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Código: ${normalizedScannedCode}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (!scannedMatchesExisting) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FilterChip(
                                    selected = formMode == ArticleFormMode.New,
                                    onClick = {
                                        formModeState = ArticleFormMode.New.name
                                        editingArticleId = null
                                        attachSearchQuery = ""
                                        shouldPrefillFromArticle = false
                                    },
                                    label = { Text("Crear artículo nuevo") }
                                )
                                FilterChip(
                                    selected = formMode == ArticleFormMode.AttachExisting,
                                    onClick = {
                                        formModeState = ArticleFormMode.AttachExisting.name
                                        attachSearchQuery = ""
                                    },
                                    label = { Text("Asociar a existente") }
                                )
                            }
                        } else if (selectedArticle != null) {
                            Text(
                                text = "Este código ya está asociado a ${selectedArticle.name.ifBlank { "un artículo" }}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        if (formMode == ArticleFormMode.AttachExisting && !scannedMatchesExisting && editingArticleId == null) {
                            Text(
                                text = "Selecciona el artículo al que deseas asociar el código.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            OutlinedTextField(
                                value = attachSearchQuery,
                                onValueChange = { attachSearchQuery = it },
                                label = { Text("Buscar artículo") },
                                trailingIcon = {
                                    Icon(imageVector = Icons.Filled.Search, contentDescription = "Buscar")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredAttachCandidates, key = { it.id }) { candidate ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                editingArticleId = candidate.id
                                                formModeState = ArticleFormMode.AttachExisting.name
                                                shouldPrefillFromArticle = true
                                            },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = candidate.name.ifBlank { "Sin nombre" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (candidate.description.isNotBlank()) {
                                                Text(
                                                    text = candidate.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "Códigos: " + candidate.codes.joinToString { it.code },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedArticle != null) {
                            Text(
                                text = "Códigos actuales: ${selectedArticle.codes.joinToString { it.code }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        val canEditFields = formMode == ArticleFormMode.New || editingArticleId != null

                        if (canEditFields) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    errorMessage = null
                                },
                                label = { Text("Nombre") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = {
                                    description = it
                                    errorMessage = null
                                },
                                label = { Text("Descripción") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = stock,
                                onValueChange = {
                                    stock = it.filter { char -> char.isDigit() }
                                    errorMessage = null
                                },
                                label = { Text("Stock") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = price,
                                onValueChange = {
                                    price = it.filter { char -> char.isDigit() || char == '.' || char == ',' }
                                    errorMessage = null
                                },
                                label = { Text("Precio") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = price24Hours,
                                onValueChange = {
                                    price24Hours = it.filter { char -> char.isDigit() || char == '.' || char == ',' }
                                    errorMessage = null
                                },
                                label = { Text("Precio 24 horas") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = "Selecciona un artículo para completar o editar sus datos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val canEditFields = formMode == ArticleFormMode.New || editingArticleId != null
                    Button(
                        onClick = {
                            val barcode = normalizedScannedCode ?: run {
                                errorMessage = "Escanea o ingresa un código válido."
                                return@Button
                            }
                            if (!canEditFields) {
                                errorMessage = "Selecciona un artículo existente para asociar el código."
                                return@Button
                            }
                            if (name.isBlank()) {
                                errorMessage = "Ingresa al menos un nombre para el artículo."
                                return@Button
                            }

                            val stockText = stock.trim()
                            if (stockText.isEmpty()) {
                                errorMessage = "Stock debe ser un número entero."
                                return@Button
                            }
                            val stockValue = stockText.toIntOrNull()
                            if (stockValue == null) {
                                errorMessage = "Stock debe ser un número entero."
                                return@Button
                            }

                            val priceText = price.trim()
                            if (priceText.isEmpty()) {
                                errorMessage = "Precio debe ser un valor numérico."
                                return@Button
                            }
                            val priceValue = priceText.replace(',', '.').toDoubleOrNull()
                            if (priceValue == null) {
                                errorMessage = "Precio debe ser un valor numérico."
                                return@Button
                            }

                            val price24Text = price24Hours.trim()
                            if (price24Text.isEmpty()) {
                                errorMessage = "Precio 24 horas debe ser un valor numérico."
                                return@Button
                            }
                            val price24Value = price24Text.replace(',', '.').toDoubleOrNull()
                            if (price24Value == null) {
                                errorMessage = "Precio 24 horas debe ser un valor numérico."
                                return@Button
                            }

                            val trimmedName = name.trim()
                            onSaveArticle(
                                editingArticleId,
                                barcode,
                                trimmedName,
                                description.trim(),
                                stockValue,
                                priceValue,
                                price24Value
                            )
                            onArticleSaved(trimmedName)

                            errorMessage = null
                            name = ""
                            description = ""
                            stock = ""
                            price = ""
                            price24Hours = ""
                            scannedCode = null
                            scanningEnabled = false
                            editingArticleId = null
                            formModeState = ArticleFormMode.New.name
                            attachSearchQuery = ""
                            shouldPrefillFromArticle = false
                        },
                        enabled = canEditFields && name.isNotBlank()
                    ) {
                        Text(text = "Guardar artículo")
                    }
                    OutlinedButton(
                        onClick = {
                            scannedCode = null
                            scanningEnabled = true
                            errorMessage = null
                            editingArticleId = null
                            formModeState = ArticleFormMode.New.name
                            attachSearchQuery = ""
                        }
                    ) {
                        Text(text = "Escanear de nuevo")
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedArticlesContent(
    articles: List<Article>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onEditArticle: (Article) -> Unit,
    onDeleteArticle: (Long) -> Unit,
    onBackToHome: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    val context = LocalContext.current
    val shareArticle = remember(context) {
        { article: Article ->
            val currencyFormatter = NumberFormat.getCurrencyInstance()
            val dateFormatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val codesLabel = if (article.codes.isEmpty()) {
                "Sin códigos"
            } else {
                article.codes.joinToString { it.code }
            }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Artículo escaneado")
                putExtra(
                    Intent.EXTRA_TEXT,
                    buildString {
                        appendLine("Artículo: ${article.name.ifBlank { "Sin nombre" }}")
                        appendLine("Códigos: $codesLabel")
                        if (article.description.isNotBlank()) {
                            appendLine("Descripción: ${article.description}")
                        }
                        appendLine("Stock: ${article.stock}")
                        appendLine("Precio: ${currencyFormatter.format(article.price)}")
                        appendLine("Precio 24 horas: ${currencyFormatter.format(article.price24Hours)}")
                        append("Actualizado el: ${dateFormatter.format(Date(article.updatedAt))}")
                    }
                )
            }
            ContextCompat.startActivity(
                context,
                Intent.createChooser(shareIntent, "Compartir artículo"),
                null
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToHome) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver al inicio"
                )
            }
            Text(
                text = "Artículos guardados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            label = { Text(text = "Buscar por nombre, descripción o código") },
            singleLine = true,
            trailingIcon = {
                Icon(imageVector = Icons.Filled.Search, contentDescription = "Buscar artículo")
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (articles.isEmpty()) {
            val emptyMessage = if (searchQuery.isBlank()) {
                "Escanea un código desde el menú lateral para comenzar a construir tu inventario."
            } else {
                "No se encontraron artículos que coincidan con tu búsqueda."
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Aún no registras artículos",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onOpenDrawer) {
                        Text(text = "Ir al menú")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(articles, key = { it.id }) { article ->
                    SavedArticleItem(
                        article = article,
                        onShare = { shareArticle(article) },
                        onEdit = { onEditArticle(article) },
                        onDelete = { onDeleteArticle(article.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedArticleItem(
    article: Article,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    val formattedUpdatedAt = remember(article.updatedAt) {
        formatter.format(Date(article.updatedAt))
    }
    val formattedPrice = remember(article.price) {
        NumberFormat.getCurrencyInstance().format(article.price)
    }
    val formattedPrice24 = remember(article.price24Hours) {
        NumberFormat.getCurrencyInstance().format(article.price24Hours)
    }
    val codesLabel = remember(article.codes) {
        if (article.codes.isEmpty()) "Sin códigos" else article.codes.joinToString { it.code }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = article.name.ifBlank { "Sin nombre" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Códigos: $codesLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            if (article.description.isNotBlank()) {
                Text(
                    text = article.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = "Stock: ${article.stock}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "Precio: $formattedPrice",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "Precio 24 horas: $formattedPrice24",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "Actualizado el $formattedUpdatedAt",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(onClick = onShare) {
                    Text(text = "Compartir")
                }
                OutlinedButton(onClick = onEdit) {
                    Text(text = "Editar")
                }
                OutlinedButton(onClick = onDelete) {
                    Text(text = "Eliminar")
                }
            }
        }
    }
}

@Composable
private fun BarcodeScannerView(
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(3f / 4f),
    analysisEnabled: Boolean,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraController = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }
    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .build()
        )
    }
    val executor = remember { ContextCompat.getMainExecutor(context) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(barcodeScanner) {
        onDispose { barcodeScanner.close() }
    }

    DisposableEffect(hasCameraPermission) {
        if (hasCameraPermission) {
            cameraController.bindToLifecycle(lifecycleOwner)
        }
        onDispose {
            cameraController.unbind()
        }
    }

    DisposableEffect(analysisEnabled, hasCameraPermission) {
        if (hasCameraPermission && analysisEnabled) {
            cameraController.setImageAnalysisAnalyzer(executor) { imageProxy ->
                val mediaImage = imageProxy.image
                if (mediaImage != null) {
                    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                    barcodeScanner
                        .process(inputImage)
                        .addOnSuccessListener { barcodes ->
                            val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                            if (match?.rawValue != null) {
                                onBarcodeDetected(match.rawValue!!)
                            }
                        }
                        .addOnFailureListener {
                            // Ignoramos el error puntual pero mantenemos el flujo activo
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            }
        }
        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
        }
    }

    Box(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
    ) {
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { previewContext ->
                    PreviewView(previewContext).apply {
                        controller = cameraController
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Se requiere permiso de cámara para escanear códigos.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text(text = "Conceder permiso")
                }
            }
        }
    }
}

@Composable
private fun AppBackground(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_ringko),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.15f))
        )
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
private fun AuthBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun LoginCard(
    title: String,
    description: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.ShoppingCart,
                contentDescription = null,
                modifier = Modifier.size(72.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(text = primaryActionLabel)
            }
        }
    }
}
