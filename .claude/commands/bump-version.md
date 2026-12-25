---
name: bump-version
description: >
  Bumps the com.meshpay:link version using semantic versioning, then writes short,
  human-readable release notes in CHANGELOG.md. Use this skill whenever the user asks to
  bump the version, release a new version, update the version number, prepare a release,
  or update the changelog. Also trigger when the user says things like "we're ready to
  release" or "what version should this be?".

  Steps: diff HEAD against the latest git tag → classify changes as MAJOR/MINOR/PATCH →
  increment the `meshpay-link` entry in gradle/libs.versions.toml → prepend a new entry to
  CHANGELOG.md.
---

## bump-version skill

### Step 1 — Sync with remote, find the latest tag, and build the diff

Fetch the latest commits and all tags so the diff reflects the published state:

```bash
git fetch origin main --tags
```

Find the latest tag (semver-sorted). Android tags have no leading `v`:

```bash
LATEST_TAG=$(git tag --sort=-v:refname | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' | head -n 1)
echo "Latest tag: ${LATEST_TAG:-<none>}"
```

If no tags exist, treat the full history as the diff (`git log --oneline`) and assume the
current version in `gradle/libs.versions.toml` is the starting point.

```bash
git diff <latest-tag>..HEAD --stat
git diff <latest-tag>..HEAD -- \
  'link/src/main/java/com/meshpay/link/LinkConfiguration.kt' \
  'link/src/main/java/com/meshpay/link/LinkOptions.kt' \
  'link/src/main/java/com/meshpay/link/LinkResult.kt' \
  'link/src/main/java/com/meshpay/link/LinkError.kt' \
  'link/src/main/java/com/meshpay/link/LinkContract.kt' \
  'link/src/main/java/com/meshpay/link/LinkHandle.kt' \
  'link/src/main/java/com/meshpay/link/LinkSdk.kt' \
  'link/api/link.api'
```

`link/api/link.api` is the locked public API (binary-compatibility-validator; CI
runs `apiCheck`). Any line in its diff is a public API change, so read it first.

Also capture the commit log for the changelog summary:

```bash
git log <latest-tag>..HEAD --oneline
```

---

### Step 2 — Classify the bump

Analyse the diff against the public API (apply the highest matching level):

#### MAJOR — any of:
- A public type is **deleted or renamed** (`LinkConfiguration`, `LinkOptions`,
  `LinkResult`, `LinkExitStatus`, `LinkError`, `LinkErrorCode`, `LinkEnvironment`,
  `LinkTheme`, `LinkContract`, `LinkHandle`, `LinkSdk`)
- A line is **removed or changed** in `link/api/link.api`
- A new subtype of `LinkResult` (1.x promises it stays `Exit` | `Error`)
- A public property/parameter is removed, or a **required** parameter is added
- A value is removed from `LinkErrorCode`, `LinkExitStatus`, `LinkEnvironment` or `LinkTheme`
- The entry point or callback/result semantics change in a breaking way
- `minSdk` is raised

#### MINOR — any of (and no MAJOR):
- A new option or field: a new function on `LinkOptions.Builder` (and a getter on
  `LinkOptions`), or a new constructor overload on `LinkConfiguration`,
  `LinkError`, `LinkResult.Exit` or `LinkResult.Error` that keeps the existing
  ones. `link.api` only gains lines.
- A new public type, or a new value in `LinkErrorCode`, `LinkExitStatus`,
  `LinkEnvironment` or `LinkTheme` (documented as extensible in 1.x)

#### PATCH — everything else:
- Bug fixes, internal refactors (anything under `internal/`), test additions
- README, CHANGELOG, `CLAUDE.md` edits
- Dependency bumps that don't affect the public API
- Changes to `example/`, CI workflows or Gradle config that don't change the API

While the version is `0.x`, a MAJOR-class change bumps the minor number instead.

When in doubt between MINOR and PATCH, prefer MINOR. When in doubt between MAJOR and MINOR,
**ask the user** before proceeding.

---

### Step 3 — Read and bump the version

```bash
grep -E '^meshpay-link\s*=' gradle/libs.versions.toml
```

Apply the bump:
- **MAJOR**: `1.3.0` → `2.0.0`
- **MINOR**: `1.3.0` → `1.4.0`
- **PATCH**: `1.3.0` → `1.3.1`

Edit **only** the `meshpay-link = "X.Y.Z"` line in `gradle/libs.versions.toml`, nothing
else. `BuildConfig.SDK_VERSION` and the release workflow both read this one value.

