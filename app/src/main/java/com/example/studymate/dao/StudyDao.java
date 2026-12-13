package com.example.studymate.dao;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.studymate.entity.*;
import com.example.studymate.utils.*;
import java.util.*;

public class StudyDao {
  private final DatabaseUtils helper;

  public StudyDao(Context context) {
    helper = new DatabaseUtils(context.getApplicationContext());
  }

  public void close() {
    helper.close();
  }

  private SQLiteDatabase db() {
    return helper.getWritableDatabase();
  }

  public List<String[]> rows(String sql, String... args) {
    List<String[]> result = new ArrayList<>();
    try (Cursor c = db().rawQuery(sql, args)) {
      while (c.moveToNext()) {
        String[] row = new String[c.getColumnCount()];
        for (int i = 0; i < row.length; i++) row[i] = c.getString(i);
        result.add(row);
      }
    }
    return result;
  }

  public String[] one(String query, String... args) {
    List<String[]> result = rows(query, args);
    return result.isEmpty() ? null : result.get(0);
  }

  public GpaUtils rules() {
    String[] r =
        one(
            "SELECT id,highest,include_failed FROM regulation WHERE id=COALESCE((SELECT"
                + " regulation_id FROM student_profile),'HaUI 744 sửa đổi')");
    GpaUtils rules = new GpaUtils(r[1].equals("1"), r[2].equals("1"));
    for (String[] g :
        rows("SELECT letter,minimum,points FROM grade_scale WHERE regulation_id=?", r[0]))
      rules.addGrade(g[0], Double.parseDouble(g[1]), Double.parseDouble(g[2]));
    return rules;
  }

  public StudentProfile profile() {
    String[] r =
        one("SELECT name,major,cohort,total,counted,regulation_id,avatar FROM student_profile");
    return r == null ? null : new StudentProfile(r[0], r[1], r[2], r[3], r[4], r[5], r[6]);
  }

  public GraduationGoal goal() {
    String[] r = one("SELECT target,rank,deadline,conditions,limit_percent FROM graduation_goal");
    return r == null ? null : new GraduationGoal(r[0], r[1], r[2], r[3], Integer.parseInt(r[4]));
  }

  public List<Semester> semesters() {
    List<Semester> terms = new ArrayList<>();
    for (String[] r : rows("SELECT code FROM semester ORDER BY code"))
      terms.add(new Semester(r[0]));
    return terms;
  }

  public List<String> semesterCodesNewestFirst() {
    List<String> codes = new ArrayList<>();
    for (String[] row : rows("SELECT code FROM semester ORDER BY code DESC")) {
      codes.add(row[0]);
    }
    return codes;
  }

  public List<StudyPlan> plans() {
    List<StudyPlan> plans = new ArrayList<>();
    for (String[] r : rows("SELECT course,term,grade FROM study_plan ORDER BY term,course"))
      plans.add(new StudyPlan(r[0], r[1], r[2]));
    return plans;
  }

  public List<Course> courses() {
    Map<String, Course> result = new LinkedHashMap<>();
    for (String[] r : rows("SELECT * FROM course ORDER BY name,code"))
      result.put(r[0], new Course(r[0], r[1], Integer.parseInt(r[2]), r[3].equals("YES")));
    for (String[] r : rows("SELECT * FROM course_attempt ORDER BY course,number")) {
      Course course = result.get(r[0]);
      if (course != null)
        course.attempts.add(new CourseAttempt(r[1], Integer.parseInt(r[2]), r[3], r[4], r[5]));
    }
    return new ArrayList<>(result.values());
  }

  public void profile(String[] r) {
    require(!r[0].isEmpty(), "Điền họ tên");
    int total = positive(r[3], "Tổng tín chỉ"),
        counted = r[4].isEmpty() ? total : positive(r[4], "Tín chỉ GPA");
    require(counted <= total, "Tín chỉ GPA vượt tổng tín chỉ");
    db().execSQL(
            "INSERT OR REPLACE INTO student_profile VALUES(1,?,?,?,?,?,'HaUI 744 sửa"
                + " đổi',COALESCE((SELECT avatar FROM student_profile WHERE id=1),''))",
            new Object[] {r[0], r[1], r[2], total, counted});
  }

