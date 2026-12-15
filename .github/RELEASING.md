# Releasing

Ordinary commits never release anything. A commit on `main` releases only when its first line starts with a version.

## Make a release

1. In `app/build.gradle`, set `versionName` to the new version and raise `versionCode`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters at most). App stores that read fastlane metadata show it as the release notes.
3. Commit with the version first and your release notes in the body, then push:

```
v1.4: Short title of the release

Your release notes, in Markdown.
They appear on the GitHub release exactly as written.

- Added this
- Fixed that
```

That creates the release **v1.4 - Short title of the release**, with those notes and `CalmLauncher_v1.4.apk` attached. The `v1.4` tag is created at the same time.

## What counts as a release commit

| First line | Releases? |
|---|---|
| `v1.4: Title` or `v1.4 - Title` | Yes, titled `v1.4 - Title` |
| `v1.4` or `v1.4.1` | Yes, titled with just the version |
| `Fix typo`, `Update README` | No |
| `v1.4 fix`, `Add v1.4 notes`, `1.4: Title` | No: it must start with `v`, then the version, then `:` or ` - ` or nothing |

If you push several commits together, the newest release commit is the one released. Lines like `Co-Authored-By:` are left out of the notes. With no notes, the release just says `Release v1.4`.

## When it stops without releasing

The run fails, and no tag or release is created, if:

- the version in the commit doesn't match `versionName`
- `versionCode` isn't higher than the previous release's
- a signing secret is missing
- the APK isn't signed with Calm Launcher's release key

Fix the cause and push a new release commit. If the version already has a tag, the run does nothing, so a version can't be published twice.

## Installing and updating

Releases are signed with Calm Launcher's own key, so each one installs over the last. Install from the
release page, or add this repository in [Obtainium](https://github.com/ImranR98/Obtainium) to get updates
automatically. Debug builds (`./gradlew assembleDebug`) install separately, as `…calmlauncher.dev`.

## Signing secrets

Set under Settings → Secrets and variables → Actions:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | The release keystore, base64 encoded |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |
