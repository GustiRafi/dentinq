package com.gustirafi.dentiq.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gustirafi.dentiq.ui.i18n.LocalAppLanguage
import com.gustirafi.dentiq.ui.i18n.ProvideAppLanguage

val LimePrimary = Color(0xFF7AB51D)
val LimeHero = Color(0xFFD5EFA6)
val LimeChip = Color(0xFFBFE37F)
val LimeSoft = Color(0xFFEEF8DA)
val LimeDeep = Color(0xFF1A2E05)
val PositiveGreen = Color(0xFF4D7C0F)
val SoftCardBg = Color(0xFFF6F7F4)
val TextPrimary = Color(0xFF111827)
val TextMuted = Color(0xFF6B7280)
val DividerSubtle = Color(0xFFE5E7EB)

val AmberWarning = Color(0xFFD97706)
val RedError = Color(0xFFDC2626)
val GreenSuccess = Color(0xFF4D7C0F)

@Immutable
data class PaySoundExtraColors(
    val isDark: Boolean,
    val heroCardBg: Color,
    val heroTitleColor: Color,
    val heroAmountColor: Color,
    val heroActionBg: Color,
    val heroActionContent: Color,
    val heroInnerPanelBg: Color,
    val heroInnerAccentBg: Color,
    val heroInnerAccentIcon: Color,
    val statusPillBg: Color,
    val statusPillContent: Color,
    val positiveAmount: Color,
    val warningColor: Color,
    val successColor: Color,
    val errorColor: Color
)

private val LightExtraColors = PaySoundExtraColors(
    isDark = false,
    heroCardBg = LimeHero,
    heroTitleColor = LimeDeep.copy(alpha = 0.85f),
    heroAmountColor = Color(0xFF111827),
    heroActionBg = LimeChip,
    heroActionContent = LimeDeep,
    heroInnerPanelBg = LimeSoft,
    heroInnerAccentBg = LimeDeep,
    heroInnerAccentIcon = Color.White,
    statusPillBg = Color.White,
    statusPillContent = LimeDeep,
    positiveAmount = PositiveGreen,
    warningColor = AmberWarning,
    successColor = GreenSuccess,
    errorColor = RedError
)

private val DarkExtraColors = PaySoundExtraColors(
    isDark = true,
    heroCardBg = Color(0xFF223312),
    heroTitleColor = Color(0xFFD5EFA6).copy(alpha = 0.85f),
    heroAmountColor = Color(0xFFF3F4F6),
    heroActionBg = Color(0xFF314A1A),
    heroActionContent = Color(0xFFE7F7C8),
    heroInnerPanelBg = Color(0xFF18240E),
    heroInnerAccentBg = Color(0xFF8FD129),
    heroInnerAccentIcon = Color(0xFF142404),
    statusPillBg = Color(0xFF263817),
    statusPillContent = Color(0xFFE7F7C8),
    positiveAmount = Color(0xFFA3E635),
    warningColor = Color(0xFFFBBF24),
    successColor = Color(0xFFA3E635),
    errorColor = Color(0xFFF87171)
)

val LocalPaySoundExtraColors = staticCompositionLocalOf { LightExtraColors }

private val LightColors = lightColorScheme(
    primary = LimePrimary,
    onPrimary = Color.White,
    primaryContainer = LimeSoft,
    onPrimaryContainer = LimeDeep,
    secondary = PositiveGreen,
    onSecondary = Color.White,
    secondaryContainer = LimeHero,
    onSecondaryContainer = LimeDeep,
    background = Color.White,
    onBackground = TextPrimary,
    surface = Color.White,
    onSurface = TextPrimary,
    surfaceVariant = SoftCardBg,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SoftCardBg,
    surfaceContainer = SoftCardBg,
    surfaceContainerHigh = DividerSubtle,
    surfaceContainerHighest = DividerSubtle,
    outline = Color(0xFF9CA3AF),
    outlineVariant = DividerSubtle,
    error = RedError
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD129),
    onPrimary = Color(0xFF142404),
    primaryContainer = Color(0xFF284208),
    onPrimaryContainer = Color(0xFFD5EFA6),
    secondary = Color(0xFFA3E635),
    onSecondary = Color(0xFF142404),
    secondaryContainer = Color(0xFF365314),
    onSecondaryContainer = Color(0xFFEEF8DA),
    background = Color(0xFF0F140B),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF161C12),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF20281B),
    onSurfaceVariant = Color(0xFF9CA3AF),
    surfaceContainerLowest = Color(0xFF0F140B),
    surfaceContainerLow = Color(0xFF161C12),
    surfaceContainer = Color(0xFF20281B),
    surfaceContainerHigh = Color(0xFF2D3827),
    surfaceContainerHighest = Color(0xFF3A4733),
    outline = Color(0xFF4B5563),
    outlineVariant = Color(0xFF283222),
    error = Color(0xFFF87171)
)

@Composable
fun CleanCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            content = content
        )
    }
}

@Composable
fun CleanSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val isDark = LocalPaySoundExtraColors.current.isDark
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = if (isDark) Color(0xFF142404) else Color.White,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = if (isDark) Color(0xFFD1D5DB) else Color.White,
            uncheckedTrackColor = if (isDark) Color(0xFF374151) else Color(0xFFD1D5DB),
            uncheckedBorderColor = Color.Transparent,
            disabledCheckedThumbColor = if (isDark) Color(0xFF1F2937) else Color.White.copy(alpha = 0.7f),
            disabledCheckedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            disabledUncheckedThumbColor = if (isDark) Color(0xFF6B7280) else Color.White.copy(alpha = 0.75f),
            disabledUncheckedTrackColor = if (isDark) Color(0xFF1F2937) else Color(0xFFE5E7EB),
            disabledUncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CompactEmptyStateRow(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun cleanTextFieldColors(): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary
)

@Composable
fun CleanTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = supportingText?.let { { Text(it) } },
        readOnly = readOnly,
        singleLine = singleLine,
        isError = isError,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(14.dp),
        colors = cleanTextFieldColors(),
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentLanguage = LocalAppLanguage.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    ) {
        ProvideAppLanguage(language = currentLanguage) {
            content()
        }
    }
}

@Composable
fun CleanDialog(
    onDismissRequest: () -> Unit,
    title: String,
    icon: ImageVector? = null,
    headerAction: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    CleanBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                headerAction?.invoke()
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dismissButton != null) {
                    dismissButton()
                    Spacer(Modifier.width(8.dp))
                }
                confirmButton()
            }
        }
    }
}

@Composable
fun PaySoundTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    CompositionLocalProvider(LocalPaySoundExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}
