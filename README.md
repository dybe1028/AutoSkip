# AutoSkip (v0.1.2)

> **Tự động bỏ qua quảng cáo trên Android** bằng Accessibility Service kết hợp Computer Vision hai tầng & giao diện tùy biến hiện đại.

*Không dành cho người dùng mua YouTube Premium hay sử dụng bản mod YouTube.*

---

## 🌟 Tính năng nổi bật

### 🔍 Tự động bỏ qua quảng cáo
Phát hiện và nhấn nút "Bỏ qua / Skip" trên YouTube và các ứng dụng video khác.

### 🤖 Phát hiện 2 tầng thông minh
- **Tầng 1 — Cây UI (Accessibility Node)**: Tìm nút nhanh qua viewId, text, contentDescription mà không tốn pin.
- **Tầng 2 — Computer Vision**: Khi cây UI bị che hoặc nằm trong SurfaceView:
  - *Stage 1 – ML Kit OCR*: Phát hiện vị trí từ khóa "Bỏ qua / Skip" trên ảnh màn hình.
  - *Stage 2 – OpenCV Template Matching*: So sánh vùng phát hiện với ảnh mẫu thật để tránh nhấn nhầm (false positive).

### 🎮 Hai phương thức kích hoạt (Activation Mode)
- **Trực tiếp (Direct)**: Bật/tắt automation ngay trong ứng dụng AutoSkip.
- **Popup nổi (Floating Popup)**: Bật/tắt bằng nút popup nổi, hoạt động trên mọi ứng dụng — không cần quay lại AutoSkip.

### 🪟 Popup Overlay tùy chỉnh hoàn toàn
- Giao diện popup nổi điều khiển automation từ xa trên mọi màn hình.
- Tùy chỉnh màu sắc từng thành phần: nền, nút Power (bật/tắt), nút đóng, văn bản, đường phân cách.
- Điều chỉnh tỉ lệ (scale) của popup.

### 🚀 Tự động bật khi mở YouTube
- Tuỳ chọn tự động bật automation ngay khi YouTube được mở.
- Tự động tắt khi rời khỏi YouTube (chỉ áp dụng nếu tính năng này kích hoạt ban đầu).
- Mặc định: **Tắt**.

### 🖼️ Viền màn hình tràn viền thực tế (Full-screen Overlay Border)
- Hiển thị viền tín hiệu pulsing / breathing ôm sát viền vật lý của thiết bị.
- Tự động xử lý notch/tai thỏ, status bar, navigation bar (cả cử chỉ lẫn 3 nút).
- Tùy chỉnh màu sắc, độ dày, độ trong suốt, bo góc và kiểu animation (Pulse / Breathing / Static).

### 🖱️ Con trỏ ảo linh hoạt (Virtual Cursor)
- Hiển thị con trỏ ảo báo hiệu vị trí tap thực tế theo thời gian thực.
- Tùy chỉnh màu sắc, viền, hình dạng (Arrow / Circle / Crosshair), kích thước và chế độ hiển thị (Always / Ads Only).

### 🌐 Đa ngôn ngữ linh hoạt
- **Theo hệ thống (Follow System)** (mặc định).
- **Tiếng Anh (English)**.
- **Tiếng Việt (Vietnamese)**.
- Thay đổi ngôn ngữ có hiệu lực ngay lập tức.

### 🎨 Chủ đề & Cài đặt nâng cao
- 5 chủ đề màu sắc: System, Light, Dark, Purple, Ocean.
- Đồng bộ màu overlay (cursor + border) theo theme đang chọn.
- Lưu trữ cài đặt phản hồi tức thì bằng Android Jetpack DataStore.
- Tùy chỉnh độ nhạy phát hiện, độ trễ tap, cooldown giữa các lần tap.

---

## 📋 Yêu cầu hệ thống

| Mục | Yêu cầu |
|-----|---------|
| Android | API 29+ (Android 10+) |
| Quyền chính | Accessibility Service (Dịch vụ Trợ năng) |
| Quyền chụp màn hình | `canTakeScreenshot="true"` (API 30+) |
| Quyền cử chỉ | `canPerformGestures="true"` |
| Ngôn ngữ hỗ trợ | English, Vietnamese, Dynamic System Locale |

