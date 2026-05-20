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

internal fun defaultMapPoint(city: String): MapPoint {
    val normalized = city.trim()
    return when {
        normalized.contains("北京") -> MapPoint(39.908823, 116.397470, "北京")
        normalized.contains("上海") -> MapPoint(31.230416, 121.473701, "上海")
        normalized.contains("广州") -> MapPoint(23.129110, 113.264385, "广州")
        normalized.contains("深圳") -> MapPoint(22.543099, 114.057868, "深圳")
        normalized.contains("杭州") -> MapPoint(30.274085, 120.155070, "杭州")
        normalized.contains("成都") -> MapPoint(30.572815, 104.066801, "成都")
        normalized.contains("重庆") -> MapPoint(29.563010, 106.551556, "重庆")
        normalized.contains("武汉") -> MapPoint(30.592849, 114.305539, "武汉")
        normalized.contains("南京") -> MapPoint(32.060255, 118.796877, "南京")
        normalized.contains("西安") -> MapPoint(34.341568, 108.940174, "西安")
        else -> MapPoint(30.572815, 104.066801, "默认成都")
    }
}

internal fun searchNearbyPois(
    context: Context,
    apiKey: String,
    anchor: MapPoint,
    keyword: String,
    city: String,
    onSuccess: (List<MapPoi>) -> Unit,
    onError: (String) -> Unit,
) {
    runCatching {
        val appContext = context.applicationContext
        ServiceSettings.updatePrivacyShow(appContext, true, true)
        ServiceSettings.updatePrivacyAgree(appContext, true)
        ServiceSettings.getInstance().setApiKey(apiKey)
        ServiceSettings.getInstance().protocol = ServiceSettings.HTTPS

        val center = LatLonPoint(anchor.latitude, anchor.longitude)
        val queryText = keyword.trim().ifBlank { "咖啡 餐厅 公园" }
        val query = PoiSearch.Query(queryText, "", city.trim()).apply {
            pageSize = 12
            pageNum = 0
            cityLimit = city.isNotBlank()
            extensions = PoiSearch.EXTENSIONS_ALL
            isDistanceSort = true
            location = center
        }
        val search = PoiSearch(appContext, query).apply {
            bound = PoiSearch.SearchBound(center, 2500, true)
            setOnPoiSearchListener(object : PoiSearch.OnPoiSearchListener {
                override fun onPoiSearched(result: PoiResult?, code: Int) {
                    postToMain(context) {
                        if (code == 1000) {
                            val pois = result?.pois.orEmpty()
                                .mapNotNull { item -> item.toMapPoi(anchor) }
                                .filterNot { poi -> isUnsafePlaceType(poi.type, poi.title) }
                                .sortedBy { it.distanceMeters }
                                .take(8)
                            onSuccess(pois)
                        } else {
                            onError("高德搜索失败，错误码 $code。可手动输入地点或换关键词。")
                        }
                    }
                }

                override fun onPoiItemSearched(item: PoiItem?, code: Int) = Unit
            })
        }
        search.searchPOIAsyn()
    }.onFailure { error ->
        onError("高德搜索不可用：${friendlyError(error)}")
    }
}

internal fun PoiItem.toMapPoi(anchor: MapPoint): MapPoi? {
    val point = latLonPoint ?: return null
    val calculatedDistance = distanceMeters(anchor.latitude, anchor.longitude, point.latitude, point.longitude)
    val meters = getDistance().takeIf { it > 0 } ?: calculatedDistance
    return MapPoi(
        title = title.orEmpty(),
        address = snippet.orEmpty(),
        type = typeDes.orEmpty(),
        latitude = point.latitude,
        longitude = point.longitude,
        distanceMeters = meters,
        walkingMinutes = maxOf(1, (meters + 74) / 75),
        rating = poiExtension?.getmRating().orEmpty(),
        openingHours = poiExtension?.opentime.orEmpty(),
    )
}

internal fun distanceMeters(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Int {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(toLat - fromLat)
    val dLon = Math.toRadians(toLon - fromLon)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(Math.toRadians(fromLat)) * Math.cos(Math.toRadians(toLat)) *
        Math.sin(dLon / 2) * Math.sin(dLon / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return (earthRadius * c).toInt()
}

internal fun isUnsafePlaceType(type: String, title: String): Boolean {
    val text = "$type $title"
    val blocked = listOf("酒店", "宾馆", "旅馆", "洗浴", "夜总会", "KTV", "酒吧", "网吧")
    return blocked.any { text.contains(it, ignoreCase = true) }
}

internal fun postToMain(context: Context, action: () -> Unit) {
    val activity = context as? Activity
    if (activity != null) {
        activity.runOnUiThread(action)
    } else {
        action()
    }
}

