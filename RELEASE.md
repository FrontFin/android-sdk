# Releasing

The version in `gradle/libs.versions.toml` (`meshpay-link`) is the single source
of truth. `BuildConfig.SDK_VERSION` and the release workflow both read it; it is
never hand-maintained anywhere else.

Releasing is just:

1. **Bump the version.** Run the `bump-version` Claude Code skill
   ([`.claude/commands/bump-version.md`](.claude/commands/bump-version.md)). It
   diffs `HEAD` against the latest tag, classifies the change as MAJOR / MINOR /
   PATCH from the public API, updates `meshpay-link` in
   `gradle/libs.versions.toml`, and turns the `## Unreleased` section of
   [`CHANGELOG.md`](CHANGELOG.md) into the `## X.Y.Z` entry (or adds one if there
   is no Unreleased section). While on `0.x`, a MAJOR-class change bumps the
   minor number.
2. **Open a PR and merge it to `main`.**

On merge, [`release.yml`](.github/workflows/release.yml) does the rest:

- `check-version` — reads `meshpay-link` and the latest `X.Y.Z` tag. Same
  version → no release (ends green). Lower → fails (downgrade). Validates that
  `CHANGELOG.md` has the matching `## X.Y.Z` section.
- `ci` — re-runs the full PR CI (`ci.yml`) on the release commit.
- `notify-approval` — asks on Slack for the approval `publish` is waiting for.
- `publish` — `./gradlew link:publishAndReleaseToMavenCentral` to the Central
  Portal, signed in memory. Fails first if the version is already on Maven
  Central. Maven Central versions are immutable, so if the
  GitHub release fails after publishing, use **Re-run failed jobs** (not all
  jobs) to create the tag and release without publishing again.
- `release` — `gh release create X.Y.Z --target <release commit>` (this creates
  the tag), with notes from the changelog section and a compare link.
- `notify` — posts the outcome (released, published but no GitHub release, or
  which step failed) to Slack through the `chat.postMessage` API. A Slack
  failure never turns the release red; the run summary says whether it posted.

## Updating dependencies

Every build — CI, the Maven Central publish and local builds — resolves only
what is committed:

- **Lockfiles** (`gradle.lockfile`, `buildscript-gradle.lockfile`,
  `settings-gradle.lockfile`, in the root and each module) pin every resolved
  version, transitive dependencies and the plugin classpath included. Locking is
  `STRICT`: a version that differs from the lock, or a configuration with no
  lock state, fails the build. AGP resolves some tools through detached
  configurations, which Gradle can't lock (Dokka 1.4.32 for the Javadoc jar,
  the `aapt2` binary): only their checksums cover them.
- **`gradle/verification-metadata.xml`** pins the sha256 of every artifact and
  POM. An artifact with a missing or different checksum fails the build. Its
  only exception is `*-sources.jar` / `*-javadoc.jar`, trusted so Android Studio
  can download them; nothing in the build consumes them, so add a checksum
  instead if a build step ever does. (Gradle rewrites this file, so notes about
  it live here, not in XML comments.)
- **`gradle/wrapper/gradle-wrapper.properties`** pins the distribution's
  `distributionSha256Sum`; the wrapper jar, `distributionUrl` and the checksum
  are all the same Gradle release.

After changing a version in `gradle/libs.versions.toml` (or adding a
dependency or plugin), refresh the locks and the checksums in **one**
invocation, with an empty Gradle home, and commit both with the change:

```bash
GRADLE_USER_HOME=$(mktemp -d) ./gradlew --write-locks --write-verification-metadata sha256 dependencies buildEnvironment :link:dependencies :link:buildEnvironment :example:dependencies :example:buildEnvironment link:ktlintCheck link:detekt link:apiCheck link:lintRelease link:jacocoCoverageVerification link:assembleRelease link:assembleAndroidTest :example:assembleDebug link:publishToMavenLocal -PRELEASE_SIGNING_ENABLED=false
```

Then check the result with neither write flag, as CI does:

```bash
./gradlew link:ktlintCheck link:detekt link:apiCheck link:lintRelease link:jacocoCoverageVerification link:assembleRelease link:dependencies :example:assembleDebug link:publishToMavenLocal -PRELEASE_SIGNING_ENABLED=false
```

Why it is shaped this way:

- **One invocation.** Gradle resolves the plugin classpath before running any
  task. Refreshing the locks in a separate, earlier run would check a bumped
  plugin against the old checksums and fail before the locks are written.
- **The dependency reports are included** because some artifacts (the
  androidTest dependencies, for example) are only downloaded when every
  configuration is resolved; a missing checksum fails the build later.
