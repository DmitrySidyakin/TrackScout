package flow.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import flow.designsystem.component.Body
import flow.designsystem.component.BodyLarge
import flow.designsystem.component.Button
import flow.designsystem.component.CheckBox
import flow.designsystem.component.Icon
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.theme.AppTheme
import flow.models.settings.Proxy
import flow.models.settings.ProxyType
import flow.ui.component.ModalBottomDialog
import flow.designsystem.R as DsR

@Composable
internal fun ProxySettingsDialog(
    proxy: Proxy,
    onConfirm: (Proxy) -> Unit,
    onDismiss: () -> Unit,
) {
    var enabled by rememberSaveable { mutableStateOf(proxy.enabled) }
    var type by rememberSaveable { mutableStateOf(proxy.type) }
    var host by rememberSaveable { mutableStateOf(proxy.host) }
    var port by rememberSaveable {
        mutableStateOf(proxy.port.takeIf { it > 0 }?.toString().orEmpty())
    }
    var username by rememberSaveable { mutableStateOf(proxy.username) }
    var password by rememberSaveable { mutableStateOf(proxy.password) }
    val address = parseProxyAddress(host, port)
    // An enabled proxy without a usable address would be saved but silently not used.
    val canApply = !enabled || address != null

    ModalBottomDialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.medium,
                ),
        ) {
            BodyLarge(stringResource(R.string.connection_proxy_title))
        }

        // Scrolls on small screens and above the keyboard, keeping the buttons in sight:
        // otherwise the sheet could only be swiped away, dropping the entered settings.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            onClick = { enabled = !enabled },
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.small,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium),
            ) {
                CheckBox(
                    selectState = if (enabled) ToggleableState.On else ToggleableState.Off,
                    onClick = { enabled = !enabled },
                )
                BodyLarge(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.connection_proxy_enabled),
                )
            }
        }

        Box(
            modifier = Modifier.padding(
                start = AppTheme.spaces.large,
                top = AppTheme.spaces.medium,
                end = AppTheme.spaces.large,
            ),
        ) {
            Body(
                text = stringResource(R.string.connection_proxy_type),
                color = AppTheme.colors.outline,
            )
        }
        ProxyTypeItem(
            label = stringResource(R.string.connection_proxy_type_http),
            selected = type == ProxyType.HTTP,
            enabled = enabled,
            onClick = { type = ProxyType.HTTP },
        )
        ProxyTypeItem(
            label = stringResource(R.string.connection_proxy_type_socks),
            selected = type == ProxyType.SOCKS,
            enabled = enabled,
            onClick = { type = ProxyType.SOCKS },
        )

        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.small,
                ),
            value = host,
            onValueChange = { host = it.trim() },
            enabled = enabled,
            singleLine = true,
            label = { Text(stringResource(R.string.connection_proxy_host)) },
            placeholder = { Text(stringResource(R.string.connection_proxy_host_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.small,
                ),
            value = port,
            onValueChange = { value -> port = value.filter(Char::isDigit).take(5) },
            enabled = enabled,
            singleLine = true,
            label = { Text(stringResource(R.string.connection_proxy_port)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.small,
                ),
            value = username,
            onValueChange = { username = it },
            enabled = enabled,
            singleLine = true,
            label = { Text(stringResource(R.string.connection_proxy_username)) },
        )
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.small,
                ),
            value = password,
            onValueChange = { password = it },
            enabled = enabled,
            singleLine = true,
            label = { Text(stringResource(R.string.connection_proxy_password)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        if (enabled && type == ProxyType.SOCKS && username.isNotBlank()) {
            Body(
                modifier = Modifier.padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.small,
                ),
                text = stringResource(R.string.connection_proxy_socks_auth_warning),
                color = AppTheme.colors.error,
            )
        }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppTheme.spaces.large,
                    vertical = AppTheme.spaces.medium,
                ),
            horizontalArrangement = Arrangement.spacedBy(
                space = AppTheme.spaces.medium,
                alignment = Alignment.End,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                text = stringResource(DsR.string.designsystem_action_cancel),
                onClick = onDismiss,
            )
            Button(
                text = stringResource(DsR.string.designsystem_action_apply),
                enabled = canApply,
                onClick = {
                    onConfirm(
                        Proxy(
                            enabled = enabled,
                            type = type,
                            host = address?.first ?: host.trim(),
                            port = address?.second ?: port.toIntOrNull() ?: 0,
                            username = username.trim(),
                            password = password,
                        ),
                    )
                },
            )
        }
    }
}

/**
 * Host and port of the proxy, or null when they are not usable. Accepts a full address pasted
 * into the host field, such as `socks5://user@1.2.3.4:1080`, taking the port from it when the
 * port field is empty.
 */
internal fun parseProxyAddress(host: String, port: String): Pair<String, Int>? {
    val address = host.trim()
        .substringAfter("://")
        .substringAfterLast('@')
        .trimEnd('/')
    val hostPort = Regex("""^(.+):(\d{1,5})$""").find(address)
        ?.takeUnless { address.count { it == ':' } > 1 && !address.startsWith('[') }
    val name = (hostPort?.groupValues?.get(1) ?: address).removeSurrounding("[", "]")
    val number = port.toIntOrNull() ?: hostPort?.groupValues?.get(2)?.toIntOrNull()
    return if (name.isNotBlank() && number != null && number in 1..65535) {
        name to number
    } else {
        null
    }
}

@Composable
private fun ProxyTypeItem(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) = Surface(
    modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = AppTheme.sizes.large),
    enabled = enabled,
    onClick = onClick,
) {
    Row(
        modifier = Modifier.padding(horizontal = AppTheme.spaces.large),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.mediumSmall),
    ) {
        Icon(
            icon = if (selected) FlowIcons.Selected else FlowIcons.NotSelected,
            tint = if (enabled) AppTheme.colors.onSurface else AppTheme.colors.outline,
            contentDescription = null,
        )
        BodyLarge(
            modifier = Modifier.weight(1f),
            text = label,
        )
    }
}
