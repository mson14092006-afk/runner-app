# Chạy bộ

Ứng dụng Kotlin, Jetpack Compose và Room cho Android 8 trở lên. Không cần đăng nhập. Lịch sử và tọa độ nằm trong cơ sở dữ liệu riêng của ứng dụng. Bản đồ dùng osmdroid với các ô bản đồ OpenStreetMap, cần mạng để tải vùng chưa lưu trong bộ nhớ đệm. Khi tải bản đồ, máy chủ bản đồ nhận yêu cầu theo vùng đang xem.

## Build

Dùng JDK 17, Android SDK Platform 35, Build Tools 34 và Gradle Wrapper. Trong workspace WSL đã chuẩn bị sẵn có thể dùng các lệnh sau.

```sh
export ANDROID_HOME="$PWD/.tools/sdk"
export JAVA_HOME="$PWD/.tools/jdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Bản debug có chữ ký dùng để cài thử. Báo cáo kiểm thử nằm tại `app/build/reports/tests/testDebugUnitTest/index.html`.

## Quy ước

- Ngày chạy được xác định tại thời điểm bắt đầu theo múi giờ trên máy. Chuỗi vẫn còn nếu hôm qua đủ điều kiện và hôm nay chưa chạy. Mỗi ngày cần ít nhất một buổi đủ 10 phút chủ động.
- ⭐ đánh dấu buổi lập kỷ lục quãng đường xa nhất tính đến thời điểm đó. Cờ kỷ lục, XP và các đoạn tọa độ được lưu cùng giao dịch. Chuỗi và tổng XP được tính lại từ lịch sử.
- GPS bỏ qua mẫu cũ, độ chính xác kém hơn 20 m, dịch chuyển quá nhỏ và vận tốc vượt 12 m/s. Sau khi mất tín hiệu hơn 10 giây hoặc tiếp tục chạy, vị trí đầu tiên mở đoạn mới.
- Dịch vụ theo dõi chạy nền có thông báo Android. Phiên đang ghi nằm trong bộ nhớ đến khi kết thúc. Buộc dừng ứng dụng hoặc khởi động lại điện thoại có thể làm mất phiên chưa lưu.

## Kiểm tra ngoài trời

1. Bật GPS, cấp quyền vị trí chính xác và cho phép thông báo. Chờ có vị trí, di chuyển và chạm vào km/h để đổi qua phút/km.
2. Khóa màn hình trong lúc di chuyển, mở lại qua thông báo và kiểm tra đồng hồ cùng đường chạy.
3. Tạm dừng, di chuyển thêm, kiểm tra đồng hồ và quãng đường đứng yên. Tiếp tục, xác nhận bản đồ không nối tắt hai đoạn.
4. Kết thúc sau ít nhất 10 phút chạy chủ động. Đối chiếu XP với phần nguyên của số mét chia 100, cộng 20 cho buổi đủ điều kiện đầu ngày. Mở lại ứng dụng và kiểm tra bản đồ trong Lịch. Chạy buổi thứ hai để kiểm tra thưởng chỉ cộng một lần.
