package com.example.expensetracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class Palette(val dark: Boolean) {
    val ink = if (dark) Color(0xFFEAF2F8) else Color(0xFF0E1B26)
    val sub = if (dark) Color(0xFF9FB3C4) else Color(0xFF55697A)
    val green = if (dark) Color(0xFF4ADE80) else Color(0xFF12804A)
    val red = if (dark) Color(0xFFF87171) else Color(0xFFB42318)
    val teal = if (dark) Color(0xFF5EEAD4) else Color(0xFF0B7A75)
    val amber = Color(0xFFF2B544)
    val onAmber = Color(0xFF1A1208)
    val card = if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)
    val cardBorder = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f)
    val line = if (dark) Color.White.copy(alpha = 0.14f) else Color(0x1F0E1B26)
    val field = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.9f)
    val bar = if (dark) Color(0xFF16222E).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.62f)
    val button = if (dark) Color(0xFFEAF2F8) else Color(0xFF0E1B26)
    val onButton = if (dark) Color(0xFF0B1626) else Color.White
    val background = if (dark)
        Brush.verticalGradient(listOf(Color(0xFF0B1626), Color(0xFF0E2A33), Color(0xFF14232B)))
    else
        Brush.verticalGradient(listOf(Color(0xFFDDF3FB), Color(0xFFE3F8EE), Color(0xFFFFF6E4)))
}

val LocalPalette = staticCompositionLocalOf { Palette(false) }
val pal: Palette
    @Composable get() = LocalPalette.current

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = Palette(dark)
    val scheme = if (dark) darkColorScheme(primary = p.teal, onPrimary = Color.Black, surface = Color(0xFF14232B), background = Color(0xFF0B1626), onSurface = p.ink)
    else lightColorScheme(primary = p.teal, onPrimary = Color.White, surface = Color.White, background = Color(0xFFDDF3FB), onSurface = p.ink)
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPalette provides p, content = content)
    }
}

/** Gradient backdrop used behind every screen. */
@Composable
fun Backdrop(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(pal.background)) { content() }
}

@Composable
fun Glass(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, pad: Int = 16, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val base = modifier.fillMaxWidth().clip(shape).background(pal.card).border(BorderStroke(1.dp, pal.cardBorder), shape)
    Column(if (onClick != null) base.clickable(onClick = onClick).padding(pad.dp) else base.padding(pad.dp)) { content() }
}

@Composable fun Title(text: String) =
    Text(text, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = pal.ink)
@Composable fun Sub(text: String, size: Int = 13) =
    Text(text, fontSize = size.sp, color = pal.sub)
@Composable fun Body(text: String, bold: Boolean = false, color: Color = pal.ink, size: Int = 14) =
    Text(text, fontSize = size.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, color = color)

@Composable
fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.height(40.dp).clip(shape)
            .background(if (selected) pal.button else pal.card)
            .border(BorderStroke(1.dp, if (selected) pal.button else pal.cardBorder), shape)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) pal.onButton else pal.ink) }
}

@Composable
fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun Segmented(options: List<String>, index: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(pal.card).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, t ->
            val on = i == index
            Box(
                Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (on) pal.button else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(t, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) pal.onButton else pal.sub) }
        }
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
            .background(if (enabled) pal.button else pal.button.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = pal.onButton) }
}

@Composable
fun GhostButton(text: String, color: Color = pal.ink, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp))
            .border(BorderStroke(1.dp, color.copy(alpha = 0.4f)), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color) }
}

@Composable
fun LinkRow(title: String, detail: String = "", onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(pal.card)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Body(title, bold = true)
        Sub(if (detail.isEmpty()) "›" else "$detail  ›")
    }
}

// ---- Category icons -------------------------------------------------------------------------

private val iconMap: Map<String, ImageVector> = mapOf(
    "food" to Icons.Filled.Restaurant, "fuel" to Icons.Filled.LocalGasStation, "bill" to Icons.Filled.Receipt,
    "shop" to Icons.Filled.ShoppingBag, "edu" to Icons.Filled.School, "health" to Icons.Filled.MedicalServices,
    "fun" to Icons.Filled.Movie, "other" to Icons.Filled.Category, "trip" to Icons.Filled.Flight,
    "pocket" to Icons.Filled.Savings, "scholar" to Icons.Filled.CardGiftcard, "salary" to Icons.Filled.Payments,
    "farm" to Icons.Filled.Eco, "freelance" to Icons.Filled.Work, "otherin" to Icons.Filled.Payments,
    "goal" to Icons.Filled.Flag, "bus" to Icons.Filled.DirectionsBus,
)
private val tint: Map<String, Pair<Color, Color>> = mapOf(
    "food" to (Color(0xFFFFB347) to Color(0xFFF2762E)), "fuel" to (Color(0xFF5EEAD4) to Color(0xFF0E9F8F)),
    "bill" to (Color(0xFF7DB5FF) to Color(0xFF3A72E0)), "shop" to (Color(0xFFFF9EC7) to Color(0xFFE0457F)),
    "edu" to (Color(0xFFC4A8FF) to Color(0xFF7C4DDB)), "health" to (Color(0xFF86EFAC) to Color(0xFF16A34A)),
    "fun" to (Color(0xFFFDE68A) to Color(0xFFD99A06)), "trip" to (Color(0xFF93C5FD) to Color(0xFF2563EB)),
    "goal" to (Color(0xFFF2B544) to Color(0xFFD9822B)),
)
val iconKeys: List<String> = listOf("food", "fuel", "bill", "shop", "edu", "health", "fun", "trip", "bus", "other")
private val incomeTint = Color(0xFF86EFAC) to Color(0xFF16A34A)

@Composable
fun IconTile(key: String, size: Int = 44) {
    val (a, b) = tint[key] ?: incomeTint
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.32f).dp))
            .background(Brush.linearGradient(listOf(a, b))),
        contentAlignment = Alignment.Center,
    ) { Icon(iconMap[key] ?: Icons.Filled.Category, null, tint = Color.White, modifier = Modifier.size((size * 0.52f).dp)) }
}

// ---- Bottom bar -----------------------------------------------------------------------------

enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Filled.Home),
    Activity("activity", "Activity", Icons.Filled.SwapVert),
    Insights("insights", "Insights", Icons.Filled.InsertChart),
    Account("account", "Account", Icons.Filled.AccountCircle),
}

@Composable
fun GlassBar(current: String?, onTab: (Tab) -> Unit, onAdd: () -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.fillMaxWidth().height(68.dp).clip(shape).background(pal.bar)
                .border(BorderStroke(1.dp, pal.cardBorder), shape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarItem(Tab.Home, current, onTab); BarItem(Tab.Activity, current, onTab)
            Box(Modifier.weight(1f)) {}
            BarItem(Tab.Insights, current, onTab); BarItem(Tab.Account, current, onTab)
        }
        Box(
            Modifier.padding(bottom = 22.dp).size(60.dp).clip(CircleShape).background(pal.amber).clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Add, "Add entry", tint = pal.onAmber, modifier = Modifier.size(30.dp)) }
    }
}

@Composable
private fun RowScope.BarItem(t: Tab, current: String?, onTab: (Tab) -> Unit) {
    val on = current == t.route
    Column(
        Modifier.weight(1f).clickable { onTab(t) }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(t.icon, t.label, tint = if (on) pal.teal else pal.sub, modifier = Modifier.size(24.dp))
        Text(t.label, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) pal.teal else pal.sub)
    }
}
