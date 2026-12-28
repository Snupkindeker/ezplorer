# Ezplorer

[English](README.md) | [Русский](README.ru.md)

**Ezplorer** is a fast, modern, and feature-rich file manager for Android built with Jetpack Compose and Material 3.

Package ID: `com.snupkindeker.ezplorer`

---

## ✨ Features

### 📂 Browsing & Navigation
- **Recent Files tab** — direct fast filesystem scan (excluding `Android`, `LOST.DIR`, and hidden files), grouped by date (`Today`, `Yesterday`, `This week`, `This month`, `Month Year`), sorted by modification date.
- **Overview tab** — customizable category grid (`Documents`, `Images`, `Videos`, `Music`, `Archives`, `APK`), plus quick access to `Downloads` and internal `Storage`. Supports adding custom categories and removing unwanted ones.
- **File Browser** — folder navigation, "Folders" / "Files" sections, breadcrumb-style back navigation, and type filter chips (`All`, `DOC`, `XLS`, `PDF`, `PPT`, `Other...`, etc.) in categories.
- **List & Grid views** — toggleable 3-column grid or detailed list view.
- **Previews & Icons** — image thumbnails via Coil and distinct color-coded icons for audio, video, archives, PDF, DOCX, XLSX, PPTX, APK, code, and folders.

### 🔍 Fast Search
- Global search tab and scoped search (inside current folder or category) via the magnifying glass icon.
- Supports glob masks (`*.mp3`, `photo_*.jpg`, `???.txt`) and multi-word queries (all tokens must match).
- Optimized for performance: DFS traversal on `Dispatchers.IO`, coroutine cancellation, 300 ms debounce, and a bounded min-heap returning up to 500 newest matches.

### 🛠️ File Operations
- **Multi-selection** via long press with a contextual bottom action bar:
  - **Share** (system share sheet via `FileProvider`)
  - **Move** / **Copy to...** (with folder picker and automatic conflict renaming like `name (1).ext`)
  - **Delete** (with confirmation dialog)
  - **More menu**:
    - Copy path to clipboard
    - Rename
    - Open with another app (system chooser)
    - Details (name, full path, type, size, modification date)
    - Extract archive (in browser/categories)
    - Add to archive (in browser/categories)
- **Open files** via `FileProvider` with MIME resolution and graceful fallbacks.

### 🗜️ Built-in Archiver
Supports viewing, extracting, and creating archives with password support.

| Format | View / Extract | Create | Password (Extract) | Password (Create) |
| :--- | :---: | :---: | :---: | :---: |
| **ZIP** | ✅ | ✅ | ✅ (AES / ZipCrypto) | ✅ (AES-256) |
| **7z** | ✅ | ✅ | ✅ | ✅ (data + header encryption) |
| **RAR4 / RAR5** | ✅ | ❌* | ✅ | — |
| **TAR** | ✅ | ✅ | — | — |
| **TAR.GZ / TGZ** | ✅ | ✅ | — | — |
| **TAR.XZ / TXZ** | ✅ | ✅ | — | — |
| **TAR.BZ2 / TBZ2** | ✅ | ❌ | — | — |
| **GZ / XZ / BZ2** | ✅ | ❌ | — | — |

\* RAR creation is not supported because RAR/RAR5 is a proprietary closed format; open-source libraries provide read/extract support only.

- **Internal Archive Viewer** opens automatically when no default external app is available to handle the archive.
- Built-in path traversal protection (`safeTarget` / Zip-Slip protection) and destination-inside-source validation.
- Extraction progress reporting.

### ⚙️ Settings
- **Theme**: System / Light / Dark.
- **Accent color**: 7 soft presets + custom RGB color picker.
- **Categories management**: delete built-in categories, reset to defaults, or add custom categories (custom title, file extensions list, and icon).
- Persisted via `SharedPreferences` + `StateFlow`.

### 🌍 Localization
- Full Russian and English UI localization (`values/strings.xml`, `values-en/strings.xml`), including localized date headers, file types, size units, and category titles.

---

## 🧱 Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3
- **Min SDK:** 29 (Android 10) · **Target/Compile SDK:** 37.1
- **Async / State:** Kotlin Coroutines, `StateFlow`
- **Image Loading:** Coil (`io.coil-kt:coil-compose`)
- **Archives:**
  - Apache Commons Compress (`1.26.1`) + `org.tukaani:xz` — TAR, GZ, XZ, BZ2
  - Zip4j (`net.lingala.zip4j:zip4j`) — ZIP + AES encryption
  - junrar (`com.github.junrar:junrar`) — RAR4 reading/extraction
  - 7-Zip-JBinding-4Android (`com.github.omicronapps:7-Zip-JBinding-4Android`) — 7z create/extract & RAR5 read/extract

