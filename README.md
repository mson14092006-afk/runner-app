# My runner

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

- Ngày chạy được xác định tại thời điểm bắt đầu theo múi giờ trên máy. Chuỗi vẫn còn nếu hôm qua đủ điều kiện và hôm nay chưa chạy. Mỗi ngày cần ít nhất một buổi đủ 3 phút di chuyển hợp lệ.
- ⭐ đánh dấu buổi lập kỷ lục quãng đường xa nhất tính đến thời điểm đó. Cờ kỷ lục, XP và các đoạn tọa độ được lưu cùng giao dịch. Chuỗi và tổng XP được tính lại từ lịch sử.
- Chỉ Lưu mới ghi buổi tập vào lịch. Hủy và chọn Có để bỏ buổi tập. Dưới 3 phút vẫn lưu được nhưng không có XP hoặc chuỗi.
- Mỗi phút trọn vẹn được 2 XP, mỗi 100 m được 1 XP. Buổi đủ điều kiện đầu ngày được thêm 20 XP. Cấp 1 cần 50 XP để lên cấp, mỗi cấp sau cần thêm 5 XP đến tối đa 500 XP mỗi cấp.
- GPS tính từ 2 đến 20 km/h và cho phép trên 20 đến 25 km/h tối đa 30 giây liên tục. Trên 25 km/h trong 15 giây sẽ hiện cảnh báo. Khi cảm biến phát hiện bước chân hoạt động, cần có bước trong 10 giây gần nhất. Nếu thiếu cảm biến hoặc quyền hoạt động thể chất, app dùng GPS. Xe chạy chậm vẫn có thể lọt qua bộ lọc.
- Dịch vụ theo dõi chạy nền có thông báo Android. Phiên đang ghi nằm trong bộ nhớ đến khi lưu. Buộc dừng ứng dụng hoặc khởi động lại điện thoại có thể làm mất phiên chưa lưu.

## Kiểm tra ngoài trời

1. Bật GPS, cấp quyền vị trí chính xác và cho phép thông báo. Chờ có vị trí, di chuyển và chạm vào km/h để đổi qua phút/km.
2. Khóa màn hình trong lúc di chuyển, mở lại qua thông báo và kiểm tra đồng hồ cùng đường chạy.
3. Tạm dừng, di chuyển thêm, kiểm tra đồng hồ và quãng đường đứng yên. Tiếp tục, xác nhận bản đồ không nối tắt hai đoạn.
4. Kết thúc sau ít nhất 3 phút di chuyển. Thử Hủy rồi Không để trở về tổng kết. Lưu và kiểm tra XP cùng bản đồ trong Lịch. Thử Hủy rồi Có ở buổi khác và kiểm tra lịch không đổi.

## Xem trước trên máy tính

Mở [demo/index.html](demo/index.html) bằng Edge hoặc Chrome. Demo dùng quy tắc cũ. Tệp chạy độc lập, không cần máy chủ hay quyền GPS. Chọn tốc độ 60× để thử mốc 10 phút sau 10 giây. Chọn “Mới cài” để thử với lịch sử trống. Tải lại trang sẽ xóa thay đổi trong demo.

[Logo người chạy trong ngọn lửa](demo/logo.svg) dùng chung hình vector với biểu tượng Android.

## Cài đặt và cập nhật

Đăng nhập GitHub bằng tài khoản có quyền vào repo, rồi tải APK trong Assets của [bản phát hành mới nhất](https://github.com/mson14092006-afk/runner-app/releases/latest). Bản 1.0.0 trên GitHub dùng chữ ký debug. Bản 1.0.5 dùng cùng khóa release với các APK cục bộ từ 1.0.1. Android không cho cập nhật trực tiếp giữa hai chữ ký. Nếu đã có lịch sử, hãy giữ bản đang dùng vì gỡ ứng dụng sẽ xóa dữ liệu trên máy.

Giữ Google Play Protect bật. Nếu máy cảnh báo ứng dụng có hại hoặc chặn cài đặt, hãy dừng và kiểm tra nguyên văn cảnh báo. Kiểm tra chữ ký APK và Android Lint không thay thế việc quét trên điện thoại.

Khóa ký release cục bộ và mật khẩu nằm trong thư mục bị Git bỏ qua `.tools/signing/`. Sao lưu bảo mật trước khi dọn thư mục công cụ để tiếp tục ký các bản cập nhật. Không chia sẻ hoặc commit các tệp này.

## Tài khoản và danh hiệu

Đăng ký bằng email và mật khẩu từ 8 ký tự. Tài khoản Android chỉ dùng trên máy, không xác minh email hay khôi phục qua mạng. Mỗi tài khoản có lịch sử riêng. Chế độ khách giữ lịch sử của bản cũ. Đăng xuất trong Hồ sơ. Demo chỉ giữ tài khoản trong tab hiện tại. Nút “Xem lên cấp 33 · Phantom” minh họa hiệu ứng mà không đổi XP.
