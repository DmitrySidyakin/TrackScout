package flow.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import flow.designsystem.component.Dialog
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.component.rememberFocusRequester
import flow.designsystem.theme.AppTheme
import flow.designsystem.utils.RunOnFirstComposition
import flow.ui.R

/**
 * Asks for the name of a user's section and, when [askLink] is set, for the
 * tracker search link it is made of.
 *
 * @param isLinkValid checks the link as it is typed, so a link that is not a
 * tracker search is caught before the section is saved.
 */
@Composable
fun SectionDialog(
    initialTitle: String,
    askLink: Boolean,
    onSave: (title: String, link: String) -> Unit,
    onDismiss: () -> Unit,
    isLinkValid: (String) -> Boolean = { true },
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var link by rememberSaveable { mutableStateOf("") }
    val linkError = askLink && link.isNotBlank() && !isLinkValid(link)
    val canSave = title.isNotBlank() && (!askLink || (link.isNotBlank() && !linkError))
    val save = { if (canSave) onSave(title.trim(), link.trim()) }
    // A TV remote cannot leave a text field for the buttons below it, so the
    // keyboard's Done key saves as well.
    val saveOnDone = KeyboardActions(onDone = { save() })
    Dialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (askLink) R.string.section_dialog_title_add else R.string.section_dialog_title_save,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium)) {
                val focusRequester = rememberFocusRequester()
                RunOnFirstComposition { focusRequester.requestFocus() }
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.section_dialog_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = if (askLink) ImeAction.Next else ImeAction.Done),
                    keyboardActions = saveOnDone,
                )
                if (askLink) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = link,
                        onValueChange = { link = it },
                        label = { Text(stringResource(R.string.section_dialog_link)) },
                        placeholder = { Text("/forum/tracker.php?f=…&nm=…") },
                        supportingText = {
                            Text(
                                stringResource(
                                    if (linkError) R.string.section_dialog_link_error else R.string.section_dialog_link_hint,
                                ),
                            )
                        },
                        isError = linkError,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = saveOnDone,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                text = stringResource(R.string.section_dialog_save),
                enabled = canSave,
                onClick = save,
            )
        },
        dismissButton = {
            TextButton(
                text = stringResource(R.string.section_dialog_cancel),
                onClick = onDismiss,
            )
        },
    )
}
