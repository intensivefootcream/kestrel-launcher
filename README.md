<p align="center"><img src="docs/images/banner.png" width="100%" alt="Kestrel. One search bar for your day."></p>

<p align="center">
<a href="../../releases/latest"><img alt="Download APK" src="https://img.shields.io/badge/Download-Kestrel.apk-125747"></a>
<a href="#install"><img alt="Android 10 and newer" src="https://img.shields.io/badge/Android-10%2B-185649"></a>
<a href="../../releases/latest"><img alt="APK size" src="https://img.shields.io/badge/APK-2.2%20MiB-14554a"></a>
<a href="#privacy"><img alt="Core tools work offline" src="https://img.shields.io/badge/Core-offline-276158"></a>
<a href="../../actions/workflows/android.yml"><img alt="Build" src="https://github.com/intensivefootcream/kestrel-launcher/actions/workflows/android.yml/badge.svg"></a>
</p>

**Find an app, capture a task or copy a calculation without leaving your keyboard.**

## Why Kestrel

You're in a spreadsheet on a tablet. A colleague sends a euro price and asks for your estimate in kroner. Type `100 EUR to DKK` and press Enter. Kestrel copies the result and closes. Paste it straight into the sheet.

Android's [productivity guidance](https://developer.android.com/productivity/guides) highlights the value of keyboard navigation, mouse input and resizable windows. Kestrel uses a floating activity on wide screens. Results stay on the left while the right pane changes from your day to a preview. On a phone, search stays above the list and the preview opens on demand.

```mermaid
flowchart TD
    A["Type or share text"] --> B{"What matches?"}
    B --> C["Apps, files and plans"]
    B --> D["Calculation, link or price"]
    B --> E["Search or chat"]
    C --> F["Open, edit or preview"]
    D --> G["Copy and dismiss"]
    E --> H["Submit to the chosen service"]
```

| Task | Typical workflow with separate apps | In Kestrel |
|---|---|---|
| Save an idea | Open a note editor and start a note | Type `n`, a space and your idea |
| Find a PDF | Browse folders and open a viewer | Type `f report` to preview a linked file |
| Plan the day | Switch between calendar, tasks and weather | Check the harbour, open tasks and upcoming events together |
| Clean a link | Edit the query string manually | Share the URL, review the result and copy it |

## See it

These are Android 15 Robolectric renders of the Compose UI with sample data. They show the app in test windows, without Samsung system chrome.

| Wide window in daylight | Dark theme |
|---|---|
| ![Home in daylight](docs/images/day.png) | ![Dark home](docs/images/night.png) |
| The launchpad and daily overview | The same view with the night harbour |

<p align="center"><img width="30%" src="docs/images/phone.png" alt="Compact overview"> &nbsp; <img width="30%" src="docs/images/black.png" alt="Black theme"> &nbsp; <img width="30%" src="docs/images/settings.png" alt="Settings with theme samples"></p>
<p align="center"><sub>Compact home · AMOLED · Appearance and access</sub></p>

## Install

1. Download **[Kestrel.apk](../../releases/latest)** on the Android device.
2. Open it. If prompted, allow installs for the browser or file manager you used. You can revoke that permission after installation.
3. Launch Kestrel. Try `12 x 49,95` or press F1 for the built-in guide.
4. Pin the app to the DeX taskbar or add Kestrel from the Quick Settings tile editor. **Settings → Digital assistant** requests the assistant role where supported. Samsung Home can stay in place.
5. Link a folder and a calendar only if you want those results. Choose a theme, turn off motion or select **Search only** for a quieter workspace.

Kestrel is a separate app from Aster. Existing Aster data and permissions stay with Aster. Install future Kestrel builds over this one using the same signing certificate.

## Everyday use

