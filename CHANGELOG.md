# Changelog

All notable changes to the Mesh Link Android SDK are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).
This project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 1.1.0

### Added
- `LinkResult.Exit` has `outcome`, `flow`, `step`, `failureReason`, `transferId` and `verifyResult`, read from Link's `close` message. Each is `null` when Link does not send it (older Link builds, or a session the SDK closed itself). `LinkResult.Exit(status)` still works.
- `outcome`, `flow` and `failureReason` are plain strings, so a new value from Link is passed through. Known values are in `LinkExitOutcome`, `LinkFlow` and `LinkFailureReason` (`.` in a code becomes `_` in the constant name).
- `LinkVerifyResult`: the wallet proof on `verified`.
- `LinkContract(onLoad)`: called once per session with `LinkLoad(mode, tier)` when Link has loaded. An older Link reads as `normal` / `1`. Dropped, never kept or called, if the host Activity is destroyed while Link is open.
- README: never credit funds from an SDK result; use webhooks.

## 1.0.1

### Changed
- `LinkTheme.SYSTEM` is sent as `th=system`; Link resolves it.
- Without a `LinkOptions` theme, the native UI follows the session token's theme, then the device.

### Fixed
- Link no longer opens dark on a light device when no theme is set.

## 1.0.0

### Changed
- First stable release. The public API (`LinkContract`, `LinkConfiguration`, `LinkOptions`, `LinkHandle`, `LinkResult`, `LinkError`, `LinkSdk` and the exported types) is locked in `link/api/link.api` and now follows Semantic Versioning: breaking changes ship only in a new major version.
- `LinkErrorCode`, `LinkExitStatus`, `LinkEnvironment` and `LinkTheme` may gain new values in minor releases. Handle unknown values, for example with an `else` branch.
- The SDK is now named Mesh Link Android SDK, matching the other Mesh Link SDKs. The Maven coordinates `com.meshpay:link` are unchanged.

## 0.2.0

### Added
- `LinkSdk.VERSION` with the SDK version
- `LinkOptions { … }` builder, e.g. `LinkOptions { environment(LinkEnvironment.SBX) }`

### Changed
- Public API is locked and checked in CI (`link/api/link.api`)
- `LinkOptions`, `LinkConfiguration`, `LinkError`, `LinkResult.Exit` and `LinkResult.Error` are no longer data classes: no `copy()` or destructuring
- `LinkOptions` is created only with `LinkOptions { … }` or `LinkOptions()`; its constructor is no longer public
- `LinkOptions.environment` defaults to `null`, which still opens `PROD`
- `LinkConfiguration.toString()` no longer includes the token
- `LinkErrorCode`, `LinkExitStatus`, `LinkEnvironment` and `LinkTheme` may gain values in minor releases; handle unknown ones with `else`

### Fixed
- Back no longer closes Link's exit prompt after 1 s. A second Back within 2 s closes Link.
- Back closes Link at once before it loads or after a page fails to load.

### Security
- A page from another origin can no longer stay full screen inside Link.

## 0.1.0

### Added
- `LinkContract` Activity Result contract that opens the hosted Mesh Link UI full screen in a WebView, delivering `LinkResult.Exit(status)` or `LinkResult.Error(error)` exactly once
- `LinkConfiguration` with `token`, `clientId` and `LinkOptions` for environment, language, theme, pre-selected integration and display fiat currency
- A blank `token` or `clientId` is reported through `LinkResult.Error` with `load-error`, never thrown
- `LinkHandle.close()` for host-initiated close, reporting the status Link returns
- Wallet deep links, OAuth pages and external hand-offs open in the wallet app or browser
- A native loading spinner and close button appear during loading if Link is slow to respond