  public void avatar(String uri) {
    db().execSQL("UPDATE student_profile SET avatar=? WHERE id=1", new Object[] {uri});
  }

  public void goal(String[] r) {
    goal(r, false);
  }

  public void goal(String[] r, boolean personalLimit) {
    goal(r, personalLimit ? 10 : 0);
  }

  public void goal(String[] r, int percent) {
    require(percent >= 0 && percent <= 100, "Giới hạn từ 1 đến 100%");
    double target = Double.parseDouble(r[0].replace(',', '.'));
    require(target >= 2 && target <= 4, "GPA mục tiêu từ 2 đến 4");
    require(r[2].matches("[0-9]{4}-(0[1-9]|1[0-2])"), "Thời gian dự kiến dạng YYYY-MM");
    db().execSQL(
            "INSERT OR REPLACE INTO"
                + " graduation_goal(id,target,rank,deadline,conditions,personal_limit,limit_percent)"
                + " VALUES(1,?,?,?,?,?,?)",
            new Object[] {target, r[1], r[2], r[3], percent > 0 ? 1 : 0, percent});
  }

  public List<Integer> retakeLimits() {
    List<Integer> limits = new ArrayList<>();
    for (String[] row : rows("SELECT percent FROM limit_choice ORDER BY percent")) {
      limits.add(Integer.parseInt(row[0]));
    }
    return limits;
  }

  public void addLimit(int percent) {
    require(percent > 0 && percent <= 100, "Nhập số nguyên từ 1 đến 100");
    db().execSQL("INSERT OR IGNORE INTO limit_choice VALUES(?)", new Object[] {percent});
  }

  public List<String[]> tasks() {
    return rows("SELECT * FROM task ORDER BY done,due,id");
  }

  public List<String[]> upcomingTasks(long now) {
    return rows(
        "SELECT title,due FROM task WHERE done=0 AND due>=? ORDER BY due,id LIMIT 3",
        Long.toString(now));
  }

  public List<String[]> reminderTasks(long now) {
    return rows("SELECT * FROM task WHERE done=0 AND lead>=0 AND due>?", Long.toString(now));
  }

  public String[] task(long id) {
    return one("SELECT * FROM task WHERE id=?", Long.toString(id));
  }

  public String[] pendingReminder(int id) {
    return one("SELECT * FROM task WHERE id=? AND done=0 AND lead>=0", Integer.toString(id));
  }

  public long saveTask(long id, String title, long due, int lead) {
    require(!title.trim().isEmpty(), "Điền tên việc học");
    ContentValues v = new ContentValues();
    v.put("title", title.trim());
    v.put("due", due);
    v.put("lead", lead);
    if (id == 0) return db().insertOrThrow("task", null, v);
    db().update("task", v, "id=?", new String[] {Long.toString(id)});
    return id;
  }

  public void taskDone(String id, boolean done) {
    db().execSQL("UPDATE task SET done=? WHERE id=?", new Object[] {done ? 1 : 0, id});
  }

  public void deleteTask(String id) {
    db().delete("task", "id=?", new String[] {id});
  }

  public void deleteCourse(String code) {
    db().delete("course", "code=?", new String[] {code});
  }

  public String saveCourse(
      String old, String name, String credits, String visibleCode, boolean counted) {
    String key = visibleCode.trim();
    if (key.isEmpty()) {
      key = Course.isInternalKey(old) ? old : "~" + UUID.randomUUID().toString().replace("-", "");
    } else {
      require(
          key.matches("[A-Za-z0-9_.-]{1,40}"),
          "Mã học phần gồm tối đa 40 chữ, số, dấu chấm, gạch dưới hoặc gạch ngang");
    }
    try {
      editCourse(old, new String[] {key, name.trim(), credits.trim(), counted ? "YES" : "NO"});
    } catch (android.database.sqlite.SQLiteConstraintException e) {
      throw new IllegalArgumentException("Mã học phần đã được sử dụng", e);
    }
    return key;
  }

