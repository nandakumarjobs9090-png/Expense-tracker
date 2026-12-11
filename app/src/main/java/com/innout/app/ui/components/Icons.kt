package com.innout.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Games
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Category and insight icons stored as short string keys using one uniform rounded stroke set.
 */
object AppIcons {
    private val all: Map<String, ImageVector> = mapOf(
        // built-in categories
        "cart" to Icons.Rounded.LocalGroceryStore,
        "restaurant" to Icons.Rounded.Restaurant,
        "home" to Icons.Rounded.Home,
        "bag" to Icons.Rounded.ShoppingBag,
        "tv" to Icons.Rounded.Tv,
        "car" to Icons.Rounded.DirectionsCar,
        "bolt" to Icons.Rounded.Bolt,
        "repeat" to Icons.Rounded.Repeat,
        "heart" to Icons.Rounded.Favorite,
        "book" to Icons.Rounded.Book,
        "more" to Icons.Rounded.MoreHoriz,
        // extra choices for custom categories
        "coffee" to Icons.Rounded.LocalCafe,
        "paw" to Icons.Rounded.Pets,
        "gift" to Icons.Rounded.Redeem,
        "flight" to Icons.Rounded.Flight,
        "fitness" to Icons.Rounded.FitnessCenter,
        "music" to Icons.Rounded.MusicNote,
        "games" to Icons.Rounded.Games,
        "phone" to Icons.Rounded.Smartphone,
        "clothes" to Icons.Rounded.Checkroom,
        "school" to Icons.Rounded.School,
        "work" to Icons.Rounded.Work,
        "tools" to Icons.Rounded.Build,
        "baby" to Icons.Rounded.ChildCare,
        "cake" to Icons.Rounded.Cake,
        "bank" to Icons.Rounded.AccountBalance,
        "money" to Icons.Rounded.AttachMoney,
        // insight / pattern icons
        "warning" to Icons.Rounded.Warning,
        "bell" to Icons.Rounded.Notifications,
        "check" to Icons.Rounded.CheckCircle,
        "trend_up" to Icons.Rounded.TrendingUp,
        "trend_down" to Icons.Rounded.TrendingDown,
        "chart" to Icons.Rounded.ShowChart,
        "party" to Icons.Rounded.Celebration,
        "calendar_plus" to Icons.Rounded.CalendarMonth,
        "calendar_alert" to Icons.Rounded.EventBusy,
        "briefcase" to Icons.Rounded.Work,
        "equal" to Icons.Rounded.Equalizer,
        "pulse" to Icons.Rounded.Timeline,
        // analytics summary cards
        "arrow_down" to Icons.Rounded.ArrowDownward,
        "net" to Icons.Rounded.Balance,
        "schedule" to Icons.Rounded.Schedule,
        "pie" to Icons.Rounded.PieChart,
        "calendar" to Icons.Rounded.CalendarToday,
    )

    /** Icons offered when creating or editing a custom category. */
    val pickable: List<String> = listOf(
        "cart", "restaurant", "coffee", "home", "bag", "clothes", "tv", "games", "music", "car", "flight",
        "bolt", "phone", "repeat", "heart", "fitness", "paw", "baby", "gift", "cake", "book", "school",
        "work", "tools", "bank", "money", "more",
    )

    fun vector(key: String): ImageVector = all[key] ?: Icons.Rounded.MoreHoriz
}

/** Calmed, desaturated category colours. */
val categoryPalette: List<String> = listOf(
    "#3B9E6D", "#369996", "#458FAF", "#4A74C4", "#6664B8", "#945EC2",
    "#C75875", "#C95B55", "#CC8844", "#BFA03F", "#8F7A62", "#717B8A",
)

@Composable
fun AppIcon(key: String, modifier: Modifier = Modifier, tint: Color = Color.Unspecified, contentDescription: String? = null) {
    Icon(imageVector = AppIcons.vector(key), contentDescription = contentDescription, modifier = modifier, tint = tint)
}
