package com.gustirafi.gopaysoundlistener.ui.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.gustirafi.gopaysoundlistener.R
import com.gustirafi.gopaysoundlistener.data.AppLanguage
import com.gustirafi.gopaysoundlistener.data.AppMode
import com.gustirafi.gopaysoundlistener.data.ChimeSoundOption
import com.gustirafi.gopaysoundlistener.data.FilterMode
import com.gustirafi.gopaysoundlistener.data.MerchantCategory
import java.util.Locale

private class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

fun resolveLocale(language: AppLanguage): Locale {
    return when (language) {
        AppLanguage.SYSTEM -> {
            val sysLocale = Resources.getSystem().configuration.locales[0] ?: Locale.getDefault()
            if (sysLocale.language.equals("id", ignoreCase = true) ||
                sysLocale.language.equals("in", ignoreCase = true)
            ) {
                Locale("in", "ID")
            } else {
                Locale.ENGLISH
            }
        }
        AppLanguage.INDONESIAN -> Locale("in", "ID")
        AppLanguage.ENGLISH -> Locale.ENGLISH
    }
}

fun Context.withAppLanguage(language: AppLanguage): Context {
    val locale = resolveLocale(language)
    val config = Configuration(resources.configuration).apply {
        setLocale(locale)
        setLocales(LocaleList(locale))
    }
    val localized = createConfigurationContext(config)
    return LocalizedContextWrapper(this, localized.resources)
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.SYSTEM }

@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val localizedContext = remember(language, baseContext, baseConfig) {
        baseContext.withAppLanguage(language)
    }
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        content = content
    )
}

@Composable
fun AppMode.localizedTitle(): String = when (this) {
    AppMode.SINGLE_DEVICE -> stringResource(R.string.mode_single_title)
    AppMode.LISTENER_ONLY -> stringResource(R.string.mode_listener_title)
    AppMode.SPEAKER_ONLY -> stringResource(R.string.mode_speaker_title)
}

@Composable
fun AppMode.localizedShortTitle(): String = when (this) {
    AppMode.SINGLE_DEVICE -> stringResource(R.string.mode_single_short)
    AppMode.LISTENER_ONLY -> stringResource(R.string.mode_listener_short)
    AppMode.SPEAKER_ONLY -> stringResource(R.string.mode_speaker_short)
}

@Composable
fun AppMode.localizedDescription(): String = when (this) {
    AppMode.SINGLE_DEVICE -> stringResource(R.string.mode_single_desc)
    AppMode.LISTENER_ONLY -> stringResource(R.string.mode_listener_desc)
    AppMode.SPEAKER_ONLY -> stringResource(R.string.mode_speaker_desc)
}

@Composable
fun MerchantCategory.localizedLabel(): String = when (this) {
    MerchantCategory.EWALLET -> stringResource(R.string.category_ewallet)
    MerchantCategory.BANK -> stringResource(R.string.category_bank)
    MerchantCategory.CUSTOM -> stringResource(R.string.category_custom)
}

@Composable
fun FilterMode.localizedLabel(): String = when (this) {
    FilterMode.STRICT_INCOMING -> stringResource(R.string.filter_mode_strict_label)
    FilterMode.AMOUNT_ONLY -> stringResource(R.string.filter_mode_amount_label)
    FilterMode.ALL_NOTIFICATIONS -> stringResource(R.string.filter_mode_all_label)
}

@Composable
fun FilterMode.localizedDescription(): String = when (this) {
    FilterMode.STRICT_INCOMING -> stringResource(R.string.filter_mode_strict_desc)
    FilterMode.AMOUNT_ONLY -> stringResource(R.string.filter_mode_amount_desc)
    FilterMode.ALL_NOTIFICATIONS -> stringResource(R.string.filter_mode_all_desc)
}

@Composable
fun ChimeSoundOption.localizedLabel(): String = when (this) {
    ChimeSoundOption.CLASSIC -> stringResource(R.string.chime_classic_label)
    ChimeSoundOption.MODERN -> stringResource(R.string.chime_modern_label)
    ChimeSoundOption.COIN -> stringResource(R.string.chime_coin_label)
    ChimeSoundOption.SOFT -> stringResource(R.string.chime_soft_label)
    ChimeSoundOption.ALERT -> stringResource(R.string.chime_alert_label)
    ChimeSoundOption.CUSTOM -> stringResource(R.string.chime_custom_label)
}

@Composable
fun ChimeSoundOption.localizedShortLabel(): String = when (this) {
    ChimeSoundOption.CLASSIC -> stringResource(R.string.chime_classic_short)
    ChimeSoundOption.MODERN -> stringResource(R.string.chime_modern_short)
    ChimeSoundOption.COIN -> stringResource(R.string.chime_coin_short)
    ChimeSoundOption.SOFT -> stringResource(R.string.chime_soft_short)
    ChimeSoundOption.ALERT -> stringResource(R.string.chime_alert_short)
    ChimeSoundOption.CUSTOM -> stringResource(R.string.chime_custom_short)
}

@Composable
fun AppLanguage.localizedLabel(): String = when (this) {
    AppLanguage.SYSTEM -> stringResource(R.string.language_system)
    AppLanguage.INDONESIAN -> stringResource(R.string.language_indonesian)
    AppLanguage.ENGLISH -> stringResource(R.string.language_english)
}
