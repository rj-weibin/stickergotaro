package com.stickergo.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stickergo.app.R

/**
 * App icon resources for use throughout the UI.
 * These replace emoji text with polished SVG vector drawables.
 */
object AppIcons {
    val Lightning = R.drawable.ic_lightning
    val Trophy = R.drawable.ic_trophy
    val Magnet = R.drawable.ic_magnet
    val Fire = R.drawable.ic_fire
    val Diamond = R.drawable.ic_diamond
    val Lock = R.drawable.ic_lock
    val Sparkle = R.drawable.ic_sparkle
    val Gift = R.drawable.ic_gift
    val Star = R.drawable.ic_star
    val Settings = R.drawable.ic_settings
    val Clipboard = R.drawable.ic_clipboard
    val BookOpen = R.drawable.ic_book_open
    val Warning = R.drawable.ic_warning
    val Coin = R.drawable.ic_coin
    val Medal = R.drawable.ic_medal
    val NoteEdit = R.drawable.ic_note_edit
    val Check = R.drawable.ic_check
}

@Composable
fun AppIcon(
    icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Color.Unspecified
) {
    Icon(
        painter = painterResource(id = icon),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint
    )
}
