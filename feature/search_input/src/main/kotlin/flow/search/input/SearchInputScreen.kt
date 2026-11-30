package flow.search.input

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import flow.designsystem.component.AppBar
import flow.designsystem.component.AppBarState
import flow.designsystem.component.BackButton
import flow.designsystem.component.Icon
import flow.designsystem.component.IconButton
import flow.designsystem.component.LazyList
import flow.designsystem.component.LocalSnackbarHostState
import flow.designsystem.component.Scaffold
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.component.TextField
import flow.designsystem.component.onEnter
import flow.designsystem.component.rememberFocusRequester
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType
import flow.designsystem.theme.AppTheme
import flow.designsystem.utils.RunOnFirstComposition
import flow.models.search.Filter
import flow.models.search.Suggest
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import flow.designsystem.R as DsR

@Composable
internal fun SearchInputScreen(
    viewModel: SearchInputViewModel,
    back: () -> Unit,
    openSearchResult: (Filter) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is SearchInputSideEffect.Back -> back()
            is SearchInputSideEffect.HideKeyboard -> keyboardController?.hide()
            is SearchInputSideEffect.OpenSearch -> openSearchResult(sideEffect.filter)
        }
    }
    val state by viewModel.collectAsState()
    SearchInputScreen(
        state = state,
        onAction = viewModel::perform,
    )
}

@Composable
private fun SearchInputScreen(
    state: SearchInputState,
    onAction: (SearchInputAction) -> Unit,
) = Scaffold(
    topBar = { appBarState ->
        SearchInputAppBar(
            inputValue = state.searchInput,
            onInputValueChange = { onAction(SearchInputAction.InputChanged(it)) },
            onClearButtonClick = { onAction(SearchInputAction.ClearInputClick) },
            onSubmitClick = { onAction(SearchInputAction.SubmitClick) },
            onVoiceInput = { onAction(SearchInputAction.VoiceInput(it)) },
            onBackClick = { onAction(SearchInputAction.BackClick) },
            appBarState = appBarState,
        )
    },
    content = { padding ->
        LazyList(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(vertical = AppTheme.spaces.medium),
        ) {
            items(items = state.suggests) { suggest ->
                SuggestItem(
                    suggest = suggest,
                    onClick = { onAction(SearchInputAction.SuggestClick(suggest)) },
                    onSubmit = { onAction(SearchInputAction.SuggestEditClick(suggest)) },
                )
            }
        }
    },
)