- **An empty Gradle home** because a warm `~/.gradle` cache can hold a
  dependency's `.pom` without its `.module`. Gradle then never fetches the
  `.module` and records no checksum for it, while CI's empty cache does fetch
  it and fails verification. If Gradle can't find JDK 17 there, add
  `-Porg.gradle.java.installations.paths=<jdk-17-home>`.

Then review the diff: every new or changed checksum is a new artifact entering
the build.

**Platform-specific artifacts.** Gradle records only the platform that ran the
command. When the Android Gradle Plugin version changes, make sure all three
`aapt2` classifiers are present, `aapt2-<version>-linux.jar` (CI),
`-osx.jar` and `-windows.jar`, and add the ones your platform did not generate
from Google Maven's published checksums:
`https://dl.google.com/android/maven2/com/android/tools/build/aapt2/<version>/aapt2-<version>-<classifier>.jar.sha256`.

**The dependency-graph plugin.** `dependency-submission.yml` applies Gradle's
`org.gradle:github-dependency-graph-gradle-plugin` from an init script, so its
checksum is in the file too. When `gradle/actions` is bumped and injects a new
plugin version, record it with an init script that puts
`org.gradle:github-dependency-graph-gradle-plugin:<version>` on the
`initscript` classpath and
`./gradlew --init-script <file> --write-verification-metadata sha256 help`.

**Gradle itself.** Take the distribution checksum from
<https://gradle.org/release-checksums/> and run the wrapper task **twice**:

```bash
./gradlew wrapper --gradle-version <version> --distribution-type bin --gradle-distribution-sha256-sum <sha256>
./gradlew wrapper --gradle-version <version> --distribution-type bin --gradle-distribution-sha256-sum <sha256>
```

The first run is executed by the old Gradle: it updates
`gradle-wrapper.properties` but writes the old version's jar and scripts. The
second run uses the new distribution and regenerates `gradle-wrapper.jar`,
`gradlew` and `gradlew.bat` from it. Check that the jar's sha256 matches the
new version's "Wrapper JAR" checksum on the same page.

Each CI and publish run uploads the lockfiles, the checksums and the resolved
dependency trees as a `resolved-dependencies-*` artifact.
[`dependency-submission.yml`](.github/workflows/dependency-submission.yml)
submits the resolved graph to GitHub on every push to `main`, which feeds
Dependabot security alerts.

## Secrets and variables

| Name | Kind | Where | Used for |
| --- | --- | --- | --- |
| `MAVEN_USERNAME`, `MAVEN_PASSWORD` | secret | `maven-central` environment | Central Portal user token (see below) |
| `SIGNING_KEY`, `SIGNING_PASSWORD` | secret | `maven-central` environment | In-memory artifact signing |
| `GH_ACTIONS_SLACK_APP_TOKEN` | secret | `release-notify` environment | Slack bot token for the release post |
| `RELEASE_SLACK_AUDIENCE` | variable | repository | Where the release post goes; unset = no post (flagged in the run summary) |
| `RELEASE_SUCCESS_MENTION` | variable | repository | Optional space-separated Slack usergroup IDs (`S…`) pinged on success |
| `RELEASE_FAILURE_MENTION` | variable | repository | Optional space-separated Slack usergroup IDs (`S…`) pinged on failure |
| `RELEASE_APPROVAL_MENTION` | variable | repository | Optional space-separated Slack usergroup IDs (`S…`) pinged when a publish needs approval |

Maven Central also requires the `com.meshpay` namespace to be verified on the
Central Portal (a DNS TXT record on `meshpay.com`).

## Maven Central credentials

The Central Portal has no OIDC trusted publishing, so publishing uses a Portal
user token. Only the `publish` job can read it:

- **`maven-central` environment.** The four publish secrets live only here, not
  as repository secrets. The environment requires a reviewer's approval
  (self-review is blocked, so whoever merged the release PR asks another
  reviewer to approve the `publish` job) and allows deployments from `main`
  only, so no other branch or job can reach the secrets.
- **User token, never the account password.** `MAVEN_USERNAME` /
  `MAVEN_PASSWORD` are the two halves of the Portal user token
  `android-sdk-release-token`.
- **Rotation.** The token expires on **2027-02-17**. Before then, generate a
  new token with an expiry at
  [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken),
  replace both secrets in the `maven-central` environment, revoke the old
  token, and update the token name and date here.
- **Account.** The `com.meshpay` namespace belongs to a Central Portal account
  owned by the Product Engineering team. Its login is in 1Password
  (`PED SDK` vault, `Maven Central` item), and 2FA is enabled.
