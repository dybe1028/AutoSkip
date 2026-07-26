# AutoSkip (v0.1.1)

> **Tự động bỏ qua quảng cáo trên Android** bằng Accessibility Service kết hợp Computer Vision hai tầng & giao diện tùy biến hiện đại.

*Không dành cho người dùng mua YouTube Premium hay sử dụng bản mod YouTube.*

---

## 🌟 Tính năng nổi bật (v0.1.1)

- 🔍 **Tự động bỏ qua quảng cáo**: Phát hiện và nhấn nút "Bỏ qua / Skip" trên YouTube và các ứng dụng video khác.
- 🤖 **Phát hiện 2 tầng thông minh**:
  - **Tầng 1 (Cây UI - Accessibility Node)**: Tìm nút nhanh qua viewId, text, contentDescription mà không tốn pin.
  - **Tầng 2 (Computer Vision)**: Khi cây UI bị che hoặc nằm trong SurfaceView:
    - *Stage 1 – ML Kit OCR*: Phát hiện vị trí từ khóa Bỏ qua / Skip trên ảnh màn hình.
    - *Stage 2 – OpenCV Template Matching*: So sánh vùng phát hiện với ảnh mẫu thật để tránh nhấn nhầm (false positive).
- 🖼️ **Viền màn hình tràn viền thực tế (Full-screen Overlay Border)**:
  - Hiển thị viền tín hiệu pulsing / breathing ôm sát viền vật lý của thiết bị.
  - Tự động xử lý notch/tai thỏ/nốt nốt (display cutout), status bar, navigation bar (cả cử chỉ lẫn 3 nút).
- 🖱️ **Con trỏ ảo linh hoạt (Virtual Cursor)**:
  - Hiển thị con trỏ ảo báo hiệu vị trí tap thực tế theo thời gian thực.
  - Tùy chỉnh màu sắc, viền, hình dạng (arrow, circle, crosshair), kích thước và chế độ hiển thị (Always / Ads Only).
- 🌐 **Đa ngôn ngữ linh hoạt (Localization)**:
  - **Theo hệ thống (Follow System)** (mặc định) — Tự động chuyển ngôn ngữ theo điện thoại.
  - **Tiếng Anh (English)**.
  - **Tiếng Việt (Vietnamese)**.
  - Thay đổi ngôn ngữ có hiệu lực ngay lập tức.
- 🚀 **Khởi chạy thông minh (Smart App Launch)**:
  - Tự động phát hiện trạng thái quyền Trợ năng (Accessibility Service).
  - Nếu đã cấp quyền: Bỏ qua màn hình Setup, đi thẳng vào Dashboard ở trạng thái **ĐANG CHẠY (RUNNING)**.
- 🎨 **Chủ đề & Cài đặt nâng cao**:
  - Lưu trữ cài đặt phản hồi tức thì bằng Android Jetpack DataStore.
  - Tùy chỉnh độ nhạy phát hiện, độ trễ tap, cooldown giữa các lần tap, đồng bộ màu sắc theme với overlay.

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
AutoSkip (v0.1.1)
├── UI & Navigation Layer (Jetpack Compose + AppCompatDelegate)
│   ├── MainActivity & AppTheme
│   ├── SetupScreen (Tự động chuyển tiếp nếu đã bật Accessibility)
│   ├── DashboardScreen (Quản lý Bật/Tắt & xem trạng thái)
│   ├── SettingsScreen (Cài đặt Chung, Tự động hóa, Ngôn ngữ, Log debug, Data)
│   ├── CursorScreen, BorderScreen, ThemesScreen & AboutScreen
│   └── AppDrawer (Menu điều hướng)
│
└── Service & Core Automation Layer
    └── AutoSkipService (AccessibilityService)
        ├── Layer 1: Accessibility Node Traversal (findAndClick)
        └── Layer 2: Computer Vision Pipeline
            ├── ComputerVisionHelper (Google ML Kit OCR)
            ├── TemplateManager (Load ảnh mẫu từ assets/)
            └── DetectionPipeline (OpenCV Template Matching)