  public void editCourse(String old, String[] r) {
    validateCourse(r);
    String[] existing = one("SELECT counted FROM course WHERE code=?", old);
    if (existing != null && !existing[0].equals(r[3]))
      require(
          one(
                  "SELECT course FROM course_attempt WHERE course=? UNION SELECT course FROM"
                      + " study_plan WHERE course=?",
                  old,
                  old)
              == null,
          "Đã có lịch sử hoặc kế hoạch dùng thang điểm cũ");
    ContentValues values = new ContentValues();
    values.put("code", r[0]);
    values.put("name", r[1]);
    values.put("credits", Integer.parseInt(r[2]));
    values.put("counted", r[3]);
    if (old.isEmpty()) db().insertOrThrow("course", null, values);
    else db().update("course", values, "code=?", new String[] {old});
  }

  static void require(boolean ok, String message) {
    if (!ok) throw new IllegalArgumentException(message);
  }

  static int positive(String value, String column) {
    try {
      int n = Integer.parseInt(value);
      if (n > 0) return n;
    } catch (NumberFormatException ignored) {
    }
    throw new IllegalArgumentException(column + " cần số nguyên dương");
  }

  static void validateCourse(String[] r) {
    require(
        Course.isInternalKey(r[0]) || r[0].matches("[A-Za-z0-9_.-]{1,40}"), "MaHP không hợp lệ");
    require(!r[1].trim().isEmpty(), "TenHP bị trống");
    positive(r[2], "SoTinChi");
    require(Arrays.asList("YES", "NO").contains(r[3]), "TinhGPA cần YES/NO");
  }

  public void term(String term) {
    require(term.matches("[0-9]{4}-[12]"), "Học kỳ dạng YYYY-1 hoặc YYYY-2");
    db().execSQL("INSERT OR IGNORE INTO semester VALUES(?)", new Object[] {term});
  }

  private static final String[] TABLE = {"", "course", "course_attempt", "study_plan"};

  public ExcelUtils.Book exportBook() {
    ExcelUtils.Book b = new ExcelUtils.Book();
    SQLiteDatabase d = db();
    d.beginTransaction();
    try {
      for (int i = 1; i < 4; i++)
        b.get(ExcelUtils.NAMES[i])
            .addAll(rows("SELECT * FROM " + TABLE[i] + " ORDER BY 1," + (i == 2 ? "3" : "2")));
      d.setTransactionSuccessful();
      return b;
    } finally {
      d.endTransaction();
    }
  }

  public static class Report {
    public int added, skipped;
    public String sample = "";

    public String toString() {
      return added + " dòng mới · " + skipped + " dòng trùng khớp" + sample;
    }
  }

