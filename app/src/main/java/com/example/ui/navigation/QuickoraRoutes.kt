package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

object QuickoraRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val ALL_TOOLS = "all_tools"
    const val CATEGORY_BASE = "category"
    const val CATEGORY = "category/{categoryId}"
    const val TOOL_BASE = "tool"
    const val TOOL_DETAIL = "tool/{toolId}"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val LANGUAGE = "language"
    const val PREMIUM = "premium"
    const val HELP = "help"
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val ABOUT = "about"
    const val PERMISSIONS = "permissions"
    const val PDF_UTILITIES_BASE = "pdf_utilities"
    const val PDF_UTILITIES = "pdf_utilities/{toolId}"
    const val IMAGE_TOOLS_BASE = "image_tools"
    const val IMAGE_TOOLS = "image_tools/{toolId}"
    const val CALCULATORS_BASE = "calculators"
    const val CALCULATORS = "calculators/{toolId}"
    const val FILE_TOOLS_BASE = "file_tools"
    const val FILE_TOOLS = "file_tools/{toolId}"
    const val DAILY_UTILITIES_BASE = "daily_utilities"
    const val DAILY_UTILITIES = "daily_utilities/{toolId}"

    fun categoryRoute(categoryId: String): String = "$CATEGORY_BASE/$categoryId"
    fun toolRoute(toolId: String): String = "$TOOL_BASE/$toolId"
    fun pdfUtilitiesRoute(toolId: String = "pdf_merger"): String = "$PDF_UTILITIES_BASE/$toolId"
    fun imageToolsRoute(toolId: String = "image_compressor"): String = "$IMAGE_TOOLS_BASE/$toolId"
    fun calculatorsRoute(toolId: String = "basic_calculator"): String = "$CALCULATORS_BASE/$toolId"
    fun fileToolsRoute(toolId: String = "file_format_inspector"): String = "$FILE_TOOLS_BASE/$toolId"
    fun dailyUtilitiesRoute(toolId: String = "password_generator"): String = "$DAILY_UTILITIES_BASE/$toolId"
}

enum class BottomNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(
        route = QuickoraRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
    ),
    FAVORITES(
        route = QuickoraRoutes.FAVORITES,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Rounded.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_favorites",
    ),
    PROFILE(
        route = QuickoraRoutes.PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.PersonOutline,
        testTag = "nav_profile",
    ),
}