```

---

## 📂 Cấu trúc thư mục dự án

```
app/src/main/
├── java/com/dybe/autoskip/
│   ├── MainActivity.kt               # Main Activity (AppCompatDelegate locale & start destination)
│   ├── models/
│   │   ├── AppLanguage.kt            # Enum ngôn ngữ (SYSTEM, ENGLISH, VIETNAMESE)
│   │   ├── AppTheme.kt               # Enum chủ đề màu sắc
│   │   ├── CursorSettings.kt         # Model cài đặt con trỏ
│   │   └── OverlaySettings.kt        # Model cài đặt viền màn hình
│   ├── overlay/
│   │   ├── BorderOverlay.kt          # Viền màn hình tràn viền thực tế
│   │   └── CursorOverlay.kt          # Con trỏ ảo hiển thị điểm tap
│   ├── screens/                      # Giao diện Compose (Dashboard, Setup, Settings...)
│   ├── services/
│   │   ├── AutoSkipService.kt        # Accessibility Service chính
│   │   └── ServiceState.kt           # Quản lý trạng thái Bật/Tắt dịch vụ
│   ├── settings/
│   │   ├── AppSettings.kt            # SharedPreference storage cho Overlay & Theme
│   │   ├── SettingsDataStore.kt      # DataStore Preference keys
│   │   ├── SettingsRepository.kt     # Repository cho AppPreferences
│   │   └── SettingsViewModel.kt      # ViewModel cho Settings
│   └── utils/
│       ├── ComputerVisionHelper.kt   # ML Kit OCR pass
│       ├── DetectionPipeline.kt      # OpenCV matching pass
│       ├── TemplateManager.kt        # Manager quản lý ảnh mẫu
│       └── PermissionUtils.kt        # Kiểm tra Accessibility service status
├── assets/
│   └── skip_templates/               # Ảnh mẫu nút Skip/Bỏ qua (Dark/Light)
└── res/
    ├── values/strings.xml            # Chuỗi giao diện tiếng Anh (Default)
    ├── values-vi/strings.xml         # Chuỗi giao diện tiếng Việt
    └── xml/locales_config.xml        # Cấu hình Per-app Languages (Android 13+)
```

---

## 🛠️ Công nghệ sử dụng

| Thư viện / API | Mục đích |
|----------------|----------|
| **Android Accessibility API** | Đọc cây giao diện UI, thực hiện cử chỉ tap tự động |
| **Google ML Kit Text Recognition** | Nhận diện văn bản OCR phát hiện vị trí từ khóa skip |
| **OpenCV 4.9 for Android** | Template matching xác nhận nút bỏ qua thực tế |
| **Jetpack Compose & Material 3** | Giao diện hiện đại, mượt mà, hỗ trợ Dark Mode & Dynamic Theme |
| **Android Jetpack DataStore** | Lưu trữ cài đặt bất đồng bộ an toàn & reactive |
| **AppCompatDelegate & LocaleListCompat** | Chuyển đổi đa ngôn ngữ linh hoạt trên mọi phiên bản Android |

---

## 📝 Nhật ký thay đổi v0.1.1

- ⚙️ **Sửa lỗi viền màn hình**: Viền overlay mở rộng sát mép màn hình thực tế, xử lý chuẩn notch và navigation bar.
- 🌐 **Thêm chọn ngôn ngữ**: Hỗ trợ ngôn ngữ Theo hệ thống (mặc định), Tiếng Anh và Tiếng Việt trong Settings → Chung.
- 🔄 **Khởi chạy thông minh**: Tự động chuyển tiếp đến Dashboard khi quyền Trợ năng đã được cấp.
- 🛠️ **Cập nhật tương thích**: Cập nhật Theme AppCompat cho tương thích chuẩn hệ thống.

---

*AutoSkip by DyBe · v0.1.1*
