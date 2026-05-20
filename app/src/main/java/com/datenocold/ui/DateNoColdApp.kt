@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.datenocold

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.MapsInitializer
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.core.PoiItem
import com.amap.api.services.core.ServiceSettings
import com.amap.api.services.poisearch.PoiResult
import com.amap.api.services.poisearch.PoiSearch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
internal fun DateNoColdApp(viewModel: DateNoColdViewModel) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val repository = viewModel.repository

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is DateNoColdUiEvent.Toast -> showToast(event.message)
            }
        }
    }

    fun copyText(title: String, content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(title, content))
        showToast("已复制")
    }

    fun copyAdvice(advice: Advice) {
        copyText(advice.title, advice.toPlainText())
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar {
                    AppDestination.entries.forEach { item ->
                        NavigationBarItem(
                            selected = state.destination == item,
                            onClick = { viewModel.setDestination(item) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding()),
            ) {
                when (state.destination) {
                    AppDestination.Home -> HomeScreen(
                        user = state.user,
                        repository = repository,
                        dataVersion = state.dataVersion,
                        latestAdvice = state.latestAdvice,
                        busy = state.busy,
                        onGenerate = viewModel::generateAdvice,
                        onCopy = ::copyAdvice,
                        onFavorite = { advice -> viewModel.addFavorite(advice.title, advice.toPlainText(), advice.type) },
                        onRegenerate = viewModel::regenerateLatest,
                        onOpenAdvice = viewModel::setLatestAdvice,
                        onGoSettings = { viewModel.setDestination(AppDestination.Mine) },
                        onGoPlan = { viewModel.setDestination(AppDestination.Plan) },
                        onGoLive = { viewModel.setDestination(AppDestination.Live) },
                        onGoReview = { viewModel.setDestination(AppDestination.Review) },
                        onGoMine = { viewModel.setDestination(AppDestination.Mine) },
                    )

                    AppDestination.Plan -> PlanScreen(
                        user = state.user,
                        repository = repository,
                        dataVersion = state.dataVersion,
                        latestAdvice = state.latestAdvice,
                        busy = state.busy,
                        onGenerate = viewModel::generateAdvice,
                        onCopy = ::copyAdvice,
                        onFavorite = { advice -> viewModel.addFavorite(advice.title, advice.toPlainText(), advice.type) },
                        onRegenerate = viewModel::regenerateLatest,
                    )
                    AppDestination.Live -> LiveScreen(
                        user = state.user,
                        latestAdvice = state.latestAdvice,
                        busy = state.busy,
                        onGenerate = viewModel::generateAdvice,
                        onCopy = ::copyAdvice,
                        onFavorite = { advice -> viewModel.addFavorite(advice.title, advice.toPlainText(), advice.type) },
                        onRegenerate = viewModel::regenerateLatest,
                        onCopyText = ::copyText,
                        onFavoriteText = viewModel::addFavorite,
                    )
                    AppDestination.Review -> ReviewScreen(
                        user = state.user,
                        repository = repository,
                        dataVersion = state.dataVersion,
                        latestAdvice = state.latestAdvice,
                        busy = state.busy,
                        onGenerate = viewModel::generateAdvice,
                        onCopy = ::copyAdvice,
                        onFavorite = { advice -> viewModel.addFavorite(advice.title, advice.toPlainText(), advice.type) },
                        onRegenerate = viewModel::regenerateLatest,
                        onDataChanged = viewModel::refreshLocalData,
                    )
                    AppDestination.Mine -> MineScreen(
                        user = state.user,
                        repository = repository,
                        dataVersion = state.dataVersion,
                        busy = state.busy,
                        onGenerate = viewModel::generateAdvice,
                        onSaveUser = viewModel::saveUser,
                        onVerifyModel = viewModel::verifyModel,
                        onSyncOfficialModels = viewModel::syncOfficialModels,
                        onDataChanged = viewModel::refreshUser,
                        onLocalDataChanged = viewModel::refreshLocalData,
                    )
                }

                if (state.busy) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(),
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            tonalElevation = 4.dp,
                            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text(
                                text = state.busyLabel,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