@Composable
private fun SearchInputAppBar(
    modifier: Modifier = Modifier,
    inputValue: TextFieldValue,
    onInputValueChange: (TextFieldValue) -> Unit,
    onClearButtonClick: () -> Unit,
    onSubmitClick: () -> Unit,
    onVoiceInput: (String) -> Unit,
    onBackClick: () -> Unit,
    appBarState: AppBarState,
) = AppBar(
    modifier = modifier,
    navigationIcon = { BackButton(onBackClick) },
    title = {
        SearchInputField(
            modifier = Modifier.fillMaxWidth(),
            inputValue = inputValue,
            onInputValueChange = onInputValueChange,
            onSubmitClick = onSubmitClick,
        )
    },
    // Clear, voice and search sit beside the field, not inside it: D-pad focus
    // can't leave a text field for its own trailing icons, and a TV remote
    // needs to reach these without opening the on-screen keyboard.
    actions = {
        IconButton(
            modifier = Modifier.focusHighlight(),
            icon = FlowIcons.Clear,
            contentDescription = stringResource(DsR.string.designsystem_action_clear),
            onClick = onClearButtonClick,
        )
        VoiceInputButton(onVoiceInput = onVoiceInput)
        IconButton(
            modifier = Modifier.focusHighlight(),
            icon = FlowIcons.Search,
            contentDescription = stringResource(DsR.string.designsystem_action_search),
            onClick = onSubmitClick,
        )
    },
    appBarState = appBarState,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchInputField(
    modifier: Modifier = Modifier,
    inputValue: TextFieldValue,
    onInputValueChange: (TextFieldValue) -> Unit,
    onSubmitClick: () -> Unit,
) {
    val focusRequester = rememberFocusRequester()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // On TV a focused text field pops the keyboard straight away, and while it is
    // open the remote drives the keyboard, not the screen. So there the field
    // stays read-only until OK is pressed on it, and again after the keyboard
    // is dismissed; the remote can reach voice input and history meanwhile.
    val isTv = LocalPlatformType.current == PlatformType.TV
    var editing by remember { mutableStateOf(!isTv) }
    // Only a press that started here counts: the OK that opened this screen
    // is released over the field.
    var okPressed by remember { mutableStateOf(false) }
    if (isTv) {
        val imeVisible = WindowInsets.isImeVisible
        var imeWasVisible by remember { mutableStateOf(false) }
        LaunchedEffect(imeVisible) {
            when {
                imeVisible -> imeWasVisible = true
                imeWasVisible -> {
                    imeWasVisible = false
                    editing = false
                }
            }
        }
        LaunchedEffect(editing) {
            if (editing) keyboardController?.show()
        }
    }
    RunOnFirstComposition { focusRequester.requestFocus() }
    TextField(
        modifier = modifier
            .focusRequester(focusRequester)
            .onEnter(onSubmitClick)
            .onPreviewKeyEvent { event ->
                val atEnd = inputValue.selection.collapsed && inputValue.selection.end == inputValue.text.length
                when {
                    // OK on the read-only TV field starts typing instead of searching.
                    !editing && event.key in OK_KEYS -> {
                        when (event.type) {
                            KeyEventType.KeyDown -> okPressed = true
                            KeyEventType.KeyUp -> if (okPressed) editing = true
                        }
                        true
                    }
                    // Remote "right" at the end of the text goes on to the buttons
                    // instead of getting stuck in the field.
                    event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight && atEnd ->
                        focusManager.moveFocus(FocusDirection.Right)
                    else -> false
                }
            },
        value = inputValue,
        readOnly = !editing,
        placeholder = { Text(stringResource(DsR.string.designsystem_hint_search)) },
        onValueChange = onInputValueChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            autoCorrect = true,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(
            onSearch = { onSubmitClick() },
        ),
    )
}

private val OK_KEYS = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

@Composable
private fun VoiceInputButton(onVoiceInput: (String) -> Unit) {
    val context = LocalContext.current
    val intent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    }
    // Many TV boxes ship without a speech recognizer; hide the button there.
    val available = remember(context) {
        intent.resolveActivity(context.packageManager) != null
    }
    if (!available) return
    val snackbarHost = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val unavailableMessage = stringResource(R.string.search_input_voice_unavailable)
    val showUnavailable = { scope.launch { snackbarHost.showSnackbar(unavailableMessage) } }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val text = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        when {
            result.resultCode == Activity.RESULT_OK && !text.isNullOrBlank() -> onVoiceInput(text)
            // The recognizer itself failed, e.g. Google voice input on Ugoos boxes
            // answers RESULT_CLIENT_ERROR without listening at all.
            result.resultCode in RECOGNIZER_ERRORS -> showUnavailable()
        }
    }
    IconButton(
        modifier = Modifier.focusHighlight(),
        icon = FlowIcons.Microphone,
        contentDescription = stringResource(DsR.string.designsystem_action_voice_search),
        onClick = { runCatching { launcher.launch(intent) }.onFailure { showUnavailable() } },
    )
}

private val RECOGNIZER_ERRORS = setOf(
    RecognizerIntent.RESULT_CLIENT_ERROR,
    RecognizerIntent.RESULT_SERVER_ERROR,
    RecognizerIntent.RESULT_NETWORK_ERROR,
    RecognizerIntent.RESULT_AUDIO_ERROR,
)

/** Marks the button a TV remote is on; the default focus state layer is barely visible. */
@Composable
private fun Modifier.focusHighlight(): Modifier {
    var focused by remember { mutableStateOf(false) }
    val color = AppTheme.colors.primary.copy(alpha = 0.3f)
    return this
        .onFocusChanged { focused = it.isFocused }
        .then(if (focused) Modifier.background(color, CircleShape) else Modifier)
}

@Composable
private fun SuggestItem(
    suggest: Suggest,
    onClick: () -> Unit,
    onSubmit: () -> Unit,
) = Surface(
    modifier = Modifier
        .fillMaxWidth()
        .height(AppTheme.sizes.default),
    onClick = onClick,
) {
    Row(
        modifier = Modifier.padding(horizontal = AppTheme.spaces.large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon = FlowIcons.History, contentDescription = null)
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = AppTheme.spaces.large),
        ) {
            SuggestText(value = suggest.value, substring = suggest.substring)
        }
        IconButton(
            icon = FlowIcons.InsertSuggest,
            contentDescription = stringResource(DsR.string.designsystem_content_description_state_edit),
            onClick = onSubmit,
        )
    }
}

@Composable
private fun SuggestText(value: String, substring: IntRange?) {
    if (substring == null) {
        Text(value)
    } else {
        val substringStartIndex = substring.first
        val substringEndIndex = substring.last
        Text(
            text = buildAnnotatedString {
                if (substringStartIndex > 0) {
                    append(value.substring(0, substringStartIndex))
                }
                withStyle(style = SpanStyle(color = AppTheme.colors.accentOrange)) {
                    append(value.substring(substring))
                }
                if (value.lastIndex > substringEndIndex) {
                    append(value.substring(substringEndIndex + 1))
                }
            },
        )
    }
}
