# Mesh Link Android SDK

Opens the hosted [Mesh Link](https://link.meshpay.com) UI full screen in a WebView.

[![Maven Central](https://img.shields.io/maven-central/v/com.meshpay/link)](https://central.sonatype.com/artifact/com.meshpay/link)

Published on Maven Central as **`com.meshpay:link`**.

## Install

Replace `<version>` with the latest version shown on the badge above.

```kotlin
// settings.gradle.kts → dependencyResolutionManagement { repositories { mavenCentral() } }

dependencies {
    implementation("com.meshpay:link:<version>")
}
```

- **Minimum SDK:** Android 7.0 (API 24)
- **Kotlin:** apps built with Kotlin 1.9 or newer.
- No runtime permissions are required. Nothing is added to your manifest for v1,
  apart from optional deep-link return configuration (see [Wallet apps](#wallet-apps)).

## Quick start

Mint a session `token` on your backend with `POST /v2/sessions` (the client
secret stays server-side), then open Link with the Activity Result API:

```kotlin
val linkLauncher = registerForActivityResult(LinkContract()) { result ->
    when (result) {
        is LinkResult.Exit  -> Log.d("Link", "exit: ${result.status} ${result.outcome}") // e.g. SUCCESS succeeded
        is LinkResult.Error -> Log.e("Link", "error: ${result.error.code}")
    }
}

linkLauncher.launch(
    LinkConfiguration(
        token = sessionToken,
        clientId = clientId,
        options = LinkOptions {
            environment(LinkEnvironment.PROD)
            theme(LinkTheme.SYSTEM)
            language("en")
        },
    ),
)
```

The result is delivered **exactly once** and survives host Activity recreation.

## Configuration

`LinkConfiguration(token, clientId)` or `LinkConfiguration(token, clientId, options)`:

| Field | Required | Description |
| --- | --- | --- |
| `token` | yes | Session token from `POST /v2/sessions`. A single-use exchange code; trimmed. A blank value is reported as `load-error` (see below), not thrown. |
| `clientId` | yes | Your Mesh client ID. Trimmed. A blank value is reported through `LinkResult.Error` with `load-error`, before anything opens — nothing is thrown. |
| `options` | no | `LinkOptions { … }` — every field optional. |

### `LinkOptions`

Build options with `LinkOptions { … }` and call only the options you need;
anything you don't set stays unset:

```kotlin
val options = LinkOptions {
    language("es")
    theme(LinkTheme.DARK)
    displayFiatCurrency("EUR")
}
```

| Option | Type | Default | Notes |
| --- | --- | --- | --- |
| `environment` | `LinkEnvironment?` | unset (`PROD`) | `PROD`, `SBX` or `DEV`. Unset opens production. |
| `language` | `String?` | unset | Locale code, sent to Link as `lng`. |
| `theme` | `LinkTheme?` | unset | `LIGHT`, `DARK` or `SYSTEM` (resolved from the device appearance at open time). |
| `integrationId` | `String?` | unset | Pre-selects a wallet integration. |
| `displayFiatCurrency` | `String?` | unset | ISO 4217 code (e.g. `"DKK"`). |

## Session status

> **Never credit funds from an SDK result.** `LinkResult` drives your UI only.
> Credit a user only from Mesh webhooks (or by reading the transfer on your
> backend). An app can be tampered with; your backend can't.

`LinkResult.Exit` reports how a session ended. `status` is the legacy field:

- **`SUCCESS`** — the user completed the target action (submitted a deposit or
  transfer, finished a verify-/connect-only flow, confirmed a withdrawal, or
  created a fiat ramp transfer).
- **`CANCELED`** — anything else, including every session end where Link reported
  no status.

New statuses may be added in minor releases, so give a `when` over
`LinkExitStatus` an `else` branch.

This drives your UI only; it is **never proof of payment**. Confirm the outcome
server-side.

### Outcome fields

Newer Link builds also send these fields. Each is `null` when Link did not send
it: an older Link sends none of them, and a session the SDK closed itself (Back
before Link loaded, a second Back within 2 s of the Back that asked Link to
close, `LinkHandle.close()` timing out) has only `status`. The SDK can close
that way in the middle of a transfer, so a `null` `outcome` does not mean
nothing happened: check your backend or webhooks. A field of the wrong type is
dropped, never thrown.

| Field | Type | Notes |
| --- | --- | --- |
| `outcome` | `String?` | How the session ended. Known values in `LinkExitOutcome` (below). |
| `flow` | `String?` | `LinkFlow.DEPOSIT`, `WITHDRAWAL`, `VERIFY` or `READ_ONLY` (`"read-only"`). `null` if Link closed before the session's options loaded. |
| `step` | `String?` | The last Link screen, e.g. `"preview.submittingWallet"`. For support and analytics. |
| `failureReason` | `String?` | `"USER_CLOSED"` on `canceled`. On `failed`, a code such as `"SESSION_EXPIRED"` or `"RAMP.KYC_REQUIRED"`, or `null` when Link has no code. Never set on `pending` or a success. |
| `transferId` | `String?` | The session's transfer, when there is one to point at. On `pending`, the transfer whose result is unknown. |
| `verifyResult` | `LinkVerifyResult?` | Verify flow only: `address`, `message`, `signedMessageHash` (the wallet's signature), `timeStamp` (epoch ms, when Link saw the proof verified, not when it was signed) and `isVerified` (always `true`). Not always sent: a proof already on file has no message or signature. `toString()` hides the address, message and signature. |

`outcome`, `flow` and `failureReason` are plain `String`s, not enums: Link may
add values at any time, and an unknown value is passed through unchanged.
Compare `outcome` and `flow` against the constants and keep an `else` branch:

| `LinkExitOutcome` | Value | Meaning |
| --- | --- | --- |
| `SUCCEEDED` | `succeeded` | Deposit (or read-only flow) succeeded. |
| `WITHDRAWAL_REQUESTED` | `withdrawal_requested` | Withdrawal requested. |
| `VERIFIED` | `verified` | Wallet ownership verified. |
| `PENDING` | `pending` | **Money may have moved**, but the result is unknown. Read the transfer by `transferId` on your backend, or wait for the webhook. Don't tell the user it failed. |
| `CANCELED` | `canceled` | The user closed Link. |
| `FAILED` | `failed` | An error, an expired session, a region block or an already used link. See `failureReason`. |

```kotlin
is LinkResult.Exit -> when (result.outcome) {
    LinkExitOutcome.SUCCEEDED, LinkExitOutcome.WITHDRAWAL_REQUESTED -> showDone()
    LinkExitOutcome.PENDING -> showProcessing(result.transferId) // check on your backend
    LinkExitOutcome.FAILED -> showError(result.failureReason)
    else -> showClosed() // canceled, an older Link (null), or a new outcome
}
```

## Knowing when Link has loaded

Pass `onLoad` to the contract:

```kotlin
val linkLauncher = registerForActivityResult(
    LinkContract(onLoad = { load -> Log.d("Link", "loaded: ${load.mode} tier ${load.tier}") }),
) { result -> /* … */ }
```

`onLoad` is called once per session, on the main thread, when Link reports it
has loaded. `load.mode` is always `LinkLoadMode.NORMAL` or `LinkLoadMode.BACKUP`,
and `load.tier` is always `1` or `2`: any other mode reads as `normal` and any
other tier as `1`, like the other Mesh SDKs. Link sends `normal` / `1` today; an
older Link that sends no values reads as `normal` / `1`. It is not called when the
session ends before Link loads. Link is in front when it fires, so update state,
not fragments or dialogs. If your Activity is destroyed while Link is open
(including a configuration change), `onLoad` is dropped: the SDK never calls the
old instance or keeps it in memory, and the new instance does not get it. The
`LinkResult` still arrives.

## Closing from your app

```kotlin
LinkHandle.close()
```

Link is asked to close gracefully first, so a user who already finished the flow
is still reported as `SUCCESS`. `LinkHandle.close()` ends Link after 1 s even if
Link opens an exit prompt. Once Link has loaded, the Android back button and
gesture go through the WebView history first, then ask Link to close. If Link
opens its exit prompt, it stays open until the user answers; a second Back within
2 s closes Link at once. Before Link loads, or after a page fails to load, Back
closes Link at once.

## Errors

`LinkResult.Error(error)` carries a `LinkErrorCode`. `error.message` is for
developers only — it never contains the token, the Link URL or a stack trace.

| Code | Meaning |
| --- | --- |
| `LOAD_ERROR` | The page failed to load (including an HTTP 4xx/5xx on the main document), or `token`/`clientId` was blank. |
| `LOAD_TIMEOUT` | The page did not load within 15 seconds. |
| `SESSION_INTERRUPTED` | Link cannot resume: the WebView renderer died, the process was killed mid-session, or a page from another origin reached the Link window, so the SDK closed Link rather than show it. |

New codes may be added in minor releases, so give a `when` over `LinkErrorCode`
an `else` branch. `LinkResult` itself is always `Exit` or `Error`.

## Wallet apps

OAuth pages, on-ramp/exchange hand-offs, and wallet deep links (`metamask://…`,
`intent://…`) open **outside** the WebView, in the wallet or exchange app or the
browser, so universal links and App Links reach the right app. To return to your
app afterwards, configure your own deep link / App Link; Link resumes when your
app comes back to the foreground.

## SDK version

`LinkSdk.VERSION` is the SDK version (`MAJOR.MINOR.PATCH`). Include it in bug
reports.

## Secret handling

Only the **session token** goes in the app, and it is single-use. Your **client
secret** must never ship in the app — mint session tokens on your backend.
`LinkConfiguration.toString()` never includes the token.

## Versioning

The SDK follows [Semantic Versioning](https://semver.org). From 1.0.0, breaking
changes to the public API ship only in a new major version. Minor releases may add
options to `LinkOptions` and new values to `LinkErrorCode`, `LinkExitStatus`,
`LinkEnvironment` and `LinkTheme`, so give a `when` over any of them an `else` branch.
`outcome`, `flow` and `failureReason` are strings and may get new values at any
time. `LinkLoad.mode` may get a new value in a minor release.

## License

[MIT](LICENSE)
