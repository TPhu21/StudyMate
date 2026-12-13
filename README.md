# StudyMate

StudyMate là ứng dụng Android ngoại tuyến giúp sinh viên Đại học Công nghiệp Hà Nội (HaUI) quản lý học phần, theo dõi GPA và lập kế hoạch tốt nghiệp. Ứng dụng dùng Java, XML Layout và SQLite, lưu dữ liệu trên thiết bị và có thể sử dụng ngay mà không cần đăng nhập.

## Năm màn hình chính

| Tab | Công dụng |
|---|---|
| Tổng quan | Xem GPA tích lũy, tiến độ tín chỉ, kết quả theo học kỳ và việc sắp đến hạn. |
| Học phần | Quản lý môn học, xem lịch sử các lần học, nhập điểm và nhập dữ liệu XLSX. |
| Mục tiêu | Đặt GPA, xếp loại và tháng tốt nghiệp. Mô phỏng điểm và lập kế hoạch cho các kỳ tiếp theo. |
| Deadline | Tạo công việc học tập, đặt hạn, đặt lời nhắc và theo dõi trạng thái. |
| Cá nhân | Chỉnh sửa hồ sơ, đổi giao diện, tải mẫu và xuất dữ liệu Excel. |

## Điều kiện mục tiêu tốt nghiệp

Vào **Mục tiêu → Đặt mục tiêu** (hoặc **Chỉnh mục tiêu**) → **Điều kiện** để chọn Không hoặc bấm Thêm để đặt tỷ lệ tín chỉ học lại tối đa. Chạm vào tháng tốt nghiệp để chọn tháng và năm. Hồ sơ cần có tổng tín chỉ tốt nghiệp để tính tỷ lệ. Ứng dụng tiếp tục hiển thị ngưỡng tham chiếu 5% với mục tiêu Giỏi/Xuất sắc. Điểm tích lũy tự tính lại từ các lần FINAL, lấy điểm cao nhất theo bộ quy tắc hiện hành.

## Thao tác nhanh

- **Bắt đầu** từ Tổng quan bằng cách thêm học phần đầu tiên. Tên môn và tín chỉ (mặc định 3) đủ để lưu. Mã học phần và tùy chọn GPA có thể chỉnh sau.
- **Nhập điểm** bằng nút bút chì bên phải môn. Chạm tên môn để xem lịch sử. Chọn học kỳ có sẵn hoặc gõ kỳ mới, chọn điểm chữ hoặc nhập hệ 10. Chọn “Chờ điểm” nếu chưa có kết quả. Ứng dụng gợi lại kỳ vừa lưu và cho sửa trước khi xác nhận.
- **Tìm môn** bằng mã hoặc tên có dấu/không dấu. Chạm nhãn trạng thái để lọc. Từ Tổng quan có thể chạm số môn đã đạt, chưa đạt hoặc chưa có điểm để mở đúng danh sách. Từ khóa và bộ lọc vẫn còn khi chuyển tab trong phiên.
- **Deadline** cho phép tạo việc, đặt lời nhắc và lọc theo trạng thái. Tổng quan hiển thị tối đa ba việc sắp đến hạn và có nút **Xem tất cả deadline**.
- **Lên kế hoạch** ngay tại học phần được đề xuất trong Mục tiêu. Nếu cần lập kế hoạch cho môn khác, dùng nút Lập kế hoạch.
- **Hồ sơ** cần họ tên và tổng tín chỉ để theo dõi tiến độ. Ngành, khóa và tổng tín chỉ GPA khác với tín chỉ tốt nghiệp là tùy chọn.

![Các thao tác bắt đầu, lọc học phần và nhập điểm trong bản 1.2](docs/Giao-dien-1.2.png)

## Chạy trong Android Studio

1. Mở thư mục chứa `settings.gradle.kts`, chọn Gradle Wrapper và JDK đi kèm Android Studio. Máy phát triển đã dùng JBR 25.0.3, Gradle 9.6.0, Android Gradle Plugin 9.4.1, SDK 37 và Build Tools 36.0.0. Mã Java biên dịch ở mức 17.
2. Đồng bộ Gradle. Lần đồng bộ đầu trên máy mới cần tải các dependency. Android Studio tự tạo `local.properties` theo vị trí SDK trên máy đó.
3. Chạy module `app` trên Android 7.0 (API 24) trở lên. Có thể thêm học phần ngay. Để theo dõi tiến độ, vào **Cá nhân → Chỉnh sửa hồ sơ**.
4. Để cài trực tiếp trên thiết bị thử nghiệm, dùng APK debug ở `app/build/outputs/apk/debug/app-debug.apk`.

Trên Windows với JDK đã cấu hình, có thể dùng terminal tại thư mục dự án.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

Lệnh thứ hai cần một emulator đã khởi động hoặc thiết bị có USB debugging. Báo cáo nằm trong `app/build/reports/`. Xem kết quả bàn giao ở [KIEM_THU.md](docs/KIEM_THU.md).

## Trình diễn với dữ liệu mẫu

Chép [StudyMate_Demo.xlsx](StudyMate_Demo.xlsx) sang thư mục Tải xuống trên thiết bị. Vào **Học phần → ⋮ → Nhập Excel**, mở tệp, kiểm tra phần xem trước rồi chọn **Nhập toàn bộ**. Trên cơ sở dữ liệu trống, ứng dụng sẽ thêm 5 học phần, 7 lần học và 1 kế hoạch. Nhập lại cùng tệp sẽ bỏ qua cả 13 dòng đã khớp.

