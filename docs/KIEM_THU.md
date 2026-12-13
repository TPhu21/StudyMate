# Biên bản kiểm thử StudyMate

## Bản 1.3 · điều kiện mục tiêu

Đã build APK debug. 11/11 kiểm thử JVM đạt, gồm các tình huống bằng ngưỡng và vượt ngưỡng 5%/10%, học lại nhiều lần và loại trừ học cải thiện, lần đã hủy. Lint có 0 lỗi, 3 cảnh báo. Sau khi khởi động lạnh Pixel 10 Pro AVD, 7/7 ca SQLite và 3/3 ca giao diện đạt. Kiểm thử migration tạo bảng mục tiêu v1 có dữ liệu, nâng lên v2, đối chiếu ghi chú, bật giới hạn cá nhân rồi mở lại để xác nhận lưu thành công.

SHA-256 APK 1.3: `9403C80EC36CBEA0B267470E6E34D1A58B4FEDB71BCE77558A29977D1A35632C`.

## Bản 1.2 · luồng thao tác

Đã build APK, cài cập nhật giữ dữ liệu trên Pixel 10 Pro và chạy 10/10 kiểm thử JVM, 9/9 kiểm thử Android (3 UI, 6 lưu trữ). Lint có 0 lỗi, 3 cảnh báo. Ca Espresso mới tìm tên môn không dấu, chuyển sang Cá nhân rồi quay về, mở trình nhập điểm ngay trên thẻ, nhập 8.5 và xác nhận SQLite lưu A. Sau khi môn rời nhóm chưa có điểm, đã thử xóa điều kiện tìm/lọc. Trên bản demo riêng đã mở trình chọn Excel trực tiếp từ Tổng quan, nhập workbook, kiểm tra GPA 3,50, mở đúng danh sách chưa đạt và nhập điểm từ biểu tượng bút chì.

SHA-256 APK 1.2: `44E4DB1F2473EB7BBA6E6AFA3E8AFB4684A8E6849C4AC691539DECE140076905`.

## Bản 1.1 · cập nhật giao diện và mã học phần tùy chọn

Build APK debug và test APK thành công. 10 kiểm thử JVM đạt. Đã cài cập nhật bằng ADB và chạy AndroidJUnitRunner trực tiếp trên Pixel 10 Pro: 8/8 đạt (2 ca giao diện, 6 ca lưu trữ). Lint ghi nhận 0 lỗi, 3 cảnh báo. Đã kiểm tra trạng thái ban đầu của biểu mẫu, mở tùy chọn mã/GPA, tạo hai môn cùng tên không có mã, bổ sung rồi bỏ mã khi đã có lịch sử và kế hoạch, xuất rồi nhập lại cả hai môn. Đã nhập dữ liệu demo vào một bản cài riêng để chụp ba màn hình.

SHA-256 APK 1.1: `4B23D225F4B5431281086669EBE747EDCB29B6E5FBEB5DF9DF63F760F7A7F565`.

## Lưu trữ kết quả bản 1.0

Ngày kiểm tra 01/12/2026. Build trên Windows với Android Studio JBR 25.0.3, Gradle Wrapper 9.6.0, AGP 9.4.1, compile SDK 37, target SDK 35 và min SDK 24. Thiết bị kiểm thử là Pixel 10 Pro AVD chạy Android 17.

| Kiểm tra | Kết quả thực tế |
|---|---|
| assembleDebug | Thành công. APK debug đã cài bằng ADB và khởi động lạnh thành công trên Pixel. |
| testDebugUnitTest | 10/10 đạt. AcademicTest có 7 ca và WorkbookTest có 3 ca. |
| connectedDebugAndroidTest | 6/6 đạt, gồm 5 ca SQLite/XLSX và 1 ca Espresso đi qua bốn tab, đổi màu, chuyển chế độ tối và đối chiếu cấu hình sau khi Activity được tạo lại. |
| lintDebug | 0 lỗi, 3 cảnh báo về target SDK, phiên bản AGP mới hơn và khai báo sao lưu trên Android 12+. |
| Hai tệp XLSX bàn giao | Đã đọc bằng bộ xử lý của ứng dụng và mở độc lập bằng openpyxl. Mẫu có đúng bốn trang. Tệp demo có 5 học phần, 7 lần học và 1 kế hoạch. |

