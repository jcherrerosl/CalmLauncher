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

## Build

```
./gradlew assembleDebug
```

Needs JDK 17+ and the Android SDK (platform 36). Requires Android 8.0 or newer.

## License

MIT, see [LICENSE](LICENSE). Based on MinimalSF, © Dhiraj J S.
