package com.tomas.milauncher

// ============================================================
//  MI LAUNCHER v3 — como la foto: noche de luna, Ciudad de México
//  Todo el diseño vive en ESTE archivo, para editarlo fácil
//  en Code on the Go desde el celular.
//
//  PARA CAMBIAR TU CIUDAD, edita solo estas 3 líneas:
//    CITY_NAME, CITY_LAT, CITY_LON
//  El clima es gratis con Open-Meteo, sin API key.
//  La foto trae Ciudad de México, por eso quedó así por defecto.
// ============================================================

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.items
import androidx.tv.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- 1. TU CIUDAD (como en la foto) ----------
private const val CITY_NAME = "Ciudad de México"
private const val CITY_LAT = 19.4326
private const val CITY_LON = -99.1332
// ---------------------------------------------------

private val FAVORITE_PACKAGES = listOf(
    "com.netflix.ninja",
    "com.google.android.youtube.tv",
    "com.amazon.amazonvideo.livingroom",
    "com.disney.disneyplus",
    "com.hbo.hbomax",
    "com.spotify.tv.android",
    "com.apple.atve",
)

data class TvApp(
    val label: String,
    val packageName: String,
    val icon: Bitmap?,
    val isGame: Boolean = false,
)

data class ForecastDay(
    val dayLabel: String,
    val maxC: Int,
    val minC: Int,
    val emoji: String,
)

data class WeatherFull(
    val tempC: Int,
    val description: String,
    val emoji: String,
    val forecast: List<ForecastDay>,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LauncherScreen() }
    }
}

