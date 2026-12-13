# Cơ sở dữ liệu và quy tắc học tập

## SQLite v2

| Bảng | Khóa và vai trò |
|---|---|
| regulation | ID phiên bản. Hai cờ cấu hình cách chọn lần học và cách đưa F vào GPA tích lũy. |
| grade_scale | Khóa ghép phiên bản và điểm chữ. Lưu ngưỡng hệ 10 và điểm hệ 4. |
| student_profile | Một hồ sơ với ID 1. Liên kết phiên bản quy chế, lưu tổng tín chỉ tốt nghiệp, tổng tín chỉ GPA và URI ảnh. |
| graduation_goal | Một mục tiêu với ID 1. Lưu GPA, hạng, tháng tốt nghiệp và các điều kiện cần theo dõi. |
| semester | Mã kỳ là khóa chính theo dạng YYYY-1 hoặc YYYY-2. |
| course | Mã học phần là khóa chính không phân biệt hoa/thường. Lưu tên, tín chỉ và cờ tính GPA. |
| course_attempt | Khóa ghép mã học phần và số lần học. Liên kết học kỳ. Chứa loại lần học, trạng thái và điểm chữ. |
| study_plan | Khóa ghép mã học phần và kỳ dự kiến. Mỗi cặp có một điểm mục tiêu. |

Từ bản 1.1, mã học phần trên biểu mẫu là tùy chọn. Khi bỏ trống, DAO tạo khóa riêng gồm dấu ngã và 32 ký tự hex. Màn hình dùng tên môn, còn workbook đưa khóa này vào MaHP để liên kết các trang và nhận diện bản ghi khi nhập lại. Giữ nguyên khóa này nếu chỉnh sửa tệp xuất. Hai môn trùng tên có thể có lịch sử độc lập. Việc đổi hoặc bỏ mã cập nhật các khóa ngoại bằng ON UPDATE CASCADE. Cấu trúc SQLite v1 và các mã học phần hiện có vẫn tương thích.

SQLite bật khóa ngoại khi mở kết nối. Đổi mã học phần sẽ cập nhật các tham chiếu. Xóa học phần sẽ xóa các lần học và kế hoạch liên quan. Khi đã có lịch sử hoặc kế hoạch, ứng dụng yêu cầu giữ nguyên loại thang điểm của học phần. Từ bản 1.3, SQLite v2 thêm cột personal_limit vào graduation_goal bằng ALTER TABLE. Mục tiêu cũ giữ ghi chú và mặc định tắt ngưỡng cá nhân. Lịch sử các lần nhập Excel chưa được lưu thành bảng riêng.

## Nguồn và phạm vi áp dụng

