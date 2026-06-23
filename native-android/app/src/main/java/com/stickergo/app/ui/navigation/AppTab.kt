package com.stickergo.app.ui.navigation

import androidx.annotation.DrawableRes
import com.stickergo.app.R

enum class AppTab(
    val route: String,
    val label: String,
    @DrawableRes val selectedIcon: Int,
    @DrawableRes val unselectedIcon: Int
) {
    Home("home", "任务", R.drawable.ic_nav_home_filled, R.drawable.ic_nav_home_outline),
    Shop("shop", "商店", R.drawable.ic_nav_shop_filled, R.drawable.ic_nav_shop_outline),
    Records("records", "记录", R.drawable.ic_nav_records_filled, R.drawable.ic_nav_records_outline),
    Badges("badges", "徽章", R.drawable.ic_nav_badges_filled, R.drawable.ic_nav_badges_outline),
    Profile("profile", "我的", R.drawable.ic_nav_profile_filled, R.drawable.ic_nav_profile_outline)
}
