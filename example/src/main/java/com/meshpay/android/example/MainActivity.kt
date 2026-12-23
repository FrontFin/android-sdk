package com.meshpay.android.example

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meshpay.link.LinkConfiguration
import com.meshpay.link.LinkContract
import com.meshpay.link.LinkEnvironment
import com.meshpay.link.LinkExitOutcome
import com.meshpay.link.LinkLoad
import com.meshpay.link.LinkOptions
import com.meshpay.link.LinkResult
import com.meshpay.link.LinkTheme

/** The Mesh wordmark yellow — the single brand accent in the example app. */
private val MeshYellow = Color(0xFFF9FF4D)
private val Background = Color(0xFF0E0D0D)
private val Surface = Color(0xFF1B1A1A)

/**
 * Pasted-token sample. The client secret never lives in the app: mint the
 * session token on a backend or dev machine and paste it here. Dark-mode only,
 * Mesh-yellow accent; the Open button stays disabled until both the client ID and
 * token are non-blank.
 */
class MainActivity : ComponentActivity() {
    /** A link token from `mfs-android://link?token=…`, waiting to be opened. */
    private var incoming by mutableStateOf<IncomingLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Not after a recreation: the link was already handled by the first instance.
        if (savedInstanceState == null) incoming = IncomingLink.parse(intent?.data)
        // The SDK leaves WebView remote debugging to the host app; enable it for debug builds.
        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) WebView.setWebContentsDebuggingEnabled(true)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = MeshYellow,
                    background = Background,
                    surface = Surface,
                ),
            ) {
                LinkDemoScreen(incoming = incoming, onIncomingHandled = { incoming = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        IncomingLink.parse(intent.data)?.let { incoming = it }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkDemoScreen(
    incoming: IncomingLink?,
    onIncomingHandled: () -> Unit,
) {
    var clientId by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var environment by remember { mutableStateOf<LinkEnvironment?>(null) }
    var theme by remember { mutableStateOf<LinkTheme?>(null) }
    var language by remember { mutableStateOf("") }
    var fiat by remember { mutableStateOf("") }
    var integrationId by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<LinkResult?>(null) }
    var load by remember { mutableStateOf<LinkLoad?>(null) }

    val launcher = rememberLauncherForActivityResult(LinkContract(onLoad = { load = it })) { result = it }

    fun openLink() {
        result = null
        load = null
        launcher.launch(
            LinkConfiguration(
                token = token.trim(),
                clientId = clientId.trim(),
                options = LinkOptions {
                    environment(environment) // null defaults to PROD
                    theme(theme)
                    language(language.trim().ifBlank { null })
                    integrationId(integrationId.trim().ifBlank { null })
                    displayFiatCurrency(fiat.trim().ifBlank { null })
                },
            ),
        )
    }

    // A token sent by deep link fills in the form and opens Link straight away.
    LaunchedEffect(incoming) {
        val link = incoming ?: return@LaunchedEffect
        token = link.token
        clientId = link.clientId
        environment = link.environment
        onIncomingHandled()
        openLink()
    }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Mesh Link Android") }) },
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader("Credentials")
            ClearableField("Client ID", clientId) { clientId = it }
            ClearableField("Session token", token) { token = it }

            SectionHeader("Options")
            PickerField(
                label = "Environment",
                options = listOf(
                    "Not set" to null,
                    "Sandbox" to LinkEnvironment.SBX,
                    "Production" to LinkEnvironment.PROD,
                    "Dev" to LinkEnvironment.DEV,
                ),
                selectedLabel = environmentLabel(environment),
                onSelect = { environment = it },
            )
            PickerField(
                label = "Theme",
                options = listOf(
                    "Not set" to null,
                    "System" to LinkTheme.SYSTEM,
                    "Light" to LinkTheme.LIGHT,
                    "Dark" to LinkTheme.DARK,
                ),
                selectedLabel = themeLabel(theme),
                onSelect = { theme = it },
            )
            ClearableField("Language (e.g. en, es)", language) { language = it }
            ClearableField("Display fiat currency (e.g. USD, DKK)", fiat) { fiat = it }
            ClearableField("Integration ID (e.g. metamask)", integrationId) { integrationId = it }

            SectionHeader("Link result")
            Text(
                text = loadLine(load),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = resultLine(result),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = { openLink() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Surface,
                    contentColor = MeshYellow,
                    disabledContainerColor = Surface,
                    disabledContentColor = MeshYellow.copy(alpha = 0.38f),
                ),
            ) {
                Text("Open Link", fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun ClearableField(
    label: String,
    value: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrect = false,
            keyboardType = keyboardType,
        ),
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.semantics { contentDescription = "Clear $label" },
                ) {
                    Text("✕", color = MeshYellow.copy(alpha = 0.7f), fontSize = 18.sp)
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(cursorColor = MeshYellow),
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> PickerField(
    label: String,
    options: List<Pair<String, T>>,
    selectedLabel: String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(cursorColor = MeshYellow),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (text, value) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun environmentLabel(environment: LinkEnvironment?): String = when (environment) {
    null -> "Not set"
    LinkEnvironment.SBX -> "Sandbox"
    LinkEnvironment.PROD -> "Production"
    LinkEnvironment.DEV -> "Dev"
}

private fun themeLabel(theme: LinkTheme?): String = when (theme) {
    null -> "Not set"
    LinkTheme.SYSTEM -> "System"
    LinkTheme.LIGHT -> "Light"
    LinkTheme.DARK -> "Dark"
}

private fun loadLine(load: LinkLoad?): String =
    if (load == null) "onLoad: not yet" else "onLoad: mode=${load.mode}, tier=${load.tier}"

private fun resultLine(result: LinkResult?): String = when (result) {
    null -> "No session yet"
    is LinkResult.Exit -> buildString {
        append("Exit: ${result.status.value}")
        append("\noutcome: ${result.outcome ?: "—"} (${outcomeMeaning(result.outcome)})")
        append("\nflow: ${result.flow ?: "—"}")
        append("\nstep: ${result.step ?: "—"}")
        append("\nfailureReason: ${result.failureReason ?: "—"}")
        append("\ntransferId: ${result.transferId ?: "—"}")
        result.verifyResult?.let { append("\nverifyResult: ${it.address} at ${it.timeStamp}") }
    }
    is LinkResult.Error -> "Error: ${result.error.code.value} — ${result.error.message}"
}

/**
 * What each outcome means for the app. A demo only: never credit funds from an
 * SDK result. Confirm the transfer with Mesh webhooks.
 */
private fun outcomeMeaning(outcome: String?): String = when (outcome) {
    null -> "old Link, or closed by the SDK"
    LinkExitOutcome.SUCCEEDED -> "deposit done; wait for the webhook"
    LinkExitOutcome.WITHDRAWAL_REQUESTED -> "withdrawal requested; wait for the webhook"
    LinkExitOutcome.VERIFIED -> "wallet verified"
    LinkExitOutcome.PENDING -> "money may have moved; read the transfer by transferId"
    LinkExitOutcome.CANCELED -> "user closed Link"
    LinkExitOutcome.FAILED -> "failed; see failureReason"
    else -> "unknown outcome, shown as is"
}
