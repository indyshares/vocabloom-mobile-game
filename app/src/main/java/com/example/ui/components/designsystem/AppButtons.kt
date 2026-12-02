package com.example.ui.components.designsystem

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.clay.ClayActionTile
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.theme.AppRadius
import com.example.ui.theme.AppTheme

enum class AppButtonVariant {
    PRIMARY,
    SECONDARY,
    SUCCESS,
    ERROR,
    NEUTRAL,
    OUTLINE
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AppButtonVariant = AppButtonVariant.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    containerColorOverride: Color? = null,
    contentColorOverride: Color? = null,
    cornerRadius: Dp = AppRadius.button,
    minHeight: Dp = 52.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val clayStyle = when (variant) {
        AppButtonVariant.PRIMARY -> ClayButtonStyle.PRIMARY
        AppButtonVariant.SECONDARY -> ClayButtonStyle.SECONDARY
        AppButtonVariant.SUCCESS -> ClayButtonStyle.SUCCESS
        AppButtonVariant.ERROR -> ClayButtonStyle.ERROR
        AppButtonVariant.NEUTRAL -> ClayButtonStyle.NEUTRAL
        AppButtonVariant.OUTLINE -> ClayButtonStyle.OUTLINE
    }
    ClayButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        style = clayStyle,
        enabled = enabled,
        isLoading = isLoading,
        containerColorOverride = containerColorOverride,
        contentColorOverride = contentColorOverride,
        cornerRadius = cornerRadius,
        minHeight = minHeight,
        contentPadding = contentPadding,
        leadingIcon = leadingIcon
    )
}

@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AppTheme.colors.surfaceElevated,
    borderColor: Color = AppTheme.colors.border,
    cornerRadius: Dp = 16.dp,
    size: Dp = 48.dp,
    content: @Composable () -> Unit
) {
    ClayIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        containerColor = containerColor,
        borderColor = borderColor,
        cornerRadius = cornerRadius,
        size = size,
        content = content
    )
}

@Composable
fun AppActionTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AppTheme.colors.surfaceElevated,
    borderColor: Color = AppTheme.colors.border,
    cornerRadius: Dp = 18.dp,
    minHeight: Dp = 58.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    ClayActionTile(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        containerColor = containerColor,
        borderColor = borderColor,
        cornerRadius = cornerRadius,
        minHeight = minHeight,
        contentPadding = contentPadding,
        content = content
    )
}