| Type or press | What happens |
|---|---|
| An app name, then Enter | Launch it. Tap its star or press Ctrl P to pin it |
| ↑ / ↓, Tab, Shift Tab | Select results or move between controls |
| Esc, Ctrl K, Ctrl comma, F1 | Back, search, settings, guide |
| Alt 1 through Alt 6 | Task, note, chat, translate, capture, files |
| `t Buy coffee`, `n Idea for Friday` | Save locally with Enter. Open Notebook to edit or complete |
| `ev Lunch` | Draft an event in your calendar app for review |
| `f report`, `pv report` | Search linked filenames. Preview images, the first PDF page or up to 6,000 text characters |
| `12 x 49,95`, `(30+5)*2`, `100 EUR to DKK` | Copy the calculation or conversion. The date comes from [ECB reference rates](https://www.ecb.europa.eu/stats/eurofxref/euro_reference_exchange_rates/html/index.en.html) |
| `clip`, `wc some text`, `clean https://…` | Read copied text on request, count it or remove common tracking parameters |
| `g`, `yt`, `maps`, `wiki` followed by a query | Open a web search. Add your own HTTPS templates in Web shortcuts |
| `ai` then Space | Continue an in-memory chat. Ctrl Enter sends. Configure provider, model and instructions in Connections |
| `tr` then Space | Translate inside Kestrel using Google Translate or a connected model |
| `shot` or Ctrl Shift S | Request Android's capture picker. Select an app or screen where offered |
| `compress`, `colour` | Open an image. Tap to sample a colour or drag to crop, highlight or redact. Export PNG or JPEG. Ctrl Enter closes the editor |
| `volume`, `minimal`, `aliases` | Show media volume, switch the dashboard or open the guide |

## Privacy

No Kestrel account, tracking SDK, advertising or developer backend. No overlay, accessibility service or all-files permission. Device-local tasks, notes, settings and pins are stored in the app sandbox with Android backup disabled. Clearing app data removes them. API keys are encrypted with an Android Keystore key. Chat history is held in memory. Treat drafts, screenshots, notes and clipboard contents as sensitive.

| Access | What it does | Required? |
|---|---|---|
| Internet | On launch or resume, update cached forecast data and ECB rates when due. Also supports optional AI and web translation | Declared at install. Core local tools work offline |
| Calendar read | Show and search the next seven days of visible events | Optional prompt |
| Document access | Index filenames in folders you explicitly choose and preview selected documents | Optional system picker |
| Audio settings | Show the system media volume control | Declared at install |
| Foreground service and media projection | Capture a single frame with a temporary service and notification | Only when requested and approved |
| Assistant role / Quick Settings | Open the palette from Android | Optional |

The default forecast sends Copenhagen coordinates to [Open-Meteo](https://open-meteo.com/) under its noncommercial terms. You can enter other coordinates or switch to [MET Norway](https://api.met.no/). Weather data is attributed to the selected source under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The forecast may be cached. No GPS permission is requested.

Web searches send submitted queries to the destination site. Google Translate runs in a restricted web view and may store cookies. AI is optional. OpenAI, Gemini, Claude, Mistral and DeepSeek require a supported API model and your own credentials. Charges and quotas depend on your provider. Sending includes the prompt, applicable instructions and recent conversation. Review the daily brief draft before sending calendar or task text. Share exports may remain in private cache until a subsequent share cleans files older than a day.

<details>
<summary>Troubleshooting</summary>

- **I cannot select Downloads.** Android restricts [certain folder roots](https://developer.android.com/training/data-storage/shared/documents-files). Select a subfolder in Documents or Downloads. The index covers up to 5,000 files and 1,200 folders. Use Refresh file index after changing files.
- **No events.** Check calendar access, account sync and visible calendars. Creating an event opens your calendar editor.
- **A capture looks blank.** Protected windows may be hidden. Approve a new [screen capture session](https://developer.android.com/media/grow/media-projection) and select the target app. Return to Kestrel if Android switched windows.
- **AI or translation is unavailable.** Check network, model ID, API key and quota. A consumer chat subscription may have separate billing. Google may require consent or limit embedded pages.
- **The assistant choice is missing.** Use the Quick Settings tile or pin the app. System shortcuts and assistant gestures vary by device.
- **No rates.** A first online refresh is required. Search for `rates`. Cached rates retain their publication date.

</details>

<details>
<summary>Build and release</summary>

Use JDK 21, Gradle 8.14.3, Android SDK 35 and Build Tools 35.0.0. Android Gradle Plugin 8.7.3, Kotlin and Compose compiler 2.0.21, and Compose BOM 2024.12.01 are pinned. Java/Kotlin bytecode targets 17. Robolectric and JUnit are test-only.

```sh
gradle testDebugUnitTest assembleDebug
# Export KEYSTORE (absolute PKCS12 path) and KEY_PASS in a private shell.
# Alias kestrel uses the store password. Signing credentials are mandatory.
gradle assembleRelease
```

For automated releases configure private Actions secrets KESTREL_STORE (base64 PKCS12) and KESTREL_PASSWORD, then push a version tag matching the version in app/build.gradle. The workflow skips publishing without secrets. Never commit signing material.

| Location | Responsibility |
|---|---|
| app/src/main/kotlin/app/kestrel/Palette.kt and Today.kt | Adaptive home, keyboard selection, artwork and forecast |
| MainActivity.kt, Search.kt and Tools.kt | Device actions, results, parsing and conversion |
| Detail.kt, Shortcuts.kt and Connect.kt | Editors, preferences, shortcuts and network clients |
| Capture.kt and Studio.kt | One-shot capture, previews and image edits |
| app/src/test | Command tests and native graphics window renders |

</details>

## Compatibility and checks

Android 10 or later, targeting Android 15. Designed for Android 16 and DeX. Local tests cover expression parsing, URL cleanup, currency fixtures, ranking, task saving, chat alias routing and compact and wide Compose rendering. The light, dark and true-black themes were rendered with sample content. Hardware focus, screen capture, real calendar and storage providers, live AI, Translate consent, Samsung gestures and external displays require real-device checks.

This release does not migrate Aster data, sync cloud tasks, schedule reminders, install updates automatically, lock the device or control Stay Awake directly. Image compression is local. Images opened for editing are limited to 3,200 pixels on the longest edge. No globally intercepted keyboard shortcut is required.

[MIT licence](LICENSE) · © intensivefootcream

<img width="55" src="docs/images/logo-128.png" alt="Kestrel">
