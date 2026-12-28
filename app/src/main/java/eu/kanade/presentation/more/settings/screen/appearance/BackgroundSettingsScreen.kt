package eu.kanade.presentation.more.settings.screen.appearance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import mihon.feature.background.BackgroundFit
import mihon.feature.background.BackgroundPreferences
import mihon.feature.background.BackgroundPreset
import mihon.feature.background.BackgroundScope
import mihon.feature.background.BackgroundStorage
import mihon.feature.background.BackgroundType
import mihon.feature.background.MihoriAppBackground
import mihon.feature.background.restore
import mihon.feature.background.snapshot
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

class BackgroundSettingsScreen : Screen() {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val preferences = remember { BackgroundPreferences(Injekt.get<PreferenceStore>()) }
        val storage = remember { BackgroundStorage(context) }

        // Preferences aren't Compose state: bumping this key re-reads them for the live preview.
        var refresh by remember { mutableIntStateOf(0) }

        // KMK -->
        // Type/scope must be snapshot state: reading the preference during LazyColumn item
        // composition is cached, so switching type never revealed the conditional items
        // (e.g. the image picker button) when returning to this screen.
        var bgType by remember { mutableStateOf(preferences.type.get()) }
        var bgScope by remember { mutableStateOf(preferences.scope.get()) }
        // KMK <--

        val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                scope.launch {
                    when (val result = storage.import(uri, animated = preferences.type.get() == BackgroundType.GIF)) {
                        is BackgroundStorage.Result.Success -> {
                            // KMK -->
                            // Every import writes the same target filename, so deleting the
                            // previous path here would delete the file that was just imported.
                            val previousPath = preferences.imagePath.get()
                            if (previousPath != result.file.absolutePath) {
                                storage.delete(previousPath)
                            }
                            preferences.imagePath.set(result.file.absolutePath)
                            preferences.type.set(
                                if (result.file.extension == "gif") {
                                    BackgroundType.GIF
                                } else {
                                    BackgroundType.IMAGE
                                },
                            )
                            bgType = preferences.type.get()
                            // KMK <--
                            refresh++
                        }
                        is BackgroundStorage.Result.Failure -> {
                            context.toast(
                                when (result.reason) {
                                    BackgroundStorage.Reason.TOO_LARGE -> KMR.strings.background_import_too_large
                                    BackgroundStorage.Reason.BROKEN -> KMR.strings.background_import_broken
                                    BackgroundStorage.Reason.IO_ERROR -> KMR.strings.background_import_failed
                                },
                            )
                        }
                    }
                }
            }
        }

        Scaffold(
            topBar = {
                AppBar(
                    title = stringResource(KMR.strings.pref_category_background),
                    navigateUp = navigator::pop,
                )
            },
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    ) {
                        key(refresh) {
                            MihoriAppBackground(preferences = preferences)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    MaterialTheme.colorScheme.surface.copy(
                                        alpha = preferences.cardOpacity.get() / 100f * 0.5f,
                                    ),
                                ),
                        )
                        Text(
                            text = "Mihori",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }

                item {
                    SectionTitle(KMR.strings.background_type)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackgroundType.entries.forEach { type ->
                            FilterChip(
                                selected = bgType == type,
                                onClick = {
                                    preferences.type.set(type)
                                    bgType = type
                                    refresh++
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            when (type) {
                                                BackgroundType.NONE -> KMR.strings.background_type_none
                                                BackgroundType.COLOR -> KMR.strings.background_type_color
                                                BackgroundType.GRADIENT -> KMR.strings.background_type_gradient
                                                BackgroundType.IMAGE -> KMR.strings.background_type_image
                                                BackgroundType.GIF -> KMR.strings.background_type_gif
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                if (bgType == BackgroundType.COLOR) {
                    item {
                        SectionTitle(KMR.strings.background_color)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BackgroundColors.forEach { (value, label) ->
                                FilterChip(
                                    selected = preferences.color.get() == value,
                                    onClick = {
                                        preferences.color.set(value)
                                        refresh++
                                    },
                                    label = { Text(stringResource(label)) },
                                )
                            }
                        }
                    }
                }

                if (bgType == BackgroundType.GRADIENT) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BackgroundColors.forEach { (value, label) ->
                                FilterChip(
                                    selected = preferences.gradientStart.get() == value,
                                    onClick = {
                                        preferences.gradientStart.set(value)
                                        refresh++
                                    },
                                    label = { Text("A: " + stringResource(label)) },
                                )
                            }
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BackgroundColors.forEach { (value, label) ->
                                FilterChip(
                                    selected = preferences.gradientEnd.get() == value,
                                    onClick = {
                                        preferences.gradientEnd.set(value)
                                        refresh++
                                    },
                                    label = { Text("B: " + stringResource(label)) },
                                )
                            }
                        }
                    }
                }

                if (bgType == BackgroundType.IMAGE || bgType == BackgroundType.GIF) {
                    item {
                        Button(onClick = { pickImage.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                stringResource(
                                    if (bgType == BackgroundType.GIF) {
                                        KMR.strings.background_pick_gif
                                    } else {
                                        KMR.strings.background_pick_image
                                    },
                                ),
                            )
                        }
                    }
                }

                item {
                    SettingSlider(KMR.strings.background_dim, preferences.dim.get()) {
                        preferences.dim.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_blur, preferences.blur.get()) {
                        preferences.blur.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_brightness, preferences.brightness.get()) {
                        preferences.brightness.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_saturation, preferences.saturation.get()) {
                        preferences.saturation.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_opacity, preferences.opacity.get()) {
                        preferences.opacity.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_card_opacity, preferences.cardOpacity.get()) {
                        preferences.cardOpacity.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_top_bar_opacity, preferences.topBarOpacity.get()) {
                        preferences.topBarOpacity.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_bottom_bar_opacity, preferences.bottomBarOpacity.get()) {
                        preferences.bottomBarOpacity.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(KMR.strings.background_zoom, preferences.zoom.get(), valueRange = 50f..200f, steps = 0) {
                        preferences.zoom.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(
                        KMR.strings.background_position_x,
                        preferences.positionX.get(),
                        valueRange = -100f..100f,
                        steps = 0,
                    ) {
                        preferences.positionX.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSlider(
                        KMR.strings.background_position_y,
                        preferences.positionY.get(),
                        valueRange = -100f..100f,
                        steps = 0,
                    ) {
                        preferences.positionY.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSwitch(KMR.strings.background_parallax, preferences.parallax.get()) {
                        preferences.parallax.set(it)
                        refresh++
                    }
                }
                if (bgType == BackgroundType.GIF) {
                    item {
                        SettingSlider(
                            KMR.strings.background_gif_speed,
                            preferences.gifSpeed.get(),
                            valueRange = 25f..200f,
                            steps = 0,
                        ) {
                            preferences.gifSpeed.set(it)
                        }
                    }
                    item {
                        SettingSwitch(KMR.strings.background_animate_gif, preferences.animateGif.get()) {
                            preferences.animateGif.set(it)
                        }
                    }
                }

                item {
                    SectionTitle(KMR.strings.background_presets)
                    Column {
                        key(refresh) {
                            preferences.presetSlots.forEachIndexed { index, slot ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${stringResource(KMR.strings.background_preset)} ${index + 1}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            slot.set(preferences.snapshot().encode())
                                            refresh++
                                        },
                                    ) {
                                        Text(stringResource(KMR.strings.background_preset_save))
                                    }
                                    TextButton(
                                        enabled = slot.get().isNotBlank(),
                                        onClick = {
                                            BackgroundPreset.decode(slot.get())?.let {
                                                preferences.restore(it)
                                                bgType = preferences.type.get()
                                                bgScope = preferences.scope.get()
                                                refresh++
                                            }
                                        },
                                    ) {
                                        Text(stringResource(KMR.strings.background_preset_apply))
                                    }
                                    TextButton(
                                        enabled = slot.get().isNotBlank(),
                                        onClick = {
                                            slot.delete()
                                            refresh++
                                        },
                                    ) {
                                        Text(stringResource(KMR.strings.background_preset_clear))
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionTitle(KMR.strings.background_scope)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackgroundScope.entries.forEach { scopeOption ->
                            FilterChip(
                                selected = bgScope == scopeOption,
                                onClick = {
                                    preferences.scope.set(scopeOption)
                                    bgScope = scopeOption
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            if (scopeOption == BackgroundScope.ALL) {
                                                KMR.strings.background_scope_all
                                            } else {
                                                KMR.strings.background_scope_tabs
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                item {
                    SettingSwitch(KMR.strings.background_readability, preferences.readability.get()) {
                        preferences.readability.set(it)
                        refresh++
                    }
                }
                item {
                    SettingSwitch(KMR.strings.background_reader, preferences.showInReader.get()) {
                        preferences.showInReader.set(it)
                    }
                }

                item {
                    Button(
                        onClick = {
                            storage.delete(preferences.imagePath.get())
                            preferences.reset()
                            bgType = BackgroundType.NONE
                            bgScope = BackgroundScope.ALL
                            refresh++
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(KMR.strings.background_reset))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(resource: dev.icerock.moko.resources.StringResource) {
    Text(
        text = stringResource(resource),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SettingSlider(
    title: dev.icerock.moko.resources.StringResource,
    value: Int,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    steps: Int = 99,
    onChange: (Int) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = stringResource(title), style = MaterialTheme.typography.bodyMedium)
            Text(text = "$value%", style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = valueRange,
            steps = steps,
            // KMK -->
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.onSurface,
                activeTrackColor = MaterialTheme.colorScheme.onSurface,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                activeTickColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
            ),
            // KMK <--
        )
    }
}

@Composable
private fun SettingSwitch(title: dev.icerock.moko.resources.StringResource, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = stringResource(title), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private val BackgroundColors = listOf(
    0xFF0F0F10.toInt() to KMR.strings.pref_startup_color_mihori_black,
    0xFF0A1B2A.toInt() to KMR.strings.pref_startup_color_midnight,
    0xFF140A1F.toInt() to KMR.strings.pref_startup_color_purple,
    0xFF1A0A0A.toInt() to KMR.strings.pref_startup_color_red,
    0xFF000000.toInt() to KMR.strings.pref_startup_color_pure_black,
    0xFF1C1C1E.toInt() to KMR.strings.pref_startup_color_graphite,
)
