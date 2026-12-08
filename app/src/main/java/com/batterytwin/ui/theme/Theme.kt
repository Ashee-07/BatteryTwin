package com.batterytwin.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val Scheme = darkColorScheme(
    primary = Kelly, onPrimary = Night,
    primaryContainer = Moss, onPrimaryContainer = TextMain,
    secondary = Moss, onSecondary = TextMain,
    secondaryContainer = Forest, onSecondaryContainer = TextMain,
    tertiary = Kelly, onTertiary = Night,
    background = Night, onBackground = TextMain,
    surface = Forest, onSurface = TextMain,
    surfaceVariant = Forest, onSurfaceVariant = TextDim,
    surfaceTint = Kelly,
    outline = Moss, outlineVariant = Forest,
    error = Danger, onError = TextMain
)

@Composable
fun BatteryTwinTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Scheme, content = content)

@Composable
fun appSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Night, checkedTrackColor = Kelly,
    uncheckedThumbColor = TextDim, uncheckedTrackColor = Forest, uncheckedBorderColor = Moss
)

@Composable
fun appChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Forest, labelColor = TextMain,
    selectedContainerColor = Kelly, selectedLabelColor = Night
)

@Composable
fun appFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Kelly, unfocusedBorderColor = Moss,
    focusedLabelColor = Kelly, unfocusedLabelColor = TextDim,
    focusedTextColor = TextMain, unfocusedTextColor = TextMain, cursorColor = Kelly
)