  // Preview runs exactly the same checks as commit and deliberately rolls back.
  public Report merge(ExcelUtils.Book b, boolean commit) {
    Report report = new Report();
    SQLiteDatabase d = db();
    d.beginTransaction();
    try {
      for (int i = 1; i <= 3; i++) {
        String sheet = ExcelUtils.NAMES[i];
        List<String[]> data = b.get(sheet);
        List<Integer> order = new ArrayList<>();
        for (int line = 1; line < data.size(); line++) order.add(line);
        if (i == 2)
          order.sort(
              Comparator.comparing(
                      (Integer line) -> data.get(line).length == 6 ? data.get(line)[0] : "")
                  .thenComparingInt(
                      line -> {
                        String[] row = data.get(line);
                        if (row.length < 3) return 0;
                        try {
                          return Integer.parseInt(row[2]);
                        } catch (NumberFormatException e) {
                          return 0;
                        }
                      }));
        for (int line : order) {
          String[] r = data.get(line);
          if (Arrays.stream(r).allMatch(String::isEmpty)) continue;
          try {
            String[] old;
            if (i == 1) {
              validateCourse(r);
              old = one("SELECT * FROM course WHERE code=?", r[0]);
            } else if (i == 2) {
              positive(r[2], "LanHoc");
              old = one("SELECT * FROM course_attempt WHERE course=? AND number=?", r[0], r[2]);
            } else old = one("SELECT * FROM study_plan WHERE course=? AND term=?", r[0], r[1]);
            if (old != null) {
              for (int col = 0; col < r.length; col++)
                require(
                    old[col].equals(r[col]),
                    ExcelUtils.HEADERS[i][col] + " xung đột với bản ghi đã có");
              report.skipped++;
              continue;
            }
            if (i == 1) editCourse("", r);
            else {
              String[] c = one("SELECT counted,code FROM course WHERE code=?", r[0]);
              require(c != null, "MaHP chưa khai báo");
              require(r[0].equals(c[1]), "MaHP khác chữ hoa/thường trong danh mục");
              boolean counted = c[0].equals("YES");
              term(r[1]);
              if (i == 2) {
                validateAttempt(r, counted);
                d.execSQL("INSERT INTO course_attempt VALUES(?,?,?,?,?,?)", r);
              } else {
                validGrade(r[2], counted);
                require(!r[2].equals("F"), "DiemMucTieu phải đạt");
                d.execSQL("INSERT INTO study_plan VALUES(?,?,?)", r);
              }
            }
            report.added++;
            if (report.added <= 8)
              report.sample += "\n" + sheet + " · " + android.text.TextUtils.join("  ", r);
          } catch (RuntimeException e) {
            throw new IllegalArgumentException(
                sheet + " · dòng " + (line + 1) + " · " + e.getMessage(), e);
          }
        }
      }
      if (commit) d.setTransactionSuccessful();
      return report;
    } finally {
      d.endTransaction();
    }
  }

  static void validGrade(String grade, boolean counted) {
    require(
        counted
            ? Arrays.asList(GpaUtils.LETTERS).contains(grade)
            : Arrays.asList("P", "F").contains(grade),
        "Điểm chữ không hợp lệ cho học phần");
  }

  private void validateAttempt(String[] r, boolean counted) {
    String[] prev =
        one(
            "SELECT number,term,status FROM course_attempt WHERE course=? ORDER BY number DESC"
                + " LIMIT 1",
            r[0]);
    int next = prev == null ? 1 : Integer.parseInt(prev[0]) + 1;
    require(positive(r[2], "LanHoc") == next, "LanHoc phải là " + next);
    require(prev == null || prev[1].compareTo(r[1]) <= 0, "HocKy trước lần học cũ");
    require(prev == null || !prev[2].equals("PENDING"), "TrangThai lần trước đang chờ");
    boolean passed =
        one("SELECT 1 FROM course_attempt WHERE course=? AND status='FINAL' AND grade<>'F'", r[0])
            != null;
    boolean finalBefore =
        one("SELECT 1 FROM course_attempt WHERE course=? AND status='FINAL'", r[0]) != null;
    String kind = passed ? "IMPROVEMENT" : finalBefore ? "RETAKE" : "FIRST";
    require(r[3].equals(kind), "LoaiLanHoc cần " + kind);
    validateStatus(r[4], r[5], counted);
  }

  private void validateStatus(String grade, String status, boolean counted) {
    require(
        Arrays.asList("FINAL", "PENDING", "CANCELLED").contains(status), "TrangThai không hợp lệ");
    if (status.equals("FINAL")) validGrade(grade, counted);
    else require(grade.isEmpty(), "DiemChu phải trống");
  }

  public void resolve(String code, int number, String grade, String status, boolean counted) {
    require(!status.equals("PENDING"), "Chọn kết quả cuối hoặc hủy");
    validateStatus(grade, status, counted);
    ContentValues v = new ContentValues();
    v.put("grade", grade);
    v.put("status", status);
    require(
        db().update(
                    "course_attempt",
                    v,
                    "course=? AND number=? AND status='PENDING'",
                    new String[] {code, "" + number})
            == 1,
        "Lần học đã thay đổi");
  }

  public void removePlan(String course, String term) {
    db().delete("study_plan", "course=? AND term=?", new String[] {course, term});
  }
}