@Composable
fun LauncherScreen() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<TvApp>>(emptyList()) }
    var selectedTab by remember { mutableStateOf("Inicio") }
    var timeText by remember { mutableStateOf(currentTime()) }
    var weather by remember { mutableStateOf<WeatherFull?>(null) }
    val firstItemFocus = remember { FocusRequester() }

    val favorites = remember(apps) {
        FAVORITE_PACKAGES.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    }
    val games = remember(apps) { apps.filter { it.isGame } }
    val otherApps = remember(apps, favorites) {
        apps.filter { app -> favorites.none { it.packageName == app.packageName } }
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.Default) { loadApps(context) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            timeText = currentTime()
            delay(20_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            weather = fetchWeatherFull()
            delay(30 * 60_000L)
        }
    }
    // Al cambiar de pestaña, vuelve el foco a la primera tarjeta.
    LaunchedEffect(selectedTab, apps) {
        if (apps.isNotEmpty()) {
            delay(250)
            runCatching { firstItemFocus.requestFocus() }
        }
    }
    LaunchedEffect(apps) {
        if (apps.isNotEmpty()) {
            delay(300)
            runCatching { firstItemFocus.requestFocus() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Fondo: la foto nocturna de luna, montañas y lago.
        Image(
            painter = painterResource(id = R.drawable.fondo_noche),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        // Oscurecido suave arriba y abajo para que se lea el texto.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.55f),
                        )
                    )
                )
        )

        TvLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // ---------- Barra superior: logo | Inicio Apps Juegos Biblioteca | buscar ajustes hora ----------
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(text = "NVIDIA", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text(text = "SHIELD", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    }

                    // Píldora central de navegación
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(999.dp))
                            .padding(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Inicio", "Apps", "Juegos", "Biblioteca").forEach { tab ->
                                NavTab(
                                    label = tab,
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Text(text = "⌕", color = Color.White, fontSize = 26.sp)
                        Text(
                            text = "⚙",
                            color = Color.White,
                            fontSize = 26.sp,
                            modifier = Modifier.clickable { openSettings(context) },
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(Color.White.copy(alpha = 0.35f))
                        )
                        Text(text = timeText, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // ---------- Clima (solo en Inicio, como en la foto) ----------
            if (selectedTab == "Inicio") {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                    ) {
                        Text(
                            text = weather?.emoji ?: "🌙",
                            fontSize = 72.sp,
                        )
                        Column {
                            Text(
                                text = if (weather != null) "${weather!!.tempC}°C" else "--°C",
                                color = Color.White,
                                fontSize = 64.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = weather?.description ?: "Cargando clima…",
                                color = Color.White,
                                fontSize = 20.sp,
                            )
                            Text(
                                text = "📍 $CITY_NAME",
                                color = Color(0xFFD0D8E8),
                                fontSize = 16.sp,
                            )
                        }
                    }
                }
                // Pronóstico 3 días
                if (weather != null && weather!!.forecast.isNotEmpty()) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                            weather!!.forecast.forEachIndexed { index, day ->
                                if (index > 0) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(64.dp)
                                            .background(Color.White.copy(alpha = 0.20f))
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(text = day.emoji, fontSize = 26.sp)
                                    Text(text = day.dayLabel, color = Color.White, fontSize = 16.sp)
                                    Text(
                                        text = "${day.maxC}°  ${day.minC}°",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ---------- Fila principal de apps ----------
            item {
                val rowApps = when (selectedTab) {
                    "Apps" -> apps
                    "Juegos" -> games
                    "Biblioteca" -> apps
                    else -> favorites
                }
                if (selectedTab == "Juegos" && games.isEmpty()) {
                    Text(
                        text = "No hay juegos instalados en la Shield.",
                        color = Color.White,
                        fontSize = 20.sp,
                    )
                } else if (apps.isEmpty()) {
                    Text(text = "Cargando apps…", color = Color.White, fontSize = 22.sp)
                } else {
                    TvLazyRow(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(8.dp),
                    ) {
                        // Primera tarjeta: Inicio (casa), como en la foto.
                        if (selectedTab == "Inicio") {
                            item {
                                HomeGlassCard(
                                    focusRequester = firstItemFocus,
                                    onClick = { selectedTab = "Inicio" },
                                )
                            }
                        }
                        items(rowApps) { app ->
                            AppTile(
                                app = app,
                                focusRequester = if (selectedTab != "Inicio" && app == rowApps.first()) firstItemFocus else null,
                                onClick = { launchApp(context, app.packageName) },
                            )
                        }
                        // Última tarjeta: carpeta / Todas, como en la foto.
                        if (selectedTab == "Inicio") {
                            item {
                                FolderGlassCard(onClick = { selectedTab = "Apps" })
                            }
                        }
                        if (selectedTab != "Inicio") {
                            item {
                                SettingsGlassCard(onClick = { openSettings(context) })
                            }
                        }
                    }
                }
            }

            // ---------- Continuar viendo (solo en Inicio) ----------
            if (selectedTab == "Inicio" && favorites.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Continuar viendo",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        TvLazyRow(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            contentPadding = PaddingValues(8.dp),
                        ) {
                            items(favorites) { app ->
                                ContinueCard(
                                    app = app,
                                    onClick = { launchApp(context, app.packageName) },
                                )
                            }
                            items(otherApps.take(4)) { app ->
                                ContinueCard(
                                    app = app,
                                    onClick = { launchApp(context, app.packageName) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NavTab(label: String, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) Color.White.copy(alpha = 0.28f)
                else if (focused) Color.White.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .border(
                1.dp,
                if (focused && !selected) Color.White.copy(alpha = 0.5f) else Color.Transparent,
                RoundedCornerShape(999.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
fun AppTile(
    app: TvApp,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.10f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tileScale",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        var modifier = Modifier
            .size(168.dp)
            .scale(scale)
            .shadow(
                if (focused) 28.dp else 0.dp,
                RoundedCornerShape(28.dp),
                ambientColor = Color.White.copy(alpha = 0.35f),
                spotColor = Color.White.copy(alpha = 0.35f),
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (focused) 0.30f else 0.18f),
                        Color.White.copy(alpha = if (focused) 0.14f else 0.06f),
                    )
                )
            )
            .border(
                1.dp,
                if (focused) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.25f),
                RoundedCornerShape(28.dp),
            )
        if (focusRequester != null) {
            modifier = modifier.focusRequester(focusRequester)
        }
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(14.dp)

        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier.size(96.dp),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Text(text = app.label, color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
            }
        }
        // Reflejo debajo de la tarjeta, como en la foto.
        if (app.icon != null) {
            Box(
                modifier = Modifier
                    .size(168.dp, 32.dp)
                    .graphicsLayer {
                        scaleY = -1f
                        alpha = 0.22f
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                Image(
                    bitmap = app.icon.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

@Composable
fun HomeGlassCard(focusRequester: FocusRequester?, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.10f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "homeScale",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        var modifier = Modifier
            .size(168.dp)
            .scale(scale)
            .shadow(28.dp, RoundedCornerShape(28.dp), ambientColor = Color.White.copy(alpha = 0.35f), spotColor = Color.White.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.10f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.90f), RoundedCornerShape(28.dp))
        if (focusRequester != null) {
            modifier = modifier.focusRequester(focusRequester)
        }
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(14.dp)
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text = "⌂", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
            Text(text = "Inicio", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun FolderGlassCard(onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.10f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "folderScale",
    )
    Column(
        modifier = Modifier
            .size(168.dp)
            .scale(scale)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f))
                )
            )
            .border(
                1.dp,
                if (focused) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.25f),
                RoundedCornerShape(28.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = "📁", fontSize = 56.sp)
        Text(text = "Todas", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SettingsGlassCard(onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .size(168.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f))
                )
            )
            .border(
                1.dp,
                if (focused) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.25f),
                RoundedCornerShape(28.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = "Ajustes", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
fun ContinueCard(app: TvApp, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "continueScale",
    )
    Box(
        modifier = Modifier
            .size(320.dp, 170.dp)
            .scale(scale)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1A2438), Color(0xFF05070D))
                )
            )
            .border(
                1.dp,
                if (focused) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.20f),
                RoundedCornerShape(24.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon.asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier.size(88.dp),
                contentScale = ContentScale.Fit,
            )
        }
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart),
        )
    }
}

