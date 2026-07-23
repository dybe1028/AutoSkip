# Phân tích và Khắc phục lỗi không tự động nhấn "Bỏ qua" trên YouTube

Người dùng báo cáo rằng ứng dụng không tự động nhấn nút "Bỏ qua" (Skip) khi có quảng cáo trên YouTube mặc dù đã cấp quyền và bật dịch vụ. Qua phân tích mã nguồn, tôi nhận thấy một số điểm nghẽn trong logic nhận diện và xử lý sự kiện Accessibility.

## User Review Required

> [!IMPORTANT]
> Việc mở rộng logic nhận diện có thể khiến ứng dụng nhấn nhầm vào các nút khác nếu chúng có chứa các từ khóa như "Close" hoặc "Skip" trong ngữ cảnh khác. Tuy nhiên, rủi ro này thấp đối với các ứng dụng video.

## Proposed Changes

### 1. Cấu hình Dịch vụ Accessibility
#### [MODIFY] [service_config.xml](file:///C:/Users/Windows/AndroidStudioProjects/AutoSkip/app/src/main/res/xml/service_config.xml)
- Thêm `typeWindowStateChanged` vào danh sách các sự kiện lắng nghe. Điều này giúp ứng dụng phản ứng ngay khi quảng cáo vừa xuất hiện dưới dạng một cửa sổ mới hoặc trạng thái thay đổi.

### 2. Cải tiến Logic Nhận diện và Tương tác
#### [MODIFY] [AutoSkipService.kt](file:///C:/Users/Windows/AndroidStudioProjects/AutoSkip/app/src/main/java/com/dybe/autoskip/services/AutoSkipService.kt)
- **Kiểm tra Content Description:** Ngoài `text`, sẽ kiểm tra thêm `contentDescription` vì nhiều nút quảng cáo hiện đại không để văn bản thô.
- **Xử lý Click gián tiếp:** Nếu tìm thấy Node chứa từ khóa nhưng Node đó không cho phép click (`isClickable == false`), dịch vụ sẽ duyệt ngược lên các Node cha để tìm Node gần nhất có thể click được.
- **Bổ sung Log:** Thêm log để theo dõi việc nhận diện Node, giúp debug dễ dàng hơn nếu vẫn không hoạt động.

## Verification Plan

### Automated Tests
- Hiện tại dự án chưa có Robolectric hoặc UI Automator test cho Accessibility. Tôi sẽ thực hiện kiểm tra thủ công bằng cách quan sát log.

### Manual Verification
- Người dùng cần:
  1. Cập nhật ứng dụng.
  2. Mở YouTube và đợi quảng cáo.
  3. Kiểm tra xem đường viền (Border) có nhấp nháy không (xác nhận dịch vụ đang chạy).
  4. Quan sát xem nút "Bỏ qua" có được nhấn tự động không.