---

## 🏗️ Kiến trúc ứng dụng

```
AutoSkip (v0.1.2)
├── UI & Navigation Layer (Jetpack Compose + AppCompatDelegate)
│   ├── MainActivity & AppTheme
│   ├── SetupScreen          — Tự động chuyển tiếp nếu đã bật Accessibility
│   ├── DashboardScreen      — Quản lý Bật/Tắt & xem trạng thái
│   ├── SettingsScreen       — Chung, Tự động hóa, Ngôn ngữ, Log debug, Data
│   ├── PopupAppearanceScreen — Tùy chỉnh giao diện Popup nổi
│   ├── CursorScreen         — Tùy chỉnh con trỏ ảo
│   ├── BorderScreen         — Tùy chỉnh viền màn hình
│   ├── ThemesScreen         — Chọn chủ đề màu
│   ├── AboutScreen          — Thông tin ứng dụng
│   └── AppDrawer            — Menu điều hướng (Navigation Drawer)
│
└── Service & Core Automation Layer
    ├── AutoSkipService (AccessibilityService)
    │   ├── Auto-start on YouTube detection (onAccessibilityEvent)
    │   ├── Layer 1: Accessibility Node Traversal (findAndClick + scoreSkipNode)
    │   └── Layer 2: Computer Vision Pipeline
    │       ├── ComputerVisionHelper  — Google ML Kit OCR pass
    │       ├── TemplateManager       — Load ảnh mẫu từ assets/
    │       └── DetectionPipeline    — OpenCV Template Matching pass
    ├── ServiceState          — Runtime state (Bật/Tắt, Paused, Activation Mode)
    └── Overlays
        ├── BorderOverlay     — Viền màn hình tràn viền
        ├── CursorOverlay     — Con trỏ ảo điểm tap
        └── PopupController   — Floating popup điều khiển automation
```

---

## 📂 Cấu trúc thư mục dự án

```
app/src/main/
├── java/com/dybe/autoskip/
│   ├── MainActivity.kt                  # Entry point, locale & navigation setup
│   ├── models/
│   │   ├── ActivationMode.kt            # Enum: DIRECT | POPUP
│   │   ├── AnimationType.kt             # Enum: PULSE | BREATHING | STATIC
│   │   ├── AppLanguage.kt               # Enum: SYSTEM | ENGLISH | VIETNAMESE
│   │   ├── AppTheme.kt                  # Enum: SYSTEM | LIGHT | DARK | PURPLE | OCEAN
│   │   ├── CursorSettings.kt            # Data class cài đặt con trỏ
│   │   ├── CursorShape.kt               # Enum: ARROW | CIRCLE | CROSSHAIR
│   │   ├── CursorVisibility.kt          # Enum: ALWAYS | ADS_ONLY
│   │   ├── OverlaySettings.kt           # Data class cài đặt viền màn hình
│   │   └── PopupAppearanceSettings.kt   # Data class giao diện Popup nổi
│   ├── overlay/
│   │   ├── BorderOverlay.kt             # Viền màn hình tràn viền thực tế
│   │   ├── CursorOverlay.kt             # Con trỏ ảo hiển thị điểm tap
│   │   └── PopupController.kt           # Floating popup bật/tắt automation
│   ├── screens/
│   │   ├── AboutScreen.kt
│   │   ├── BorderScreen.kt
│   │   ├── CursorScreen.kt
│   │   ├── DashboardScreen.kt
│   │   ├── PopupAppearanceScreen.kt     # Tùy chỉnh giao diện Popup nổi
│   │   ├── SettingsScreen.kt
│   │   ├── SetupScreen.kt
│   │   └── ThemesScreen.kt
│   ├── services/
│   │   ├── AutoSkipService.kt           # Accessibility Service chính
│   │   └── ServiceState.kt             # Quản lý trạng thái runtime (StateFlow)
│   ├── settings/
│   │   ├── AppSettings.kt              # SharedPreference: Overlay & Theme
│   │   ├── SettingsDataStore.kt        # DataStore Preference keys
│   │   ├── SettingsRepository.kt       # Repository + AppPreferences data class
│   │   └── SettingsViewModel.kt        # ViewModel cho Settings screen
│   ├── ui/
│   │   └── drawer/
│   │       └── AppDrawer.kt            # Navigation Drawer
│   └── utils/
│       ├── ComputerVisionHelper.kt     # ML Kit OCR pass
│       ├── DetectionPipeline.kt        # OpenCV Template Matching pass
│       ├── NotificationUtils.kt        # Foreground notification helper
│       ├── PermissionUtils.kt          # Kiểm tra Accessibility service status
│       └── TemplateManager.kt          # Quản lý ảnh mẫu Skip button
├── assets/
│   └── skip_templates/                  # Ảnh mẫu nút Skip/Bỏ qua (Dark/Light)
└── res/
    ├── values/strings.xml               # Chuỗi giao diện tiếng Anh (Default)
    ├── values-vi/strings.xml            # Chuỗi giao diện tiếng Việt
    └── xml/locales_config.xml           # Cấu hình Per-app Languages (Android 13+)
```

