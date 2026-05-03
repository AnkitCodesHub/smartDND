# Smart DND Auto Responder 📵

An Android app that automatically sends status-based SMS replies to incoming callers when you're busy — without modifying Android's built-in DND system.

---

## 📋 Features

| Feature | Description |
|---------|-------------|
| **Status-based SMS** | Studying, Sleeping, Driving, In a Meeting |
| **Custom messages** | Per-status editable auto-reply text |
| **Spam prevention** | SMS cooldown per caller (default: 5 min) |
| **Urgent detection** | Repeat call within window → high-priority notification |
| **URGENT keyword** | SMS reply with "URGENT" triggers alert |
| **DND awareness** | Reads DND state and shows it in the UI |
| **Foreground service** | Stays alive in background reliably |
| **Boot persistence** | Auto-restarts after device reboot |
| **MVVM architecture** | ViewModel + LiveData + BroadcastReceivers |

---

## 🏗️ Project Structure

```
app/src/main/java/com/smartdnd/autoresponder/
├── data/
│   ├── AppConstants.kt          # All constants in one place
│   ├── UserStatus.kt            # Status data model
│   ├── PreferencesManager.kt    # SharedPreferences wrapper
│   └── CallLogManager.kt        # Cooldown & repeat-call tracking
├── utils/
│   ├── NotificationHelper.kt    # Channels + notification builders
│   ├── PermissionHelper.kt      # Runtime permission checks
│   ├── SmsHelper.kt             # SMS sending logic
│   └── DndHelper.kt             # DND state reading
├── receiver/
│   ├── CallReceiver.kt          # PHONE_STATE → auto-SMS logic
│   ├── SmsReceiver.kt           # Incoming SMS → URGENT detection
│   └── BootReceiver.kt          # Restarts service on boot
├── service/
│   └── AutoResponderService.kt  # Foreground service for reliability
├── viewmodel/
│   ├── MainViewModel.kt         # Main screen state
│   └── SettingsViewModel.kt     # Settings screen state
└── ui/
    ├── main/MainActivity.kt     # Main screen
    └── settings/SettingsActivity.kt  # Settings screen
```

---

## 🚀 Setup in Android Studio

1. **Clone or unzip** this project
2. Open in **Android Studio Hedgehog (2023.1)** or newer
3. Let Gradle sync complete
4. Connect a device or start an emulator (API 26+)
5. Click **Run ▶**

### First Launch
- App will request all required permissions
- Grant all of them for full functionality
- Select your status and enable auto-reply with the toggle

---

## 📱 Required Permissions

| Permission | Purpose |
|------------|---------|
| `READ_PHONE_STATE` | Detect incoming calls |
| `READ_CALL_LOG` | Read call history |
| `SEND_SMS` | Send auto-reply messages |
| `RECEIVE_SMS` | Detect incoming URGENT keyword |
| `READ_SMS` | Parse SMS content |
| `POST_NOTIFICATIONS` | Show urgent alerts (Android 13+) |
| `FOREGROUND_SERVICE` | Keep service alive |
| `RECEIVE_BOOT_COMPLETED` | Restart after reboot |

---

## ⚙️ How It Works

### Incoming Call Flow
```
📞 Phone rings
    │
    ├─ App disabled? → Skip
    ├─ Unknown number? → Skip (can't SMS)
    ├─ Repeat call within urgent window? → 🚨 Urgent notification
    ├─ SMS sent recently (cooldown)? → Skip
    └─ Send auto-reply SMS ✅
         └─ Record SMS sent time
```

### URGENT Keyword Flow
```
📨 SMS received
    │
    ├─ App disabled? → Skip
    └─ Contains "URGENT"? → 🚨 High-priority notification
```

---

## 🔧 Settings

| Setting | Default | Range |
|---------|---------|-------|
| SMS Cooldown | 5 min | 1–30 min |
| Urgent Repeat Window | 2 min | 1–10 min |

---

## ⚠️ Important Notes

- **Does NOT replace system DND** — works alongside it
- **Does NOT intercept calls** — only sends SMS after ring
- **Private/blocked numbers** — SMS cannot be sent (no number available)
- **Background limits** — Foreground service ensures BroadcastReceivers fire reliably on modern Android
- On some OEM devices (MIUI, OneUI, ColorOS), you may need to whitelist the app in battery settings

---

## 🧪 Testing

To test without a real second device:
1. Enable the app and select a status
2. Use Android Studio's **Emulator > Extended Controls > Phone** to simulate an incoming call
3. Check Logcat with tag `CallReceiver` to see auto-reply logic
4. For SMS test: use ADB: `adb shell am broadcast -a android.provider.Telephony.SMS_RECEIVED`

---

## 📦 Build Release APK

```bash
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release-unsigned.apk
```

---

## 🏛️ Architecture

```
UI Layer          →  MainActivity, SettingsActivity
ViewModel Layer   →  MainViewModel, SettingsViewModel (LiveData)
Data Layer        →  PreferencesManager, CallLogManager
Service Layer     →  AutoResponderService (Foreground)
Receiver Layer    →  CallReceiver, SmsReceiver, BootReceiver
Utils             →  SmsHelper, NotificationHelper, DndHelper, PermissionHelper
```

---

## 📄 License

MIT License — use freely for personal and educational purposes.