---

## 🚀 Build & Run

### Prerequisites
- Android Studio (latest stable)
- JDK 17+
- Android SDK 37.1

### Debug build

```bash
./gradlew assembleDebug
```

### Local signed release build
Release signing is configured via environment variables (no `keystore.properties` required):

**PowerShell (Windows):**

```powershell
$env:KEYSTORE_PATH     = "D:\path\to\ezplorer-release.jks"
$env:KEYSTORE_PASSWORD = "your_store_password"
$env:KEY_ALIAS         = "ezplorer"
$env:KEY_PASSWORD      = "your_key_password"

./gradlew clean assembleRelease
```

**Bash (Linux/macOS):**

```bash
export KEYSTORE_PATH="$HOME/keys/ezplorer-release.jks"
export KEYSTORE_PASSWORD="your_store_password"
export KEY_ALIAS="ezplorer"
export KEY_PASSWORD="your_key_password"

./gradlew clean assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

Verify signature:

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

---

## 🧪 Testing

The project includes 130+ local JVM unit tests covering:
- File type formatting
- Category filters and custom categories
- Date grouping
- File size formatting
- Archive format detection
- Glob/mask search matcher
- File extension utilities
- Default settings and categories validation

Run tests:

```bash
./gradlew testDebugUnitTest
```

---

## 🤖 CI/CD (GitHub Actions)

Workflow file: `.github/workflows/android.yml`

- **Push / Pull Request to `main` / `master`:** runs unit tests and builds `app-debug.apk`, uploading it as an artifact.
- **Push tag `v*` (e.g., `v1.0.0`):** runs tests, decodes release keystore from secrets, builds signed `app-release.apk`, verifies signature, uploads artifact, and attaches APK to the GitHub Release.

### Required Repository Secrets

| Secret | Description |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded `.jks` keystore file |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

---

## 🔐 Permissions & Security Notes

- `MANAGE_EXTERNAL_STORAGE` — required for full filesystem access, direct scanning, moving/copying/renaming files, and archive operations across the whole storage. Users grant it via the system All Files Access settings screen.
- `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` — kept with `maxSdkVersion` constraints for legacy compatibility.
- `FileProvider` — used for secure content URI sharing (`${applicationId}.fileprovider`).
- `REQUEST_INSTALL_PACKAGES` is intentionally **not** requested, avoiding Google Play Protect false-positive malware flags.

---

## 📁 Project Structure (highlights)

```text
app/src/main/java/com/snupkindeker/ezplorer/
├── data/
│   ├── AppSettings.kt         # Theme, accent, categories models & defaults
│   ├── FileItem.kt            # File entry model
│   ├── FileRepository.kt      # Scanning, directory listing, search, copy/move/rename/delete
│   └── SettingsRepository.kt  # SharedPreferences persistence
├── ui/
│   ├── EzplorerApp.kt         # Root navigation & tab/state host
│   ├── RecentFilesScreen.kt   # Recent files tab
│   ├── OverviewScreen.kt      # Overview categories tab
│   ├── SearchScreen.kt        # Global & scoped search
│   ├── FileBrowserScreen.kt   # Folder/category browser
│   ├── ArchiveViewerScreen.kt # Built-in archive viewer & extractor
│   ├── SettingsScreen.kt      # Settings UI
│   ├── Selection*.kt          # Multi-selection bar, dialogs, action controller
│   ├── FolderPickerDialog.kt  # Destination folder picker
│   ├── CreateArchiveDialog.kt # Archive creation dialog
│   ├── ArchivePasswordDialog.kt
│   ├── FileDetailsDialog.kt
│   ├── RenameDialog.kt
│   ├── FilePreview.kt / FileIconMapper.kt / FileComponents.kt
│   ├── DateGrouping.kt / CategoryFilters.kt / CategoryLocalization.kt
│   └── theme/                 # Material 3 theme with custom accent support
└── util/
    ├── ArchiveManager.kt      # Archive detect/list/extract/create engine
    ├── FileOpener.kt          # Open/share via FileProvider
    ├── FileTypeFormatter.kt   # Localized human-readable file type labels
    ├── FileTypeUtils.kt       # Extension matching helpers
    ├── FileUtils.kt           # Size/date formatting, clipboard
    └── SearchMatcher.kt       # Glob & multi-token matcher
```

---

## 👤 Author

Developed by **Snupkindeker** (`com.snupkindeker.ezplorer`).

## 📜 License

Licensed under [MIT License](LICENSE)
