<h1><img src="assets/icon.png" width="50" align="absmiddle" alt="icon">&nbsp;Calm Launcher</h1>

by [jcherrerosl](https://github.com/jcherrerosl) · [github.com/jcherrerosl/CalmLauncher](https://github.com/jcherrerosl/CalmLauncher)

**Less stimulus, more calm.** A minimal, black & white Android home screen that helps you pick up
your phone on purpose, not out of habit.

Calm Launcher is a fork of [MinimalSF](https://github.com/DHIRAJ-J-S/MinimalSF_Launcher) by
Dhiraj J S. It keeps everything MinimalSF does (type to launch, todo list, now playing bar, screen
time, gestures, no network, no tracking) and adds:

## What's new

### 🌿 Calm
- **Distracting apps:** mark any app (long press → *mark as distracting*, or settings → calm).
  Opening one shows a breathing circle and a short wait before *open* can be pressed; *back* or
  leaving cancels. The pause (3 to 30 s, 5 by default) can double with every opening of the day,
  up to a minute.
- **Grey icons** for distracting apps, even with coloured icons on, so what catches your eye is
  not what hooks you.
- **Breathe:** a minute of guided breathing (4 s in, 6 s out), no sound. Put it on any gesture.

### 🧩 Widgets
- **Swipe left** on the home screen for a column of your widgets (any gesture can open it).
- Add any widget from any app; long press one to make it taller or shorter, move it or remove it.
- Swipe right or back to go home.

### 📱 All apps
- **Coloured icons** by default.
- **A-Z wave scrubber:** slide a finger along the right edge; the letters bend away from it, the
  current one shows in a bubble, and the list jumps there.

### ⌨️ Quieter defaults
- The keyboard stays down until you tap the search bar.
- A single search match waits for you instead of opening on its own.
- Tap empty space to put the keyboard away.

## Install

- **[Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/jcherrerosl/CalmLauncher)** (recommended): updates straight from GitHub releases.
- **Komi Store:** search for Calm Launcher, or add this repository's link.
- **Direct:** the APK from the [latest release](https://github.com/jcherrerosl/CalmLauncher/releases/latest).

Then pick Calm Launcher under **Settings → Apps → Default apps → Home app**. Updates install over
each other and keep your settings. Release APKs are signed with this certificate (SHA-256):

```
e15123e482aaed9939b75a3603c0edf84d92fe3bf668cda0919b9472ba0bd900
```

## Privacy

No internet permission, no ads, no analytics, no tracking. Optional features use permissions you
grant yourself: accessibility (only to lock the screen), notification access (now playing bar) and
usage access (screen time). Everything stays on your phone.

## Build

```
./gradlew assembleDebug
```

Needs JDK 17+ and the Android SDK (platform 36). Requires Android 8.0 or newer.

## Contributing

Ideas and fixes are welcome, as long as they make the phone quieter, not louder. See
[CONTRIBUTING.md](CONTRIBUTING.md) and the [changelog](CHANGELOG.md).

## License

MIT, see [LICENSE](LICENSE). Calm Launcher © jcherrerosl, based on
[MinimalSF](https://github.com/DHIRAJ-J-S/MinimalSF_Launcher) © Dhiraj J S. Thank you, Dhiraj, for
building such a good base. 🌿
