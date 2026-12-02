package com.example.ui.components.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.clay.ClayBottomSheet
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClaySearchField
import com.example.ui.theme.AppRadius
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ClayElevation

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = AppTheme.colors.surface,
    borderColor: Color = AppTheme.colors.border,
    cornerRadius: Dp = AppRadius.card,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    ClayCard(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        containerColor = containerColor,
        borderColor = borderColor,
        cornerRadius = cornerRadius,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun AppElevatedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = AppTheme.colors.surfaceElevated,
    borderColor: Color = AppTheme.colors.border,
    cornerRadius: Dp = AppRadius.heroCard,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    ClayElevatedCard(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        containerColor = containerColor,
        borderColor = borderColor,
        cornerRadius = cornerRadius,
        lipHeight = ClayElevation.lipMd,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    dismissButton: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ClayDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        modifier = modifier,
        icon = icon,
        dismissButton = dismissButton,
        confirmButton = confirmButton,
        content = content
    )
}

@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    ClayBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        content = content
    )
}

@Composable
fun AppBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = AppTheme.colors.successContainer,
    contentColor: Color = AppTheme.colors.onSuccessContainer,
    borderColor: Color = AppTheme.colors.success.copy(alpha = 0.45f),
    leadingIcon: @Composable (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AppChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    selectedColor: Color = AppTheme.colors.primary,
    selectedContainerColor: Color = AppTheme.colors.primaryContainer,
    selectedContentColor: Color = AppTheme.colors.onPrimaryContainer,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    ClayFilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        selectedColor = selectedColor,
        selectedContainerColor = selectedContainerColor,
        selectedContentColor = selectedContentColor,
        leadingIcon = leadingIcon
    )
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null
) {
    ClaySearchField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        modifier = modifier,
        inputTestTag = inputTestTag
    )
}

@Composable
fun <T> AppSegmentedControl(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = c.surfaceSecondary,
        border = BorderStroke(1.dp, c.border)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                Surface(
                    onClick = { onSelect(item) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) c.surface else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, c.primary.copy(alpha = 0.45f)) else null,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelOf(item),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (selected) c.primary else c.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
