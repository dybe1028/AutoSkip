# AutoSkip

> **Tự động bỏ qua quảng cáo trên Android** bằng Accessibility Service + Computer Vision hai tầng.

*Không dành cho người dùng mua YouTube Premium hay dùng PureTuber*
---

## Tính năng

- 🔍 **Phát hiện nút "Bỏ qua / Skip"** tự động trên YouTube và các ứng dụng video khác
- 🤖 **Pipeline hai tầng** giúp giảm thiểu nhấn nhầm (false positive):
  - **Tầng 1 – Google ML Kit OCR**: Quét chữ trên màn hình, xác định vùng chứa từ khóa skip/bỏ qua
  - **Tầng 2 – OpenCV Template Matching**: Xác nhận vùng đó có thực sự là nút bỏ qua không (so sánh với ảnh mẫu thật)
- 🖱️ **Nhấn tự động** bằng `dispatchGesture()` – vượt qua giới hạn `isClickable` của Accessibility API
- 🔁 **Quét liên tục** mỗi 1.2 giây để bắt kịp quảng cáo trong video (kể cả khi chạy trên `SurfaceView`)
- 🛡️ **Bảo vệ tự nhấn nhầm** – app lọc ra package của chính mình trước khi thực hiện bất kỳ hành động nào
- 🎨 **Border overlay** hiển thị trạng thái service đang hoạt động
- 💾 **Lưu trạng thái** qua `SharedPreferences` – không mất setting khi restart

---

## Yêu cầu

| Mục | Yêu cầu |
|-----|---------|
| Android | API 29+ (Android 10+) |
| Quyền | Accessibility Service |
| Quyền chụp màn hình | `canTakeScreenshot="true"` (Android 11+) |
| Quyền cử chỉ | `canPerformGestures="true"` |

---

## Kiến trúc

```
AutoSkipService (AccessibilityService)
├── Layer 1: Node Tree Traversal         ← Nhanh, ít tốn pin
│   └── findAndClick() – tìm nút qua viewId/text trong cây accessibility
│
└── Layer 2: Computer Vision (khi Layer 1 thất bại)
    ├── ComputerVisionHelper             ← ML Kit OCR (Stage 1)
    ├── TemplateManager                  ← Load ảnh mẫu từ assets/
    └── DetectionPipeline                ← OpenCV Template Matching (Stage 2)
```

### Luồng phát hiện (Layer 2)

```
Screenshot
    │
    ▼
ML Kit OCR ──── Không tìm thấy từ khóa ──→ Kết thúc
    │
    ▼ Tìm thấy "skip / bỏ qua"
Mở rộng ROI (±20%)
    │
    ▼
OpenCV matchTemplate (TM_CCOEFF_NORMED)
    │
    ├── score < 0.92 ──→ Bỏ qua (false positive)
    │
    └── score ≥ 0.92 ──→ ✅ Click!
```

---

## Cấu trúc thư mục

```
app/src/main/
├── java/com/dybe/autoskip/
│   ├── services/
│   │   ├── AutoSkipService.kt       # Accessibility Service chính
│   │   └── ServiceState.kt          # Quản lý trạng thái + persistence
│   ├── utils/
│   │   ├── ComputerVisionHelper.kt  # Stage 1: ML Kit OCR
│   │   ├── DetectionPipeline.kt     # Stage 2: OpenCV Template Matching
│   │   ├── TemplateManager.kt       # Load ảnh mẫu từ assets
│   │   ├── NotificationUtils.kt     # Foreground notification
│   │   └── PermissionUtils.kt       # Kiểm tra Accessibility enabled
│   ├── overlay/
│   │   └── BorderOverlay.kt         # Border hiển thị trạng thái
│   └── models/
│       └── OverlaySettings.kt
├── assets/
│   └── skip_templates/              # Ảnh mẫu nút Skip/Bỏ qua
│       ├── en_dark.png
│       ├── en_dark2.png
│       ├── en_light2.png
│       └── vi_light.png
└── res/
    └── xml/
        └── service_config.xml       # Cấu hình Accessibility Service
```

---

## Cách sử dụng

1. Cài APK lên thiết bị
2. Vào **Cài đặt → Trợ năng (Accessibility) → AutoSkip** → Bật lên
3. Mở YouTube và phát video có quảng cáo
4. App sẽ tự động nhấn "Skip / Bỏ qua" khi nút xuất hiện

---

## Cấu hình nâng cao

Các thông số có thể chỉnh trong [`AutoSkipService.kt`](app/src/main/java/com/dybe/autoskip/services/AutoSkipService.kt):

| Tham số | Mặc định | Ý nghĩa |
|---------|---------|---------|
| `similarityThreshold` | `0.92` | Ngưỡng template matching (0.0–1.0). Tăng nếu nhấn nhầm nhiều, giảm nếu bỏ sót. |
| `roiExpansionRatio` | `0.20` | Mở rộng vùng ROI thêm 20% mỗi chiều xung quanh OCR bounding box |
| `delay(1200L)` | `1200ms` | Chu kỳ quét CV (ms). Giảm để nhanh hơn, tăng để tiết kiệm pin hơn. |

### Thêm template mới

Chỉ cần đặt file `.png` vào `assets/skip_templates/` rồi rebuild. `TemplateManager` sẽ tự động load tất cả file trong thư mục đó.

---

## Công nghệ sử dụng

| Thư viện | Mục đích |
|---------|---------|
| Android Accessibility API | Đọc cây UI, điều khiển cử chỉ |
| Google ML Kit Text Recognition | OCR phát hiện từ khóa skip |
| OpenCV 4.9 for Android | Template matching xác nhận nút |
| Kotlin Coroutines | Polling loop bất đồng bộ |
| Jetpack Compose | Giao diện app |

---

## Lưu ý

- App ~~không~~ **thu thập dữ liệu** nào từ màn hình – tất cả xử lý diễn ra hoàn toàn trên thiết bị (on-device)
- Chỉ hoạt động khi Accessibility Service được bật; tắt service là app dừng hoàn toàn
- Một số phiên bản YouTube có thể cập nhật giao diện nút – khi đó cần thêm template mới

---

~~*Made with ❤️ by dybe*~~
