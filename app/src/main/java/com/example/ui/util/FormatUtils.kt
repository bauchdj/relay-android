package com.example.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.GroupAmber
import com.example.ui.theme.GroupRose
import com.example.ui.theme.GroupTeal
import com.example.ui.theme.GroupViolet
import com.example.ui.theme.MintSecondary
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GroupColorOption(
    val key: String,
    val label: String,
    val color: Color
)

data class GroupIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

val GroupColorOptions = listOf(
    GroupColorOption("cobalt", "Cobalt", CobaltPrimary),
    GroupColorOption("mint", "Mint", MintSecondary),
    GroupColorOption("coral", "Coral", CoralTertiary),
    GroupColorOption("amber", "Amber", GroupAmber),
    GroupColorOption("violet", "Violet", GroupViolet),
    GroupColorOption("rose", "Rose", GroupRose),
    GroupColorOption("teal", "Teal", GroupTeal)
)

val GroupIconOptions = listOf(
    GroupIconOption("group", "Circle", Icons.Rounded.Groups),
    GroupIconOption("home", "Family", Icons.Rounded.Home),
    GroupIconOption("work", "Work", Icons.Rounded.Work),
    GroupIconOption("heart", "Friends", Icons.Rounded.Favorite),
    GroupIconOption("chat", "Chats", Icons.Rounded.Forum),
    GroupIconOption("spark", "Social", Icons.Rounded.AutoAwesome),
    GroupIconOption("promo", "Broadcast", Icons.Rounded.Campaign)
)

fun groupColorForKey(key: String): Color {
    return GroupColorOptions.firstOrNull { it.key == key }?.color ?: CobaltPrimary
}

fun groupIconForKey(key: String): ImageVector {
    return GroupIconOptions.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Groups
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val df = DecimalFormat("#.#")
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${df.format(bytes / 1024.0)} KB"
        bytes < 1024L * 1024L * 1024L -> "${df.format(bytes / (1024.0 * 1024.0))} MB"
        else -> "${df.format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
    }
}

fun formatRelativeTime(timestampMs: Long): String {
    val now = System.currentTimeMillis()
    val diff = (now - timestampMs).coerceAtLeast(0L)
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour

    return when {
        diff < minute -> "Just now"
        diff < hour -> "${diff / minute}m ago"
        diff < day -> "${diff / hour}h ago"
        diff < 2 * day -> "Yesterday"
        diff < 7 * day -> "${diff / day}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMs))
    }
}
