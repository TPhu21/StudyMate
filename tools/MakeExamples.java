import com.example.studymate.utils.ExcelUtils;
import java.io.*;

public class MakeExamples {
  public static void main(String[] args) throws Exception {
    ExcelUtils.Book b = new ExcelUtils.Book();
    ExcelUtils.write(new FileOutputStream("StudyMate_Template_v1.xlsx"), b);
    String[][] courses = {
      {"IT01", "Lập trình Java", "3", "YES"},
      {"DB01", "Cơ sở dữ liệu", "3", "YES"},
      {"MA01", "Toán rời rạc", "2", "YES"},
      {"PE01", "Giáo dục thể chất", "1", "NO"},
      {"AND01", "Phát triển ứng dụng Android", "3", "YES"}
    };
    for (String[] c : courses) b.get("HocPhan").add(c);
    String[][] attempts = {
      {"IT01", "2025-1", "1", "FIRST", "F", "FINAL"},
      {"IT01", "2025-2", "2", "RETAKE", "B", "FINAL"},
      {"DB01", "2025-1", "1", "FIRST", "C", "FINAL"},
      {"DB01", "2025-2", "2", "IMPROVEMENT", "A", "FINAL"},
      {"MA01", "2025-2", "1", "FIRST", "F", "FINAL"},
      {"PE01", "2025-1", "1", "FIRST", "P", "FINAL"},
      {"AND01", "2026-1", "1", "FIRST", "", "PENDING"}
    };
    for (String[] a : attempts) b.get("KetQuaHocTap").add(a);
    b.get("KeHoach").add(new String[] {"MA01", "2026-1", "B"});
    ExcelUtils.write(new FileOutputStream("StudyMate_Demo.xlsx"), b);
  }
}
