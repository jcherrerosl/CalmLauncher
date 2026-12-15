# Security Policy

## Supported versions

Only the latest release gets fixes. Please update before reporting.

## Reporting a problem

Please **don't open a public issue** for security problems. Report them privately instead:
[Security → Report a vulnerability](https://github.com/jcherrerosl/CalmLauncher/security/advisories/new).

Include what's affected, how to reproduce it, and which version you tested.

## Scope

Calm Launcher has no internet permission, so most issues will be about other apps on the phone
misusing it, for example:

- Reading Calm Launcher's data (keywords, todos, hidden or distracting apps, widgets) from another app
- Launching apps, or skipping the pause before a distracting app, without the user's action
- Getting around the signature permission that protects the optional plugin connection

Calm Launcher is based on [MinimalSF](https://github.com/DHIRAJ-J-S/MinimalSF_Launcher). If a problem
is also in MinimalSF, it's kind to let its author know too.
