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
- ⭐ trong Lịch đánh dấu mỗi ngày có ít nhất một buổi đã lưu, kể cả buổi dưới 3 phút. Ngọn lửa phập phồng khi có chuỗi ở Hôm nay và Lịch. Cờ kỷ lục, XP và các đoạn tọa độ được lưu cùng giao dịch. Chuỗi và tổng XP được tính lại từ lịch sử.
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

Mở [demo/index.html](demo/index.html) bằng Edge hoặc Chrome. Demo mở thẳng chế độ khách với thành tích Tuần/Tháng, kỷ lục cá nhân và tiện ích bên cạnh màn hình chạy. Chọn Nhắc chạy để thử lịch và ẩn lộ trình. Lịch trên web không gửi thông báo. Demo giữ quy tắc XP và chuỗi cũ, tự lưu khi bấm Kết thúc. Tệp chạy độc lập, không cần máy chủ hay quyền GPS. Chọn tốc độ 60× để thử mốc 10 phút sau 10 giây. Chọn “Mới cài” để thử với lịch sử trống. Tải lại trang sẽ xóa thay đổi trong demo.

[Logo người chạy trong ngọn lửa](demo/logo.svg) dùng chung hình vector với biểu tượng Android.

## Cài đặt và cập nhật

Đăng nhập GitHub bằng tài khoản có quyền vào repo, rồi tải APK trong Assets của [bản phát hành mới nhất](https://github.com/mson14092006-afk/runner-app/releases/latest). Bản 1.0.0 trên GitHub dùng chữ ký debug. Bản 1.0.9 dùng cùng khóa release với bản 1.0.8. Android không cho cập nhật trực tiếp giữa hai chữ ký. Nếu đã có lịch sử, hãy giữ bản đang dùng vì gỡ ứng dụng sẽ xóa dữ liệu trên máy.

Giữ Google Play Protect bật. Nếu máy cảnh báo ứng dụng có hại hoặc chặn cài đặt, hãy dừng và kiểm tra nguyên văn cảnh báo. Kiểm tra chữ ký APK và Android Lint không thay thế việc quét trên điện thoại.

Khóa ký release cục bộ và mật khẩu nằm trong thư mục bị Git bỏ qua `.tools/signing/`. Sao lưu bảo mật trước khi dọn thư mục công cụ để tiếp tục ký các bản cập nhật. Không chia sẻ hoặc commit các tệp này.

## Tài khoản và danh hiệu

Đăng ký bằng email và mật khẩu từ 8 ký tự. Tài khoản Android chỉ dùng trên máy, không xác minh email hay khôi phục qua mạng. Mỗi tài khoản có lịch sử riêng. Chế độ khách giữ lịch sử của bản cũ. Đăng xuất trong Hồ sơ. Demo chỉ giữ tài khoản trong tab hiện tại. Nút “Xem lên cấp 33 Phantom” minh họa hiệu ứng mà không đổi XP.

## Nhắc chạy, thành tích và tiện ích Android

- Trong **Hôm nay → Nhắc chạy**, bật lịch, chọn giờ địa phương và một hoặc nhiều ngày, rồi nhấn **Lưu**. Để ngừng, tắt công tắc rồi lưu. Mỗi tài khoản, kể cả khách, có lịch riêng. Đăng xuất hủy báo thức đang chờ, đăng nhập lại khôi phục lịch.
- Trên Android 13 trở lên, cho phép thông báo. Trong **Nhắc chạy**, chọn **Xem thử màn hình báo thức** để xem hình người chạy mà không phát âm thanh. Khi báo thức thật reo, chọn **Tôi đã biết** trên màn hình hoặc thông báo để tắt lần này và giữ lịch tiếp theo. Báo thức tự hết sau 5 phút, không tự bật GPS.
- Trên Android 14 trở lên, kiểm tra **Quyền báo thức toàn màn hình**. Android có thể chỉ hiện thông báo nổi khi đang dùng máy. Âm thanh và rung theo kênh Báo thức chạy bộ và cài đặt hệ thống. Trên Android 12 trở lên, nếu thiếu **Quyền báo thức đúng giờ**, báo thức có thể đến trễ. Sau khi thu hồi quyền báo thức chính xác, mở lại ứng dụng để đặt lịch gần đúng.
- Ứng dụng tính lại lịch khi khởi động lại máy, cập nhật ứng dụng, chỉnh đồng hồ hoặc đổi múi giờ.
- **Thành tích** so sánh quãng đường của từng buổi đã lưu, gồm cả buổi dưới 3 phút. Tuần từ thứ Hai đến hết Chủ nhật, tháng theo lịch dương. Ngày là ngày bắt đầu đã lưu của buổi chạy. Kỷ lục cá nhân nằm ở hàng riêng và lấy từ toàn bộ lịch sử tài khoản. Chạm từng thành tích để xem chi tiết và đường chạy nếu có điểm GPS. Quy tắc XP và chuỗi giữ nguyên.
- Trong **Hôm nay**, chọn **Thêm tiện ích vào màn hình chính** và xác nhận. Nếu máy không hỗ trợ ghim trực tiếp, nhấn giữ vùng trống trên màn hình chính, mở **Tiện ích**, tìm **My runner** rồi kéo tiện ích ra ngoài. Chọn kích thước 4 × 3 để dễ đọc. Chạm vào bất kỳ vị trí nào trên tiện ích để mở **Hôm nay**. Nếu đang ghi hoặc tổng kết buổi chạy, app giữ nguyên phiên hiện tại.
- Lịch trên tiện ích hiển thị tuần từ thứ Hai đến Chủ nhật. Viền cam đánh dấu hôm nay. Mỗi ngày có buổi đã lưu được tô xanh và gắn một sao. Lửa nhỏ khi chuỗi đạt 1–3 ngày, lửa lớn từ ngày thứ 4 và ẩn khi chưa có chuỗi. Màn hình chính của máy điều khiển việc phát hoạt ảnh.
- Phần dưới hiển thị thời lượng và giờ bắt đầu buổi gần nhất cùng giờ nhắc tiếp theo. Khi tắt nhắc, thay giờ nhắc bằng số ngày đã chạy trong tuần. Tiện ích không đọc tọa độ hoặc hiển thị lộ trình. Tùy chọn ẩn đường chạy cũ trên Android đã được bỏ. Dữ liệu buổi chạy và bản đồ trong ứng dụng vẫn được giữ nguyên.

## Giao diện Hôm nay và huy hiệu

- Hai ô chuỗi hiển thị chuỗi hiện tại và chuỗi dài nhất của tài khoản đang dùng. Chuỗi dài nhất được tính từ toàn bộ lịch sử đã lưu, chỉ tính ngày có buổi đủ 3 phút, mỗi ngày tính một lần. Đứt chuỗi hiện tại không xóa kỷ lục cũ.
- Thanh chọn Tuần / Tháng chuyển giữa hai kỳ: tổng quãng đường, số buổi, số ngày, thời lượng và buổi có quãng đường dài nhất. Có thể chạm vào buổi tốt nhất hoặc kỷ lục cá nhân để xem chi tiết. Tuần bắt đầu thứ Hai; thống kê bao gồm các buổi đã lưu dưới 3 phút như trước.
- Nút mặt trăng/mặt trời ở đầu Hôm nay đổi sáng/tối và ghi nhớ lựa chọn trên thiết bị, kể cả khi mở lại ứng dụng. Lần đầu dùng theo chế độ hệ thống. Màu nền, chữ, thẻ, lịch, hồ sơ và tổng kết dùng chung bảng màu.
- Huy hiệu từ Phantom trở lên có viền ánh kim và ba sao sáng nhẹ, màu riêng cho từng rank. Chỉ huy hiệu đã mở mới chuyển động. Tắt hoạt ảnh trong cài đặt Android sẽ giữ huy hiệu tĩnh; demo hỗ trợ `prefers-reduced-motion`.
- Demo có cùng bố cục, thanh chuyển Tuần / Tháng và nút giao diện, lưu lựa chọn sáng/tối trong trình duyệt. Demo vẫn dùng quy tắc XP/chuỗi cũ đã mô tả ở trên; thay đổi này không đổi điều kiện XP, cấp hay dữ liệu lịch sử Android.

## Build và release trên GitHub Actions

Workflow `Android build and release` chạy test, Android Lint và build APK khi cập nhật PR hoặc nhánh chính. APK ứng viên và báo cáo nằm trong Artifacts của lượt chạy; APK release chưa ký không cài được, APK debug dùng để thử.

Để phát hành bản cập nhật giữ dữ liệu, cấu hình bốn Actions secrets: `ANDROID_KEYSTORE_BASE64` (base64 của khóa release cũ), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Không đưa khóa hoặc mật khẩu vào repo. Khi bản đã kiểm thử được merge vào `main`, workflow chuẩn bị bản nháp 1.0.10, ký release và kiểm tra chữ ký khớp APK 1.0.9 rồi mới xuất bản kèm SHA256SUMS. Thiếu khóa hoặc chữ ký khác sẽ giữ bản nháp và dừng xuất bản. Có thể chạy lại qua Run workflow trên nhánh main sau khi bổ sung secrets.
