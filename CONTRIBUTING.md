# Contributing to Calm Launcher

Thanks for helping out! A few things to know first.

## What Calm Launcher is for

**Less stimulus, more calm.** Every feature should help people pick up their phone on purpose, not
out of habit. Before suggesting something, ask: does it make the phone quieter, or louder?

- **Open an issue first** for anything bigger than a small fix, so we can agree on it before you
  spend time on it.
- **Quiet by default.** No badges, counters, streaks, notifications or anything designed to pull
  attention. Colour and motion are used sparingly.
- **No internet, no trackers.** Calm Launcher has no internet permission, ads, analytics or non-free
  libraries, and must stay that way.

## Reporting bugs

Use the [bug report form](https://github.com/jcherrerosl/CalmLauncher/issues/new/choose). Include your Calm Launcher version, phone and
Android version, and steps to reproduce.

## Building

Open the project in Android Studio, or run:

```bash
./gradlew assembleDebug
```

Debug builds install next to the release one (as `…calmlauncher.dev`). Release builds are signed
by GitHub Actions; see [.github/RELEASING.md](.github/RELEASING.md).

## Pull requests

- Keep each pull request to one change.
- Follow the style of the surrounding code (Kotlin, Android views, no new dependencies unless really
  needed: every library adds to the download size).
- Test on a real phone if you can, and say what you tested on.
- Update [CHANGELOG.md](CHANGELOG.md) under a new "Unreleased" heading if the change is visible to users.

By contributing, you agree that your work is released under the [MIT License](LICENSE).
