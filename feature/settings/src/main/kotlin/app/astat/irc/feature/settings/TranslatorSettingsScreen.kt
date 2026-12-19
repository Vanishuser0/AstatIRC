package app.astat.irc.feature.settings

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.astat.irc.core.data.translate.LlmModelUtil
import app.astat.irc.core.data.translate.LlmUrlNormalizer
import app.astat.irc.core.data.translate.TranslationLanguageCatalog
import app.astat.irc.core.designsystem.component.AstatSegmentedControl
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.model.BilingualDisplayMode
import app.astat.irc.core.model.LlmPreset
import app.astat.irc.core.model.TranslationProvider

private const val DEEPL_KEY_URL = "https://www.deepl.com/your-account/keys"
private const val GOOGLE_CLOUD_KEY_URL = "https://console.cloud.google.com/apis/credentials"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TranslatorSettingsRoute(
    onBack: () -> Unit,
    highlightKey: String? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val llmTestResult by viewModel.llmTestResult.collectAsStateWithLifecycle()
    val isTestingLlm by viewModel.isTestingLlm.collectAsStateWithLifecycle()
    val fetchedModels by viewModel.fetchedLlmModels.collectAsStateWithLifecycle()
    val isFetchingModels by viewModel.isFetchingModels.collectAsStateWithLifecycle()
    val fetchModelsError by viewModel.fetchModelsError.collectAsStateWithLifecycle()

    val prefs = uiState.preferences.translation
    val astatColors = LocalAstatColors.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()

    var activeHighlightKey by remember(highlightKey) { mutableStateOf(highlightKey) }
    LaunchedEffect(highlightKey) {
        if (highlightKey != null) {
            val targetIdx = when (highlightKey) {
                "general_card" -> 2
                "llm_card" -> 4
                else -> 0
            }
            listState.animateScrollToItem(targetIdx)
            kotlinx.coroutines.delay(1_800L)
            activeHighlightKey = null
        }
    }

    var showProviderDialog by remember { mutableStateOf(false) }
    var showTargetLangDialog by remember { mutableStateOf(false) }
    var showSkipLangsDialog by remember { mutableStateOf(false) }
    var showLlmApiKey by remember { mutableStateOf(false) }
    var showProviderSecret by remember { mutableStateOf(false) }

    val statusKeyMissing = (prefs.provider == TranslationProvider.LLM && !prefs.isLlmConfigured()) ||
        (prefs.provider == TranslationProvider.DEEPL && prefs.deepLApiKey.isBlank())
    val statusBadgeText = when {
        statusKeyMissing -> stringResource(R.string.translator_status_key_needed)
        prefs.provider == TranslationProvider.LLM -> stringResource(R.string.translator_status_llm_ready)
        else -> stringResource(R.string.translator_status_ready)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.translator_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.translator_back),
                        )
                    }
                },
                actions = {
                    if (prefs.enabled) {
                        Surface(
                            shape = CircleShape,
                            color = if (statusKeyMissing) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            } else {
                                Color(0xFF22C55E).copy(alpha = 0.16f)
                            },
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Text(
                                text = "● $statusBadgeText",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (statusKeyMissing) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    Color(0xFF22C55E)
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = windowMetrics.maxContentWidthDp.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = if (windowMetrics.isExtraSmallWidth) 12.dp else 16.dp,
                    end = if (windowMetrics.isExtraSmallWidth) 12.dp else 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 36.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            item(key = "master_toggle") {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.translator_master_enable),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.translator_master_enable_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.enabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateTranslation { it.copy(enabled = enabled) }
                            },
                        )
                    }
                }
            }

            item(key = "section_general") {
                SectionTitle(stringResource(R.string.translator_section_general))
            }

            item(key = "general_card") {
                val systemDefaultDisplay = TranslationLanguageCatalog.displayNameForCode(
                    prefs.effectiveTargetLanguage(),
                )
                val targetValueText = if (prefs.targetLanguage.isBlank()) {
                    stringResource(R.string.translator_system_default, systemDefaultDisplay)
                } else {
                    TranslationLanguageCatalog.displayNameForCode(prefs.targetLanguage)
                }
                val skipValueText = if (prefs.doNotTranslateLanguages.isEmpty()) {
                    stringResource(R.string.translator_skip_languages_none)
                } else {
                    stringResource(R.string.translator_skip_languages_count, prefs.doNotTranslateLanguages.size)
                }

                SettingsCard(highlighted = activeHighlightKey == "general_card") {
                    TranslatorNavigationRow(
                        title = stringResource(R.string.translator_provider),
                        value = prefs.provider.displayName(),
                        onClick = { showProviderDialog = true },
                    )
                    HorizontalDivider(color = astatColors.subtleDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TranslatorNavigationRow(
                            title = stringResource(R.string.translator_target_language),
                            value = targetValueText,
                            onClick = { showTargetLangDialog = true },
                        )
                        if (prefs.preferredTargetLanguages.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val effectiveLang = prefs.effectiveTargetLanguage()
                                prefs.preferredTargetLanguages.distinct().forEach { code ->
                                    val isSelected = prefs.targetLanguage.equals(code, ignoreCase = true) ||
                                        (prefs.targetLanguage.isBlank() && effectiveLang.equals(code, ignoreCase = true))
                                    val pillLabel = TranslationLanguageCatalog.languages
                                        .firstOrNull { it.code.equals(code, ignoreCase = true) }
                                        ?.nativeName
                                        ?: TranslationLanguageCatalog.shortBadgeCode(code)
                                    Surface(
                                        onClick = {
                                            viewModel.updateTranslation { it.copy(targetLanguage = code) }
                                        },
                                        shape = CircleShape,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                    ) {
                                        Text(
                                            text = pillLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = astatColors.subtleDivider)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.translator_bilingual_mode),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        AstatSegmentedControl(
                            options = listOf(
                                BilingualDisplayMode.REPLACE to stringResource(R.string.translator_bilingual_replace),
                                BilingualDisplayMode.MANUAL_ONLY to stringResource(R.string.translator_bilingual_manual),
                                BilingualDisplayMode.ALWAYS to stringResource(R.string.translator_bilingual_always),
                            ),
                            selectedOption = prefs.bilingualMode,
                            onSelect = { mode ->
                                viewModel.updateTranslation { it.copy(bilingualMode = mode) }
                            },
                        )
                        val hintRes = when (prefs.bilingualMode) {
                            BilingualDisplayMode.REPLACE -> R.string.translator_bilingual_hint_replace
                            BilingualDisplayMode.MANUAL_ONLY -> R.string.translator_bilingual_hint_manual
                            BilingualDisplayMode.ALWAYS -> R.string.translator_bilingual_hint_always
                        }
                        Text(
                            text = stringResource(hintRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider(color = astatColors.subtleDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.translator_keep_markdown),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(R.string.translator_keep_markdown_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.keepMarkdownFormatting,
                            onCheckedChange = { checked ->
                                viewModel.updateTranslation { it.copy(keepMarkdownFormatting = checked) }
                            },
                        )
                    }

                    HorizontalDivider(color = astatColors.subtleDivider)
                    TranslatorNavigationRow(
                        title = stringResource(R.string.translator_skip_languages),
                        value = skipValueText,
                        onClick = { showSkipLangsDialog = true },
                    )

                    HorizontalDivider(color = astatColors.subtleDivider)
                    val clearedMsg = stringResource(R.string.translator_clear_cache_done)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.clearTranslationCache()
                                Toast.makeText(context, clearedMsg, Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.translator_clear_cache),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            if (
                prefs.provider == TranslationProvider.DEEPL ||
                prefs.provider == TranslationProvider.GOOGLE
            ) {
                item(key = "section_provider_auth") {
                    SectionTitle(stringResource(R.string.translator_section_provider_auth))
                }
                item(key = "provider_auth_card") {
                    SettingsCard {
                        when (prefs.provider) {
                            TranslationProvider.DEEPL -> {
                                SecretTextFieldWithLink(
                                    value = prefs.deepLApiKey,
                                    onValueChange = { next ->
                                        viewModel.updateTranslation { it.copy(deepLApiKey = next) }
                                    },
                                    label = stringResource(R.string.translator_deepl_key),
                                    supporting = stringResource(R.string.translator_deepl_key_hint),
                                    visible = showProviderSecret,
                                    onToggleVisible = { showProviderSecret = !showProviderSecret },
                                    portalUrl = DEEPL_KEY_URL,
                                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                                )
                            }
                            TranslationProvider.GOOGLE -> {
                                SecretTextFieldWithLink(
                                    value = prefs.googleCloudApiKey,
                                    onValueChange = { next ->
                                        viewModel.updateTranslation { it.copy(googleCloudApiKey = next) }
                                    },
                                    label = stringResource(R.string.translator_google_cloud_key),
                                    supporting = stringResource(R.string.translator_google_cloud_key_hint),
                                    visible = showProviderSecret,
                                    onToggleVisible = { showProviderSecret = !showProviderSecret },
                                    portalUrl = GOOGLE_CLOUD_KEY_URL,
                                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                                )
                                HorizontalDivider(color = astatColors.subtleDivider)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.translator_google_exp),
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                        Text(
                                            text = stringResource(R.string.translator_google_exp_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = prefs.googleExperimentalEndpoint,
                                        onCheckedChange = { checked ->
                                            viewModel.updateTranslation { it.copy(googleExperimentalEndpoint = checked) }
                                        },
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            item(key = "section_llm") {
                SectionTitle(stringResource(R.string.translator_section_llm))
            }

            item(key = "llm_card") {
                val effectiveModel = prefs.effectiveLlmModel()
                val supportsTemp = LlmModelUtil.supportsTemperature(effectiveModel, prefs.llmPreset)
                SettingsCard(highlighted = activeHighlightKey == "llm_card") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.translator_llm_preset),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(LlmPreset.entries, key = { it.name }) { preset ->
                                FilterChip(
                                    selected = prefs.llmPreset == preset,
                                    onClick = { viewModel.applyLlmPreset(preset) },
                                    label = { Text(preset.displayName) },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = if (prefs.llmPreset == LlmPreset.CUSTOM) {
                            prefs.llmCustomBaseUrl
                        } else {
                            prefs.effectiveLlmBaseUrl()
                        },
                        onValueChange = { next ->
                            viewModel.updateTranslation {
                                it.copy(llmPreset = LlmPreset.CUSTOM, llmCustomBaseUrl = next)
                            }
                        },
                        label = { Text(stringResource(R.string.translator_llm_base_url)) },
                        placeholder = { Text(LlmPreset.OPENAI.defaultBaseUrl) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = {
                            val normalized = LlmUrlNormalizer.normalizeBaseUrl(prefs.effectiveLlmBaseUrl())
                            if (normalized.isNotBlank()) {
                                val suffix = if (prefs.llmPreset == LlmPreset.GOOGLE_VERTEX) {
                                    "/publishers/google/models/${effectiveModel}:generateContent"
                                } else {
                                    "/chat/completions"
                                }
                                Text(
                                    text = "$normalized$suffix",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        },
                    )

                    SecretTextFieldWithLink(
                        value = prefs.savedLlmApiKeys(),
                        onValueChange = { next ->
                            viewModel.updateTranslation {
                                it.copy(llmApiKeysByPreset = it.llmApiKeysByPreset + (it.llmPreset.name to next))
                            }
                        },
                        label = stringResource(R.string.translator_llm_api_key),
                        supporting = null,
                        visible = showLlmApiKey,
                        onToggleVisible = { showLlmApiKey = !showLlmApiKey },
                        portalUrl = prefs.llmPreset.apiKeyPortalUrl,
                        onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = effectiveModel,
                                onValueChange = { next ->
                                    viewModel.updateTranslation {
                                        it.copy(llmModelsByPreset = it.llmModelsByPreset + (it.llmPreset.name to next))
                                    }
                                },
                                label = { Text(stringResource(R.string.translator_llm_model)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = viewModel::fetchLlmModels,
                                enabled = !isFetchingModels,
                            ) {
                                if (isFetchingModels) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.translator_llm_fetching))
                                } else {
                                    Text(stringResource(R.string.translator_llm_fetch_models))
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                            border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.translator_llm_model_hint_filter),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (fetchModelsError != null) {
                        Text(
                            text = fetchModelsError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    HorizontalDivider(color = astatColors.subtleDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.translator_llm_context_enabled),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(R.string.translator_llm_context_enabled_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.llmUseContext,
                            onCheckedChange = { checked ->
                                viewModel.updateTranslation { it.copy(llmUseContext = checked) }
                            },
                        )
                    }

                    AnimatedVisibility(visible = prefs.llmUseContext) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.translator_llm_context_auto),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Text(
                                        text = stringResource(R.string.translator_llm_context_auto_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = prefs.llmUseContextInAutoTranslate,
                                    onCheckedChange = { checked ->
                                        viewModel.updateTranslation {
                                            it.copy(llmUseContextInAutoTranslate = checked)
                                        }
                                    },
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.translator_llm_context_size),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AstatSegmentedControl(
                                    options = listOf(1, 3, 5, 7, 10).map { it to it.toString() },
                                    selectedOption = if (prefs.llmContextSize in listOf(1, 3, 5, 7, 10)) {
                                        prefs.llmContextSize
                                    } else {
                                        5
                                    },
                                    onSelect = { size ->
                                        viewModel.updateTranslation { it.copy(llmContextSize = size) }
                                    },
                                )
                            }
                        }
                    }

                    if (supportsTemp) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.translator_llm_temperature, prefs.llmTemperature),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Slider(
                                value = prefs.llmTemperature.coerceIn(0f, 1.5f),
                                onValueChange = { temp ->
                                    viewModel.updateTranslation { it.copy(llmTemperature = temp) }
                                },
                                valueRange = 0f..1.5f,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.translator_llm_temp_unsupported),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedTextField(
                        value = prefs.llmSystemPrompt,
                        onValueChange = { next ->
                            viewModel.updateTranslation { it.copy(llmSystemPrompt = next) }
                        },
                        label = { Text(stringResource(R.string.translator_llm_system_prompt)) },
                        placeholder = { Text(stringResource(R.string.translator_llm_system_prompt_hint)) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = prefs.llmUserPrompt,
                            onValueChange = { next ->
                                viewModel.updateTranslation { it.copy(llmUserPrompt = next) }
                            },
                            label = { Text(stringResource(R.string.translator_llm_user_prompt)) },
                            placeholder = { Text(stringResource(R.string.translator_llm_user_prompt_hint)) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("@text", "@toLang").forEach { token ->
                                Surface(
                                    onClick = {
                                        viewModel.updateTranslation { t ->
                                            val cur = t.llmUserPrompt
                                            val next = when {
                                                cur.isEmpty() -> token
                                                cur.endsWith(" ") || cur.endsWith("\n") -> "$cur$token"
                                                else -> "$cur $token"
                                            }
                                            t.copy(llmUserPrompt = next)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                ) {
                                    Text(
                                        text = token,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.translator_llm_fallback),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(R.string.translator_llm_fallback_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.llmFallbackToGoogle,
                            onCheckedChange = { checked ->
                                viewModel.updateTranslation { it.copy(llmFallbackToGoogle = checked) }
                            },
                        )
                    }

                    Button(
                        onClick = viewModel::testLlmTranslation,
                        enabled = !isTestingLlm,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (isTestingLlm) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.translator_llm_testing))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.translator_llm_test_btn))
                        }
                    }

                    llmTestResult?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (res.success) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                0.5.dp,
                                if (res.success) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (res.success) {
                                    stringResource(
                                        R.string.translator_llm_test_ok,
                                        res.durationMs,
                                        res.output,
                                    )
                                } else {
                                    val detail = if (res.httpCode > 0) {
                                        "HTTP ${res.httpCode}: ${res.output}"
                                    } else {
                                        res.output.ifBlank { "Unknown error" }
                                    }
                                    stringResource(
                                        R.string.translator_llm_test_fail,
                                        detail,
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (res.success) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showProviderDialog) {
        AlertDialog(
            onDismissRequest = { showProviderDialog = false },
            title = { Text(stringResource(R.string.translator_provider)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TranslationProvider.entries.forEach { provider ->
                        val selected = provider == prefs.provider
                        DialogChoiceRow(
                            label = provider.displayName(),
                            selected = selected,
                            onClick = {
                                viewModel.updateTranslation { it.copy(provider = provider) }
                                showProviderDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProviderDialog = false }) {
                    Text(stringResource(R.string.translator_close))
                }
            },
        )
    }

    if (showTargetLangDialog) {
        val sysDisplay = TranslationLanguageCatalog.displayNameForCode(prefs.effectiveTargetLanguage())
        AlertDialog(
            onDismissRequest = { showTargetLangDialog = false },
            title = { Text(stringResource(R.string.translator_target_language)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = windowMetrics.maxDialogHeightDp.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    DialogChoiceRow(
                        label = stringResource(R.string.translator_system_default, sysDisplay),
                        selected = prefs.targetLanguage.isBlank(),
                        onClick = {
                            viewModel.updateTranslation { it.copy(targetLanguage = "") }
                            showTargetLangDialog = false
                        },
                    )
                    TranslationLanguageCatalog.languages.forEach { lang ->
                        DialogChoiceRow(
                            label = "${lang.nativeName} · ${lang.englishName}",
                            selected = prefs.targetLanguage.equals(lang.code, ignoreCase = true),
                            onClick = {
                                viewModel.updateTranslation { it.copy(targetLanguage = lang.code) }
                                showTargetLangDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTargetLangDialog = false }) {
                    Text(stringResource(R.string.translator_close))
                }
            },
        )
    }

    if (showSkipLangsDialog) {
        AlertDialog(
            onDismissRequest = { showSkipLangsDialog = false },
            title = { Text(stringResource(R.string.translator_skip_languages)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = windowMetrics.maxDialogHeightDp.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TranslationLanguageCatalog.languages.forEach { lang ->
                        val checked = lang.code in prefs.doNotTranslateLanguages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.updateTranslation { t ->
                                        val next = if (checked) {
                                            t.doNotTranslateLanguages - lang.code
                                        } else {
                                            t.doNotTranslateLanguages + lang.code
                                        }
                                        t.copy(doNotTranslateLanguages = next)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${lang.nativeName} · ${lang.englishName}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSkipLangsDialog = false }) {
                    Text(stringResource(R.string.translator_close))
                }
            },
        )
    }

    if (fetchedModels.isNotEmpty()) {
        SearchableModelPickerDialog(
            preset = prefs.llmPreset,
            currentModel = prefs.effectiveLlmModel(),
            allModels = fetchedModels,
            onSelect = { modelId ->
                viewModel.updateTranslation {
                    it.copy(llmModelsByPreset = it.llmModelsByPreset + (it.llmPreset.name to modelId))
                }
                viewModel.clearFetchedModels()
            },
            onDismiss = viewModel::clearFetchedModels,
        )
    }
}

@Composable
private fun SearchableModelPickerDialog(
    preset: LlmPreset,
    currentModel: String,
    allModels: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showNonTextModels by remember { mutableStateOf(false) }

    val defaultModel = preset.defaultModel
    val filtered = remember(allModels, query, showNonTextModels, defaultModel) {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        allModels.filter { id ->
            if (id == defaultModel) return@filter false
            if (!showNonTextModels && !LlmModelUtil.isTextGenerationModel(id)) return@filter false
            val lower = id.lowercase()
            tokens.all { lower.contains(it) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.translator_llm_pick_model)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.translator_llm_search_models)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showNonTextModels = !showNonTextModels }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = showNonTextModels,
                        onCheckedChange = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.translator_llm_show_all_models),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val dialogWindowMetrics = LocalAstatWindowMetrics.current
                Column(
                    modifier = Modifier
                        .heightIn(max = minOf(310, dialogWindowMetrics.maxDialogHeightDp).dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (defaultModel.isNotBlank() && query.isBlank()) {
                        DialogChoiceRow(
                            label = defaultModel,
                            badge = stringResource(R.string.translator_llm_default_badge),
                            selected = defaultModel == currentModel,
                            onClick = { onSelect(defaultModel) },
                        )
                    }
                    filtered.forEach { modelId ->
                        val freeBadge = if (LlmModelUtil.isOpenRouterFreeModel(modelId)) {
                            stringResource(R.string.translator_llm_free_badge)
                        } else {
                            null
                        }
                        DialogChoiceRow(
                            label = modelId,
                            badge = freeBadge,
                            selected = modelId == currentModel,
                            onClick = { onSelect(modelId) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.translator_close))
            }
        },
    )
}

@Composable
private fun TranslatorNavigationRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SecretTextFieldWithLink(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    supporting: String?,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    portalUrl: String?,
    onOpenUrl: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!portalUrl.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    onClick = { onOpenUrl(portalUrl) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = stringResource(R.string.translator_get_api_key),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(R.string.translator_show_secret),
                    )
                }
            },
            supportingText = supporting?.let { text -> { Text(text) } },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DialogChoiceRow(
    label: String,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            Color.Transparent
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!badge.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
