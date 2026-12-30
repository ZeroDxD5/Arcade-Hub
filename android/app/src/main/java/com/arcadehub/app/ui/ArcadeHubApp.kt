package com.arcadehub.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arcadehub.app.BuildConfig
import com.arcadehub.app.data.InstalledAppItem
import com.arcadehub.app.data.LibraryViewMode
import com.arcadehub.app.export.WhatsAppShareHelper
import com.arcadehub.app.updater.UpdateCheckResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeHubApp(viewModel: ArcadeHubViewModel) {
    val state by viewModel.uiState.collectAsState()
    val filtered = remember(state) { viewModel.filteredApps() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showExportDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Arcade Hub", fontWeight = FontWeight.Bold)
                        Text(
                            "v${BuildConfig.APP_VERSION_NAME} · Offline-First",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.cycleThemeMode() }) {
                        Icon(Icons.Outlined.LightMode, contentDescription = "Cambiar tema")
                    }
                    IconButton(onClick = {
                        showUpdateDialog = true
                        viewModel.checkForUpdates()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Buscar actualizaciones")
                    }
                    IconButton(onClick = { showExportDialog = true }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Exportar PDF")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearch,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Buscar juegos instalados...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.favoritesOnly,
                        onClick = viewModel::toggleFavoritesOnly,
                        label = { Text("Favoritos") }
                    )
                    IconButton(onClick = {
                        val next = if (state.preferences.viewMode == LibraryViewMode.GRID) {
                            LibraryViewMode.CAROUSEL
                        } else {
                            LibraryViewMode.GRID
                        }
                        viewModel.setViewMode(next)
                    }) {
                        Icon(
                            imageVector = if (state.preferences.viewMode == LibraryViewMode.GRID) {
                                Icons.Default.ViewCarousel
                            } else {
                                Icons.Default.GridView
                            },
                            contentDescription = "Cambiar vista"
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Solo juegos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = state.preferences.hideNonGames,
                        onCheckedChange = viewModel::setHideNonGames
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (state.preferences.viewMode == LibraryViewMode.CAROUSEL) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { item ->
                        GameCard(
                            item = item,
                            modifier = Modifier.width(240.dp),
                            onLaunch = { viewModel.launchApp(item.packageName) },
                            onToggleFavorite = { viewModel.toggleFavorite(item.packageName) }
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.packageName }) { item ->
                        GameCard(
                            item = item,
                            modifier = Modifier.fillMaxWidth(),
                            onLaunch = { viewModel.launchApp(item.packageName) },
                            onToggleFavorite = { viewModel.toggleFavorite(item.packageName) }
                        )
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        val previewPhone = WhatsAppShareHelper.formatArgentinaMobile(phoneInput)
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Exportar catálogo PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ingresá un número móvil de Argentina para enviarlo directo por WhatsApp (se agrega 549 automáticamente).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        singleLine = true,
                        label = { Text("WhatsApp Argentina (ej. 11 5555-1234)") }
                    )
                    if (previewPhone.isNotEmpty()) {
                        Text(
                            "Destino formateado: $previewPhone",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.exportAndSharePdf(phoneInput)
                    showExportDialog = false
                }) {
                    Text("Generar y enviar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("Actualizaciones") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Versión actual: v${BuildConfig.APP_VERSION_NAME} (build ${BuildConfig.APP_VERSION_CODE})")
                    if (state.isCheckingUpdate) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("Consultando GitHub Releases...", style = MaterialTheme.typography.bodySmall)
                    } else {
                        when (val result = state.updateCheckResult) {
                            is UpdateCheckResult.Available -> {
                                Text("Nueva versión disponible: ${result.release.tagName}", fontWeight = FontWeight.SemiBold)
                                Text(result.release.releaseNotes, style = MaterialTheme.typography.bodySmall)
                                val url = result.release.downloadUrl
                                if (url != null) {
                                    state.downloadProgress?.let { progress ->
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } ?: OutlinedButton(onClick = { viewModel.downloadAndInstallUpdate(url) }) {
                                        Text("Descargar e instalar APK")
                                    }
                                }
                            }
                            is UpdateCheckResult.UpToDate -> {
                                Text("Estás en la última versión (${result.latestTag}).")
                            }
                            is UpdateCheckResult.Error -> {
                                Text(result.message, color = MaterialTheme.colorScheme.error)
                            }
                            null -> Unit
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun GameCard(
    item: InstalledAppItem,
    modifier: Modifier = Modifier,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onLaunch),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrawableIcon(item.icon, item.label)
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorito"
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                item.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${item.category.label} · ${item.launchCount} inicios",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onLaunch,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Jugar")
            }
        }
    }
}

@Composable
private fun DrawableIcon(drawable: Drawable?, contentDescription: String) {
    val bitmap = remember(drawable) {
        drawable?.let {
            val w = it.intrinsicWidth.coerceAtLeast(1)
            val h = it.intrinsicHeight.coerceAtLeast(1)
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                val canvas = Canvas(this)
                it.setBounds(0, 0, canvas.width, canvas.height)
                it.draw(canvas)
            }.asImageBitmap()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
        )
    }
}