Bộ quy tắc tham chiếu dùng Quyết định **744/QĐ-ĐHCN ngày 19/08/2021**, với nội dung Điều 9 và Điều 10 được sửa đổi tại **666/QĐ-ĐHCN ngày 01/06/2023**. Một quyết định ban hành chương trình chính quy khóa 2021–2025 viện dẫn 744. Điều này xác nhận một trường hợp sử dụng, chưa xác lập phạm vi cho tất cả các ngành và khóa sau đó. Ứng dụng cung cấp một phiên bản tham chiếu và hiển thị phiên bản trong hồ sơ. Sinh viên cần đối chiếu quy chế áp dụng cho khóa của mình. [Quyết định 666 của HaUI](https://fee.haui.edu.vn/media/30/uffile-upload-no-title30992.pdf) · [Quyết định chương trình khóa 2021–2025](https://fme.haui.edu.vn/media/29/uffile-upload-no-title29852.pdf)

Đối với học phần phân mức, làm tròn điểm tổng kết hệ 10 đến một chữ số thập phân. Các ngưỡng chuyển sang D, D+, C, C+, B, B+ và A lần lượt là 4,0, 4,7, 5,5, 6,2, 7,0, 7,7 và 8,5. Thang hệ 4 tương ứng là 1,0 đến 4,0 với bước 0,5. F có giá trị 0. Học phần chỉ xét đạt dùng P từ 5,0. StudyMate nhận điểm học phần đã tổng hợp, sau khi trường đã xử lý điểm thành phần hoặc điểm liệt. [Điều 9 và 10 sau sửa đổi](https://fee.haui.edu.vn/media/30/uffile-upload-no-title30992.pdf)

## GPA và lịch sử

1. Chỉ lấy lần có trạng thái FINAL. PENDING và CANCELLED vẫn xuất hiện trong lịch sử.
2. Khi xét một kỳ, chỉ xét lần học thuộc kỳ đó. Khi xét tích lũy, xét toàn bộ các kỳ. Với phiên bản 666, chọn điểm cao nhất trong phạm vi đang xét.
3. GPA bằng tổng của từng tích **điểm hệ 4 × tín chỉ**, chia cho tổng tín chỉ tham gia. GPA học kỳ có tính F của môn tính GPA. GPA tích lũy xét các học phần đã đạt. Điểm P chỉ đóng góp tín chỉ tốt nghiệp. Một học phần đóng góp tối đa một lần trong mỗi phép tính.
4. Trước khi có điểm chính thức đủ điều kiện tính, màn hình hiển thị dấu gạch. GPA hiển thị làm tròn hai chữ số. Phép dự báo dùng tổng điểm có trọng số trước khi làm tròn.
5. FIRST là lần đầu có thể ghi nhận kết quả. Sau lần bị hủy và khi vẫn chưa có kết quả FINAL, lần đăng ký mới vẫn thuộc FIRST. RETAKE dùng sau kết quả chưa đạt, IMPROVEMENT dùng khi đã đạt. Hoàn tất PENDING cập nhật đúng lần đang chờ. Các lần FINAL cũ được giữ lại.

## Mục tiêu và dự báo

Mục tiêu phân tích bằng giá trị lớn hơn giữa GPA sinh viên nhập và ngưỡng xếp loại mong muốn. Các ngưỡng Trung bình, Khá, Giỏi, Xuất sắc lần lượt là 2,00, 2,50, 3,20 và 3,60. [Điều 10, Quyết định 666](https://fee.haui.edu.vn/media/30/uffile-upload-no-title30992.pdf)

Gọi T là tổng tín chỉ tính GPA của chương trình, C là số tín chỉ đã nằm trong GPA tích lũy và S là tổng điểm có trọng số. Khi còn tín chỉ, GPA trung bình yêu cầu là **(mục tiêu × T − S) / (T − C)**. Kết quả lớn hơn 4 nghĩa là chỉ học phần còn lại sẽ không đạt mục tiêu với điểm hiện tại. Khi hết tín chỉ, ứng dụng so sánh trực tiếp tổng điểm cần có với S. Lập kế hoạch nhiều kỳ sẽ tính lại phần còn thiếu sau từng kỳ có kế hoạch.

Ứng dụng ưu tiên môn trượt, sau đó sắp môn cải thiện theo tín chỉ và khoảng tăng điểm. GPA mô phỏng được tính trên bộ thay thế trong bộ nhớ. Mức đóng góp của một môn là chênh lệch giữa kịch bản đầy đủ và kịch bản bỏ riêng môn ấy. Với môn mới, mẫu số cũng thay đổi nên các chênh lệch này có thể không cộng thành tổng chênh lệch.

Khi mục tiêu thuộc Giỏi hoặc Xuất sắc, phần mềm cảnh báo nếu số tín chỉ của các môn có lần học lại vượt 5% tổng tín chỉ chương trình. Khung quy định còn nêu điều kiện kỷ luật từ mức cảnh cáo. Người dùng theo dõi kỷ luật, ngoại ngữ và các yêu cầu chương trình qua ghi chú. Việc xét công nhận do nhà trường thực hiện. [Thông tư 08/2021, Điều 14](https://www.haui.edu.vn/media/2/ufi2516.pdf#page=15) · [Quyết định 666, sửa đổi Điều 13](https://fee.haui.edu.vn/media/30/uffile-upload-no-title30992.pdf)

## Giả định và giới hạn

- Nhập các học phần thuộc khối lượng chương trình cần xét. Sinh viên tự lựa chọn đúng tập môn tự chọn khi đã học vượt yêu cầu của nhóm. Bản này chưa tự tối ưu nhóm tự chọn, xử lý R miễn học hoặc ngoại ngữ tăng cường.
- Kết quả kỳ phụ được nhập theo mã kỳ chính liền trước để tổng hợp. Mã kỳ phụ riêng và điểm đặc biệt I/X chưa được mô hình hóa, có thể để PENDING trong thời gian chờ điểm.
- Với môn chỉ đánh giá đạt/chưa đạt, bản demo coi kết quả chưa đến ngưỡng P là chưa đạt. Tệp chỉ nhận P hoặc F cho các môn này. Cần kiểm tra cách thể hiện các trường hợp đặc biệt trên bảng điểm thực tế.
- Trong form mục tiêu, mục **Điều kiện** cho phép theo dõi thêm giới hạn cá nhân 10%. Ngưỡng tham chiếu 5% vẫn hiển thị với mục tiêu GPA từ 3,20 hoặc xếp loại Giỏi/Xuất sắc. Mẫu số là tổng tín chỉ tốt nghiệp trong hồ sơ. RETAKE đang chờ hoặc đã có kết quả được tính một lần cho mỗi môn. IMPROVEMENT và lần đã hủy không đóng góp vào tử số. So sánh trước làm tròn, chỉ cảnh báo khi vượt ngưỡng.
- Cảnh báo 5% dựa trên lịch sử người dùng đã nhập, mỗi môn tính một lần. Dữ liệu kỷ luật, chuẩn đầu ra và chính sách riêng từng khóa cần sinh viên xác minh.
- Template chỉ phục vụ trao đổi dữ liệu StudyMate v1. Hồ sơ, ảnh và cài đặt không đi theo tệp. Bản này không đọc bảng điểm HaUI có bố cục tự do.
