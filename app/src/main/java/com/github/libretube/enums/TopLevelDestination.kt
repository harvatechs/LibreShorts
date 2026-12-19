package com.github.libretube.enums

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.github.libretube.R

enum class TopLevelDestination(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int
) {
    Home("home", R.string.startpage, R.drawable.ic_home),
    Explore("explore", R.string.explore, R.drawable.ic_explore),
    Saved("saved", R.string.library, R.drawable.ic_bookmark_outlined),
    Profile("profile", R.string.profile, R.drawable.ic_person)
}
