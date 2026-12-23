package com.rootine.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class IconOption(val key: String, val icon: ImageVector)

object RootineIcons {
    val options: List<IconOption> = listOf(
        IconOption("wb_sunny", Icons.Rounded.WbSunny),
        IconOption("nightlight", Icons.Rounded.Nightlight),
        IconOption("bedtime", Icons.Rounded.Bedtime),
        IconOption("fitness_center", Icons.Rounded.FitnessCenter),
        IconOption("self_improvement", Icons.Rounded.SelfImprovement),
        IconOption("spa", Icons.Rounded.Spa),
        IconOption("coffee", Icons.Rounded.Coffee),
        IconOption("water_drop", Icons.Rounded.WaterDrop),
        IconOption("restaurant", Icons.Rounded.Restaurant),
        IconOption("menu_book", Icons.Rounded.MenuBook),
        IconOption("school", Icons.Rounded.School),
        IconOption("work", Icons.Rounded.Work),
        IconOption("code", Icons.Rounded.Code),
        IconOption("directions_walk", Icons.Rounded.DirectionsWalk),
        IconOption("music_note", Icons.Rounded.MusicNote),
        IconOption("brush", Icons.Rounded.Brush),
        IconOption("alarm", Icons.Rounded.Alarm),
        IconOption("bolt", Icons.Rounded.Bolt),
        IconOption("favorite", Icons.Rounded.Favorite),
        IconOption("check_circle", Icons.Rounded.CheckCircle)
    )

    val colorHexOptions: List<String> = listOf(
        "#3D6B59",
        "#1E607A",
        "#2B5B3F",
        "#42526B",
        "#9E5B12",
        "#6A3D6E",
        "#B04A4A",
        "#2C7A7B"
    )

    fun byKey(key: String): ImageVector {
        return options.find { it.key == key }?.icon ?: Icons.Rounded.WbSunny
    }

    fun parseColorHex(hex: String?, fallback: Color = Color(0xFF3D6B59)): Color {
        if (hex.isNullOrBlank()) return fallback
        return runCatching {
            Color(android.graphics.Color.parseColor(hex))
        }.getOrDefault(fallback)
    }
}
