package com.stickergo.app.ui.theme

import androidx.compose.ui.graphics.Color

// Brand colors (matching original web app)
val BrandPrimary = Color(0xFF6366F1)     // Indigo 500
val BrandSecondary = Color(0xFFA855F7)   // Purple 500
val BrandAccent = Color(0xFFEC4899)      // Pink 500

// Aliases
val Primary = BrandPrimary
val PrimaryVariant = Color(0xFF4F46E5)
val OnPrimary = Color.White

val Secondary = BrandSecondary
val OnSecondary = Color.White

// Background - light blue tint like original
val Background = Color(0xFFF8FAFF)
val PageBackground = Color(0xFFEFF6FF)
val Surface = Color(0xFFFFFFFF)
val SurfaceGlass = Color(0xFFFFFFFF) // Use pure white for cleaner cards in Android without blur
val OnBackground = Color(0xFF1E293B)
val OnSurface = Color(0xFF334155)
val TextSub = Color(0xFF64748B)          // text-sub secondary gray

// Soft colored backgrounds for cards
val BgBlue = Color(0xFFE0E7FF)
val BgPink = Color(0xFFFCE7F3)
val BgYellow = Color(0xFFFEF3C7)
val BgGreen = Color(0xFFDCFCE7)
val BgPurple = Color(0xFFEDE9FE)

// Dark theme variants
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkOnBackground = Color(0xFFF1F5F9)
val DarkOnSurface = Color(0xFFCBD5E1)

// Status/Accent colors
val Success = Color(0xFF10B981)
val Error = Color(0xFFEF4444)
val Warning = Color(0xFFF59E0B)
val Info = Color(0xFF0EA5E9)

// Tab accent
val HomePurple = Color(0xFF8B5CF6)
val ShopAmber = Color(0xFFF59E0B)
val RecordCyan = Color(0xFF06B6D4)
val BadgeIndigo = Color(0xFF6366F1)
val ProfileSlate = Color(0xFF64748B)

// Magnet/Star token colors
val MagnetGold = Color(0xFFF59E0B)
val StarPurple = Color(0xFF8B5CF6)

// Gradient helpers
val GradientIndigoPurple = listOf(Color(0xFF6366F1), Color(0xFFA855F7)) // Brand Primary to Secondary, good contrast with white
val GradientAmberOrange = listOf(Color(0xFFF59E0B), Color(0xFFEA580C))
val GradientPinkRose = listOf(Color(0xFFEC4899), Color(0xFFE11D48))