---

## 🛠️ Công nghệ sử dụng

| Thư viện / API | Mục đích |
|----------------|----------|
| **Android Accessibility API** | Đọc cây giao diện UI, thực hiện cử chỉ tap tự động |
| **Google ML Kit Text Recognition** | OCR phát hiện vị trí từ khóa Skip trên màn hình |
| **OpenCV 4.9 for Android** | Template matching xác nhận nút bỏ qua thực tế |
| **Jetpack Compose & Material 3** | Giao diện hiện đại, hỗ trợ Dark Mode & Dynamic Theme |
| **Android Jetpack DataStore** | Lưu trữ cài đặt bất đồng bộ an toàn & reactive |
| **WindowManager Overlay** | Floating popup & overlay hoạt động trên mọi ứng dụng |
| **AppCompatDelegate & LocaleListCompat** | Đa ngôn ngữ linh hoạt trên mọi phiên bản Android |

---

## ⚙️ Cài đặt quan trọng

### Settings → Chung (General)
| Tùy chọn | Mô tả | Mặc định |
|----------|-------|----------|
| Auto-start on Accessibility | Tự động bật automation khi Accessibility Service được bật | Tắt |
| Notifications | Hiển thị thông báo thường trực khi automation đang chạy | Bật |
| Auto-start on YouTube | Tự động bật automation khi mở YouTube | **Tắt** |
| Phương thức kích hoạt | Direct hoặc Popup nổi | Direct |

### Settings → Tự động hóa (Automation)
| Tùy chọn | Phạm vi | Mặc định |
|----------|---------|----------|
| Độ nhạy phát hiện | 0.80 – 1.00 | 0.95 |
| Độ trễ tap | 0 – 500 ms | 50 ms |
| Cooldown giữa 2 lần tap | 300 – 3000 ms | 700 ms |

---

## 📝 Nhật ký thay đổi

### v0.1.2
- 🎮 **Thêm Activation Mode**: Chọn giữa điều khiển Trực tiếp hoặc qua Popup nổi.
- 🪟 **Floating Popup**: Popup nổi bật/tắt automation từ mọi ứng dụng, tùy chỉnh màu sắc đầy đủ.
- 🚀 **Auto-start on YouTube**: Tự động bật automation khi mở YouTube, tự tắt khi rời.
- 🎨 **Thêm màn hình Popup Appearance**: Tùy chỉnh chi tiết giao diện Popup nổi.

### v0.1.1
- ⚙️ **Sửa lỗi viền màn hình**: Viền overlay mở rộng sát mép màn hình thực tế, xử lý chuẩn notch và navigation bar.
- 🌐 **Thêm chọn ngôn ngữ**: Hỗ trợ Theo hệ thống, Tiếng Anh và Tiếng Việt trong Settings → Chung.
- 🔄 **Khởi chạy thông minh**: Tự động chuyển tiếp đến Dashboard khi quyền Trợ năng đã được cấp.
- 🛠️ **Cập nhật tương thích**: Cập nhật Theme AppCompat cho tương thích chuẩn hệ thống.

---

*AutoSkip by DyBe · v0.1.2*