## Các tình huống đã chạy

- Dữ liệu trống, PENDING, điểm không hợp lệ, làm tròn hệ 10 và điểm P của môn ngoài GPA.
- F ở học kỳ đầu, học lại đạt B. C cải thiện lên A rồi có kết quả thấp hơn. Kiểm tra mẫu số GPA, điểm kỳ và số tín chỉ duy nhất.
- GPA trọng số với các môn khác số tín chỉ. Phân tích ngưỡng khả thi, không khả thi và tình huống không còn tín chỉ. Mô phỏng không ghi điểm vào lịch sử.
- Tạo, đổi mã, sửa tín chỉ, xóa học phần. Xác nhận lịch sử đi theo mã mới, hoàn tất lần PENDING và xóa bản ghi con khi xóa môn.
- Nhập nhiều lần học, xem trước và hủy ghi, nhập lặp, phát hiện xung đột, sai số lần học và sai tiêu đề. Đặt điểm mục tiêu sai ở trang cuối để kiểm tra rollback cả học phần và kết quả đã xử lý trước đó.
- Xuất database thành XLSX, đọc lại, kiểm tra trùng khớp, xóa dữ liệu kiểm thử và nhập lại. Từ chối workbook có ô công thức hoặc kiểu workbook có macro.
- Đóng kết nối SQLite, mở lại và kiểm tra hồ sơ, URI avatar, mục tiêu, hai lần học cùng GPA. Các kiểm thử lưu trữ dùng tên database riêng.
- Đối chiếu tệp demo với GPA tích lũy 3,50, GPA hai kỳ 1,00 và 2,625 trước làm tròn, 7 tín chỉ tốt nghiệp và 6 tín chỉ GPA.

## Kiểm tra trực tiếp qua giao diện Android

Cài APK bằng ADB, đặt tệp demo vào Downloads của máy ảo và mở **Cá nhân → Nhập Excel**. Đã chọn tệp trong DocumentsUI, xác nhận bản xem trước và mở Tổng quan. Ứng dụng hiển thị 3,50/4, 7 tín chỉ tích lũy, 6 tín chỉ GPA và 1 môn chưa đạt. Sau khi buộc dừng tiến trình rồi khởi động lạnh, kết quả vẫn đúng. Hai thanh GPA học kỳ hiển thị 1,00 và 2,63.

Tiếp tục chọn **Xuất Excel**, lưu bằng trình chọn tệp của Android rồi nhập chính tệp vừa xuất. Bản xem trước báo 0 dòng mới và 13 dòng trùng khớp. Đã xác nhận và nhận thông báo nhập thành công.

## Thử nghiệm phương án XLSX

Đã thêm riêng `org.apache.poi:poi-ooxml:5.4.1` vào cấu hình kiểm thử Android để thử tạo, ghi rồi đọc XSSFWorkbook. D8 thất bại tại bước dex thư viện POI vì CleanerUtil dùng MethodHandle.invoke với yêu cầu API 26. Phép thử POI dừng trước khi cài được test APK lên thiết bị. Kết luận này chỉ áp dụng cho cấu hình đã thử.

Bản bàn giao giữ API 24 và dùng ZIP/XML cho phạm vi StudyMate v1. Test SQLite/XLSX trên Pixel thực hiện ghi, đọc và nhập lại bằng đúng mã nguồn này. Giao diện dùng Storage Access Framework để chọn tệp. Đọc/ghi Excel và transaction nhập chạy trên executor riêng.

## Đối chiếu lại

Mở báo cáo JVM tại `app/build/reports/tests/testDebugUnitTest/index.html`, báo cáo thiết bị tại `app/build/reports/androidTests/connected/debug/index.html` và lint tại `app/build/reports/lint-results-debug.html`. Các báo cáo được tạo lại khi chạy Gradle.

SHA-256 của APK đã kiểm tra là `96779A0CC504EA6C011CCFD79AE502E45F4C50096AB7448DF3A34009E6B8274C`. APK debug dùng chữ ký phát triển trên máy build. Chưa kiểm thử trên điện thoại vật lý hoặc thiết bị chạy đúng API tối thiểu 24.