| Màn hình | Điều có thể kiểm tra |
|---|---|
| Tổng quan | GPA tích lũy 3,50, đã tích lũy 7 tín chỉ, trong đó 6 tín chỉ tham gia GPA. MA01 chưa đạt. |
| Học phần | IT01 có hai lần F và B. DB01 có hai lần C và A. AND01 đang chờ kết quả. Nhấn vào thẻ để xem lịch sử, nhập kết quả, sửa hoặc xóa. |
| Mục tiêu | Thiết lập GPA, xếp loại và tháng tốt nghiệp. Thử MA01 đạt B để xem GPA dự kiến 3,38. Quay lại Tổng quan vẫn thấy 3,50. |
| Cá nhân | Chỉnh hồ sơ, chọn avatar, đổi màu/chế độ tối, tải mẫu và xuất dữ liệu. |

Trong ví dụ này, học lại MA01 từ F lên B giúp tích lũy thêm hai tín chỉ. GPA tích lũy lại giảm nhẹ vì điểm B thấp hơn trung bình hiện tại và điểm F trước đó chưa nằm trong mẫu số tích lũy. Đây là tình huống minh họa sự khác nhau giữa tiến độ tốt nghiệp và GPA.

## Chức năng

- Quản lý danh mục, tạo học kỳ, tìm kiếm và lọc học phần theo trạng thái hoặc học kỳ. Hiển thị trạng thái từ các kết quả chính thức.
- Nhập điểm chữ hoặc điểm học phần hệ 10 đã tổng hợp. Lưu từng lần học và hoàn tất hoặc hủy lần đang chờ. Xóa học phần có bước xác nhận vì thao tác này xóa cả lịch sử và kế hoạch liên quan.
- Tính GPA học kỳ và tích lũy, tín chỉ đạt, số học phần chưa đạt và tiến độ theo hồ sơ. Biểu đồ thanh dùng chung thang 0–4 cho mọi kỳ.
- Theo dõi mục tiêu, điểm trung bình cần đạt cho phần còn lại, cảnh báo cần cải thiện điểm cũ và ghi chú các điều kiện khác. Mô phỏng nhiều môn, xem thay đổi GPA của từng môn trong kịch bản. Kế hoạch cho phép đặt điểm theo từng kỳ và xem GPA dự kiến sau mỗi kỳ.
- Bốn màu chủ đề, chế độ sáng/tối và ảnh đại diện qua trình chọn tài liệu Android.
- Xuất/nhập XLSX theo mẫu v1. Mỗi lần nhập có bước xem trước, kiểm tra lại khi xác nhận và ghi toàn bộ trong một transaction.

## Excel

[StudyMate_Template_v1.xlsx](StudyMate_Template_v1.xlsx) có bốn trang README, HocPhan, KetQuaHocTap và KeHoach. Dòng đầu của từng trang là phiên bản hoặc tiêu đề chuẩn. Dòng dữ liệu bắt đầu từ dòng 2. Có thể để KeHoach trống. Sửa rồi lưu lại dưới dạng XLSX thông thường.

Khi nhập, StudyMate kiểm tra mã, tín chỉ, loại lần học, thứ tự lịch sử, trạng thái và điểm. Các dòng khớp hoàn toàn được bỏ qua. Xung đột sẽ hủy toàn bộ đợt nhập. Nội dung lỗi chỉ trang, dòng và trường hoặc ô liên quan. Ứng dụng từ chối công thức, macro, workbook sai cấu trúc, trang vượt 10.000 dòng và gói vượt 8 MiB sau giải nén. Tệp xuất chứa danh mục, lịch sử và kế hoạch. Hồ sơ, mục tiêu, ảnh và giao diện lưu riêng trên thiết bị.

## Cấu trúc và phạm vi

Bố cục XML và mã Java được tách theo cách tổ chức của hai bài mẫu. Từ bản 1.7, các hộp thoại của cùng một màn hình được gom chung.

- `app/src/main/res/layout/` chứa bố cục của năm tab (`fragment_home.xml`, `fragment_courses.xml`, `fragment_tasks.xml`, `fragment_goal.xml`, `fragment_profile.xml`). Thẻ GPA nằm ngay trong `fragment_home.xml`. Các biểu mẫu của Học phần và Mục tiêu nằm trong `courses_forms.xml` và `goal_forms.xml`. Mẫu dòng lặp vẫn có tệp riêng để danh sách có thể nạp lại theo dữ liệu.
- `app/src/main/res/menu/navigation.xml` khai báo thanh điều hướng. `app/src/main/res/menu/courses.xml` khai báo menu **⋮ → Nhập Excel**.
- `app/src/main/res/values/` và `res/drawable/` chứa chuỗi, kiểu giao diện, màu và biểu tượng.
- `app/src/main/java/com/example/studymate/` chứa `MainActivity` để điều hướng, `fragment` để gắn dữ liệu và sự kiện vào view, `adapter` để hiển thị danh sách, `entity` để mô tả dữ liệu, `dao` để truy cập SQLite và `utils` để tính GPA, đánh giá mục tiêu và xử lý XLSX.

Khi sửa giao diện, mở tệp XML tương ứng trong Android Studio. Các dòng phụ thuộc dữ liệu được lặp từ mẫu XML, sau đó Java điền nội dung và gắn sự kiện.

Bài 9.1 cung cấp mẫu tạo bảng bằng SQLiteOpenHelper. Bài 9.2 cung cấp cách tổ chức entity, DAO và utils. StudyMate tạo database khi chạy lần đầu. Dữ liệu ví dụ nằm trong tệp demo riêng.

[Xem mô hình dữ liệu, quy chế đã đối chiếu và giới hạn áp dụng](docs/NGHIEP_VU.md).