// ---------- Apps instaladas ----------
fun loadApps(context: Context): List<TvApp> {
    val pm: PackageManager = context.packageManager
    val found = linkedMapOf<String, TvApp>()
    val categories = listOf(
        Intent.CATEGORY_LEANBACK_LAUNCHER,
        Intent.CATEGORY_LAUNCHER,
    )
    for (category in categories) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        val list: List<ResolveInfo> = pm.queryIntentActivities(intent, 0)
        for (info in list) {
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) continue
            if (found.containsKey(pkg)) continue
            val label = info.loadLabel(pm).toString()
            val icon = drawableToBitmap(info.loadIcon(pm))
            val isGame = try {
                // ApplicationInfo.CATEGORY_GAME = 0
                pm.getApplicationInfo(pkg, 0).category == 0
            } catch (_: Exception) {
                false
            }
            found[pkg] = TvApp(label, pkg, icon, isGame)
        }
    }
    return found.values.sortedBy { it.label.lowercase(Locale.getDefault()) }
}

fun drawableToBitmap(drawable: Drawable): Bitmap? {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
    val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
    return try {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        bitmap
    } catch (_: Exception) {
        null
    }
}

fun launchApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

fun openSettings(context: Context) {
    val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

fun currentTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

// ---------- Clima gratis con Open-Meteo (sin API key) ----------
fun weatherDescription(code: Int): Pair<String, String> {
    return when (code) {
        0 -> "☀️" to "Despejado"
        1 -> "🌤️" to "Casi despejado"
        2 -> "⛅" to "Parcialmente nublado"
        3 -> "☁️" to "Nublado"
        45, 48 -> "🌫️" to "Niebla"
        51, 53, 55 -> "🌧️" to "Llovizna"
        56, 57 -> "🌧️" to "Llovizna helada"
        61, 63, 65 -> "🌧️" to "Lluvia"
        66, 67 -> "🌧️" to "Lluvia helada"
        71, 73, 75, 77 -> "❄️" to "Nieve"
        80, 81, 82 -> "🌧️" to "Chubascos"
        85, 86 -> "❄️" to "Chubascos de nieve"
        95 -> "⛈️" to "Tormenta"
        96, 99 -> "⛈️" to "Tormenta con granizo"
        else -> "🌡️" to "Clima"
    }
}

fun dayLabel(dateString: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateString) ?: return ""
        val raw = SimpleDateFormat("EEE", Locale("es", "MX")).format(date)
            .replace(".", "")
        raw.replaceFirstChar { it.uppercaseChar() }
    } catch (_: Exception) {
        ""
    }
}

suspend fun fetchWeatherFull(): WeatherFull? = withContext(Dispatchers.IO) {
    try {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$CITY_LAT&longitude=$CITY_LON" +
                "&current=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                "&timezone=America%2FMexico_City&forecast_days=4"
        )
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.requestMethod = "GET"
        if (conn.responseCode != 200) return@withContext null
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val json = JSONObject(text)
        val current = json.getJSONObject("current")
        val temp = current.getDouble("temperature_2m").toInt()
        val code = current.getInt("weather_code")
        val (emoji, desc) = weatherDescription(code)
        val daily = json.getJSONObject("daily")
        val times = daily.getJSONArray("time")
        val codes = daily.getJSONArray("weather_code")
        val maxs = daily.getJSONArray("temperature_2m_max")
        val mins = daily.getJSONArray("temperature_2m_min")
        val forecast = mutableListOf<ForecastDay>()
        // Tomamos hoy + los 3 días siguientes, como en la foto.
        for (i in 0 until minOf(4, times.length())) {
            val (dayEmoji, _) = weatherDescription(codes.getInt(i))
            forecast.add(
                ForecastDay(
                    dayLabel = dayLabel(times.getString(i)),
                    maxC = maxs.getDouble(i).toInt(),
                    minC = mins.getDouble(i).toInt(),
                    emoji = dayEmoji,
                )
            )
        }
        WeatherFull(temp, desc, emoji, forecast)
    } catch (_: Exception) {
        null
    }
}