---

### Step 4 — Write the release notes in CHANGELOG.md

Follow [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/) for the sections
and the writing, with one house rule: the heading is the bare version, `## X.Y.Z`. This
section **is** the release notes: `release.yml` copies it into the GitHub release, so
write it for an app developer deciding whether and how to upgrade, not as a commit log.

PRs add their notes under a `## Unreleased` section at the top of the file, so first
check for one:

```bash
grep -n '^## ' CHANGELOG.md | head -3
```

- **`## Unreleased` exists** — rename that heading to `## X.Y.Z`. Keep its entries, add a
  bullet for each consumer-visible change in the commit log that is not there yet, and
  rewrite or drop any bullet that breaks the writing rules below. Do **not** prepend a
  second section: `release.yml` builds the GitHub release notes from the lines between
  `## X.Y.Z` and the next `## ` heading, so notes left under a separate `## Unreleased`
  would be missing from the release.
- **No `## Unreleased`** — prepend a new `## X.Y.Z` section at the very top.

Either way the result is one section for the release, directly under the file intro:

```markdown
## X.Y.Z

### Added
- `LinkOptions { displayFiatCurrency("EUR") }` shows amounts in the user's currency.

### Fixed
- Link no longer opens dark on a light device when no theme is set.
```

Format rules:
- The heading is exactly `## X.Y.Z`: no brackets, no date. CI and the release workflow
  look for that exact line, and fail the PR or the release without it.
- No `## Unreleased` section is left behind; the next PR adds a fresh one.
- Group changes under these sub-headings, in this order, omitting empty ones:
  `### Added` (new features), `### Changed` (changes to existing behaviour),
  `### Deprecated` (soon-to-be removed), `### Removed`, `### Fixed`, `### Security`.
  At least one is required.
- Newest version first. Never edit the notes of a version that has a tag.

Writing rules (required, so the notes stay short and human-readable):
- **Short.** One sentence per bullet, about 100 characters at most. A release usually
  fits in 1–5 bullets; merge related commits into one bullet.
- **For the reader.** Say what the developer can now do, what behaves differently, or
  what they must change. Not how it was implemented.
- **Plain words.** Name public API in backticks (`LinkOptions`, `LinkResult.Exit`). No
  internal classes or files, commit hashes or author names.
- **No tickets.** Never mention a ticket in the notes: no ticket IDs (`PRG-123`), ticket
  links, or PR or issue numbers (`#20`), even when the commit or PR title has one.
- **Breaking changes say what to do:** "`LinkOptions.foo` is removed; use `bar`."
- **Leave out** refactors, tests, CI, Gradle and dependency updates, `example/`,
  `README.md` and `CLAUDE.md` changes, unless a developer using the SDK would notice.
  If nothing is consumer-visible, write one bullet, e.g. under `### Fixed`:
  "Internal fixes; no API or behaviour changes."

| ❌ Not this | ✅ This |
|---|---|
| Refactor `LinkBridge` to post `close` via `MessageChannel` (PRG-3076, #20) | `LinkResult.Exit` now says how the session ended. |
| Bump androidx.webkit to 1.12.1 | *(left out)* |
| Fixed bug | Back no longer closes Link's exit prompt after 1 s. |

Before reporting, reread the section as an app developer and rewrite any bullet that
breaks these rules. Then check it for ticket references and remove every one this
prints (a name that only looks like one, such as `UTF-8`, can stay):

```bash
awk -v v="X.Y.Z" '$0 == "## " v {f=1; next} f && /^## /{exit} f' CHANGELOG.md \
  | grep -nE '\b[A-Z][A-Z0-9]+-[0-9]+\b|#[0-9]+|linear\.app|atlassian\.net'
```

---

### Step 5 — Report to the user

```
Bumped version: 0.1.0 → 0.2.0  (MINOR)

Reason: added `displayFiatCurrency` option to LinkOptions.

Files updated:
  • gradle/libs.versions.toml   (meshpay-link)
  • CHANGELOG.md                (## Unreleased renamed to ## 0.2.0)

Release notes:

### Added
- `LinkOptions { displayFiatCurrency("EUR") }` shows amounts in the user's currency.
```

Always print the new changelog section as above, so the user can review the notes
before committing.

Then ask whether to commit. On yes, stage only the two files:

```bash
git add gradle/libs.versions.toml CHANGELOG.md
git commit -m "chore: bump version to X.Y.Z"
```
