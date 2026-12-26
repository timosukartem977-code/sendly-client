# SENDLY CLIENT — Minecraft Java 1.21.4

Dark, compact client-side menu inspired by modern client UIs. It is an original implementation, not a copy of Pulse Visual.

## Controls
- Right Shift: open/close menu
- Click the left navigation labels to switch pages
- Escape: close menu

## Build
Requires Java 21 and Gradle 8. Install Fabric Loom dependencies with internet access, then run:

```bash
gradle build
```

The mod JAR will be in `build/libs/`.

## GitHub Actions
The included workflow builds the JAR when you push to `main`/`master`, or when you manually run the workflow from the Actions tab. Download the `SENDLY-CLIENT-JAR` artifact from the completed run.
