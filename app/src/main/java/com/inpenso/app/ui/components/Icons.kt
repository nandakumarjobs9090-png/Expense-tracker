package com.inpenso.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Category and insight icons are stored as short string keys (never as Material class names), so the saved
 * data stays valid if an icon is swapped later. Unknown keys fall back to a generic "more" icon.
 */
object AppIcons {
    private val all: Map<String, ImageVector> = mapOf(
        // built-in categories
        "cart" to Icons.Filled.LocalGroceryStore,
        "restaurant" to Icons.Filled.Restaurant,
        "home" to Icons.Filled.Home,
        "bag" to Icons.Filled.ShoppingBag,
        "tv" to Icons.Filled.Tv,
        "car" to Icons.Filled.DirectionsCar,
        "bolt" to Icons.Filled.Bolt,
        "repeat" to Icons.Filled.Repeat,
        "heart" to Icons.Filled.Favorite,
        "book" to Icons.Filled.Book,
        "more" to Icons.Filled.MoreHoriz,
        // extra choices for custom categories
        "coffee" to Icons.Filled.LocalCafe,
        "paw" to Icons.Filled.Pets,
        "gift" to Icons.Filled.Redeem,
        "flight" to Icons.Filled.Flight,
        "fitness" to Icons.Filled.FitnessCenter,
        "music" to Icons.Filled.MusicNote,
        "games" to Icons.Filled.Games,
        "phone" to Icons.Filled.Smartphone,
        "clothes" to Icons.Filled.Checkroom,
        "school" to Icons.Filled.School,
        "work" to Icons.Filled.Work,
        "tools" to Icons.Filled.Build,
        "baby" to Icons.Filled.ChildCare,
        "cake" to Icons.Filled.Cake,
        "bank" to Icons.Filled.AccountBalance,
        "money" to Icons.Filled.AttachMoney,
        // insight / pattern icons
        "warning" to Icons.Filled.Warning,
        "bell" to Icons.Filled.Notifications,
        "check" to Icons.Filled.CheckCircle,
        "trend_up" to Icons.Filled.TrendingUp,
        "trend_down" to Icons.Filled.TrendingDown,
        "chart" to Icons.Filled.ShowChart,
        "party" to Icons.Filled.Celebration,
        "calendar_plus" to Icons.Filled.CalendarMonth,
        "calendar_alert" to Icons.Filled.EventBusy,
        "briefcase" to Icons.Filled.Work,
        "equal" to Icons.Filled.Equalizer,
        "pulse" to Icons.Filled.Timeline,
        // analytics summary cards
        "arrow_down" to Icons.Filled.ArrowDownward,
        "net" to Icons.Filled.Balance,
        "schedule" to Icons.Filled.Schedule,
        "pie" to Icons.Filled.PieChart,
        "calendar" to Icons.Filled.CalendarToday,
    )

    /** Icons offered when creating or editing a custom category. */
    val pickable: List<String> = listOf(
        "cart", "restaurant", "coffee", "home", "bag", "clothes", "tv", "games", "music", "car", "flight",
        "bolt", "phone", "repeat", "heart", "fitness", "paw", "baby", "gift", "cake", "book", "school",
        "work", "tools", "bank", "money", "more",
    )

    fun vector(key: String): ImageVector = all[key] ?: Icons.Filled.MoreHoriz
}

/** Colours offered when creating or editing a custom category. */
val categoryPalette: List<String> = listOf(
    "#34C759", "#00C7BE", "#30B0C7", "#007AFF", "#5856D6", "#AF52DE",
    "#FF2D55", "#FF3B30", "#FF9500", "#FFCC00", "#A2845E", "#8E8E93",
)

@Composable
fun AppIcon(key: String, modifier: Modifier = Modifier, tint: Color = Color.Unspecified, contentDescription: String? = null) {
    Icon(imageVector = AppIcons.vector(key), contentDescription = contentDescription, modifier = modifier, tint = tint)
}
