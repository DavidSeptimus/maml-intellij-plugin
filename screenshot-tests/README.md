# Marketplace screenshots

Scripted capture of the raw screenshots for the JetBrains Marketplace page, and how to turn them into slides with
[mpshots](https://github.com/jreznot/mpshots). Remote Robot drives a sandbox IDE, and macOS `screencapture` saves what
is on screen.

Nothing here runs in `./gradlew check` or in CI. The capture code is in the `capture` source set, which only
`captureMarketplaceShots` compiles.

## Requirements

- macOS with a Retina (2×) main display with at least 1960×1120 points free of the menu bar and Dock; the task says so
  and stops if there is less. Each capture is a 1920×1080-point rectangle, which
  is 3840×2160 pixels at 2×, with the IDE zoomed to 150%: it lays out like a 1280×720 window, and mpshots gets
  `uiScale: 3`. The task fails if a capture comes out another size.
- The terminal that runs Gradle needs Screen Recording and Accessibility permission, and Automation permission for
  System Events (System Settings > Privacy & Security). macOS asks the first time.
- Node.js 18.17 or later, for mpshots.

## Capture

```bash
# 1. Start the sandbox: the IDE in uiTestIdeVersion (gradle.properties) with the plugin built from this checkout
#    and the Remote Robot server on port 8082 (-ProbotServerPort=<port> to change it).
./gradlew runIdeForUiTests

# 2. When it is up, capture. This takes over the screen, mouse and keyboard for a minute or two. If step 1 used
#    -ProbotServerPort, pass the same value here.
./gradlew :screenshot-tests:captureMarketplaceShots

# One capture only: the test name in MarketplaceShots.kt
./gradlew :screenshot-tests:captureMarketplaceShots -Pshots=overview
```

The capture writes a sample project to `/tmp/maml-marketplace/acme-gateway` from `src/capture/resources/sample-project`,
opens it, switches to Islands Dark, zooms the IDE to 150% and places its window at a fixed size. The PNGs go to
`docs/marketplace/screenshots/`. The sandbox keeps these settings, and a few the captures change (the folding outline,
the intention bulb, indent detection, the Settings tree width). Its config is in
`.intellijPlatform/sandbox/`, under the `_runIdeForUiTests` folders, and only this sandbox uses it.

`copyPaths` also checks what Copy Reference and Copy mx Query put on the clipboard. `docs/marketplace/shots.yaml` quotes
both, so change it with them.

The sample project lives under `/tmp` so that no user name can appear in a title bar or popup. Before committing new
captures, look at each one for personal data anyway.

## Build the slides

```bash
cd docs/marketplace
npx --yes github:jreznot/mpshots#v0.1.0 validate --strict
npx --yes github:jreznot/mpshots#v0.1.0 build --strict
```

`shots.yaml` holds the headlines, body text, crops and overlays. The slides go to `docs/marketplace/out/`, with an
`index.html` that shows them at about the size the Marketplace carousel does. To read crop rectangles off a capture,
run `npx --yes github:jreznot/mpshots#v0.1.0 grid screenshots/<name>.png`.

## Files

| File | What it does |
|---|---|
| `MarketplaceShotBase.kt` | Remote Robot connection, sample project, theme and window setup, capture and editor helpers. Adapted from Mermaid Studio's `DocScreenshotBase`. |
| `MarketplaceShots.kt` | One test per capture. |
| `SampleProject.kt` | Writes the sample project. |
| `src/capture/resources/sample-project/` | The MAML files, the JSON Schema and its mapping. |

## Troubleshooting

- **Keystrokes go to another app.** The IDE window has to be in front. The capture brings it forward with `osascript`,
  which needs Automation permission for System Events.
- **A component is not found.** Open `http://127.0.0.1:8082` while the sandbox runs to see the live component tree.
- **A balloon or prompt is in a capture.** IDE notifications are expired before each capture, but a macOS dialog is
  not: close it and capture again.
- **A capture fails waiting for a popup.** Each popup capture checks that the popup opened, so a slow daemon or a lost
  focus fails the test instead of saving a plain editor. Run that capture again.
