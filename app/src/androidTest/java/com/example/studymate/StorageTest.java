package com.example.studymate;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.studymate.dao.*;
import com.example.studymate.utils.*;
import java.io.*;
import org.junit.*;

public class StorageTest {
  Context ctx;
  StudyDao dao;
  ExcelUtils.Book book;

  @Before
  public void setup() {
    Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
    ctx =
        new android.content.ContextWrapper(target) {
          @Override
          public Context getApplicationContext() {
            return this;
          }

          @Override
          public java.io.File getDatabasePath(String name) {
            return target.getDatabasePath("test_" + name);
          }

          @Override
          public android.database.sqlite.SQLiteDatabase openOrCreateDatabase(
              String n,
              int m,
              android.database.sqlite.SQLiteDatabase.CursorFactory f,
              android.database.DatabaseErrorHandler h) {
            return target.openOrCreateDatabase("test_" + n, m, f, h);
          }
        };
    target.deleteDatabase("test_studymate.db");
    dao = new StudyDao(ctx);
    book = new ExcelUtils.Book();
    book.get("HocPhan").add(new String[] {"IT", "Lập trình", 3 + "", "YES"});
    book.get("KetQuaHocTap").add(new String[] {"IT", "2025-1", "1", "FIRST", "F", "FINAL"});
    book.get("KetQuaHocTap").add(new String[] {"IT", "2025-2", "2", "RETAKE", "B", "FINAL"});
    book.get("KeHoach").add(new String[] {"IT", "2026-1", "A"});
  }

  @Test
  public void upgradePreservesGoalAndPersonalLimit() {
    try (android.database.sqlite.SQLiteDatabase legacy =
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
            ctx.getDatabasePath("studymate.db"), null)) {
      legacy.execSQL(
          "CREATE TABLE graduation_goal(id INTEGER PRIMARY KEY,target REAL,rank TEXT,deadline"
              + " TEXT,conditions TEXT)");
      legacy.execSQL("INSERT INTO graduation_goal VALUES(1,3.2,'Giỏi','2027-06','Ngoại ngữ')");
      legacy.setVersion(1);
    }
    assertEquals("Ngoại ngữ", dao.goal().getConditions());
    assertFalse(dao.goal().tracksPersonalLimit());
    dao.goal(new String[] {"3.6", "Xuất sắc", "2027-06", "Ngoại ngữ"}, true);
    dao.close();
    dao = new StudyDao(ctx);
    assertTrue(dao.goal().tracksPersonalLimit());
  }

  @Test
  public void optionalCodeSurvivesRenameAndWorkbookRoundTrip() throws Exception {
    dao.saveCourse("", "Toán", "3", "", true);
    dao.saveCourse("", "Toán", "2", "", true);
    java.util.List<com.example.studymate.entity.Course> subjects = dao.courses();
    assertEquals(2, subjects.size());
    assertEquals("", subjects.get(0).visibleCode());
    String key = subjects.get(0).code;
    ExcelUtils.Book extra = new ExcelUtils.Book();
    extra.get("KetQuaHocTap").add(new String[] {key, "2025-1", "1", "FIRST", "B", "FINAL"});
    extra.get("KeHoach").add(new String[] {key, "2025-2", "A"});
    dao.merge(extra, true);
    dao.saveCourse(key, "Toán cao cấp", "3", "MA1", true);
    dao.saveCourse("MA1", "Toán cao cấp", "3", "", true);
    com.example.studymate.entity.Course updated =
        dao.courses().stream().filter(c -> c.name.equals("Toán cao cấp")).findFirst().get();
    assertEquals("", updated.visibleCode());
    assertEquals(1, updated.attempts.size());
    assertEquals(updated.code, dao.plans().get(0).getCourse());
    dao.saveCourse(updated.code, updated.name, "3", "", true);
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ExcelUtils.write(bytes, dao.exportBook());
    ExcelUtils.Book saved = ExcelUtils.read(new ByteArrayInputStream(bytes.toByteArray()));
    assertEquals(4, dao.merge(saved, true).skipped);
    for (com.example.studymate.entity.Course c : dao.courses()) dao.deleteCourse(c.code);
    assertEquals(4, dao.merge(saved, true).added);
    assertEquals(2, dao.courses().size());
  }

  @Test
  public void customLimitAndTasksSurviveRestart() {
    dao.addLimit(8);
    dao.goal(new String[] {"3.2", "Giỏi", "2028-09", ""}, 8);
    long id = dao.saveTask(0, "Nộp báo cáo", 2000000000000L, 60);
    dao.close();
    dao = new StudyDao(ctx);
    assertEquals(8, dao.goal().limitPercent());
    assertEquals("2028-09", dao.goal().getDeadline());
    dao.goal(new String[] {"3.2", "Giỏi", "2028-09", ""}, 0);
    assertFalse(dao.goal().tracksPersonalLimit());
    dao.saveTask(id, "Báo cáo cuối", 2000000001000L, -1);
    dao.taskDone("" + id, true);
    assertEquals("Báo cáo cuối", dao.one("SELECT title FROM task WHERE done=1 AND lead=-1")[0]);
    dao.deleteTask("" + id);
    assertTrue(dao.rows("SELECT id FROM task").isEmpty());
  }

  @After
  public void closeTestDatabase() {
    dao.close();
  }

  @Test
  public void profileAndGoalSurviveReopen() {
    dao.profile(new String[] {"An", "CNTT", "2023", "130", "120"});
    dao.avatar("content://test/avatar");
    dao.profile(new String[] {"An Nguyễn", "CNTT", "2023", "130", "120"});
    dao.goal(new String[] {"3.2", "Giỏi", "2027-06", "Cần chứng chỉ ngoại ngữ"});
    dao.merge(book, true);
    dao.close();
    dao = new StudyDao(ctx);
    assertEquals("An Nguyễn", dao.profile().getName());
    assertEquals("content://test/avatar", dao.profile().getAvatar());
    assertEquals("Giỏi", dao.goal().getRank());
    assertEquals(2, dao.courses().get(0).attempts.size());
    assertEquals(
        3, dao.rules().calculate(dao.courses(), null, java.util.Collections.emptyMap()).gpa(), 0);
  }

  @Test
  public void previewCommitAndRoundTrip() throws Exception {
    assertEquals(4, dao.merge(book, false).added);
    assertTrue(dao.courses().isEmpty());
    assertEquals(4, dao.merge(book, true).added);
    assertEquals(4, dao.merge(book, true).skipped);
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ExcelUtils.write(bytes, dao.exportBook());
    ExcelUtils.Book copy = ExcelUtils.read(new ByteArrayInputStream(bytes.toByteArray()));
    assertEquals(4, dao.merge(copy, true).skipped);
    dao.deleteCourse("IT");
    assertTrue(dao.courses().isEmpty());
    assertEquals(4, dao.merge(copy, true).added);
    assertEquals(2, new StudyDao(ctx).courses().get(0).attempts.size());
  }

  @Test
  public void rollbackAndConflict() {
    book.get("KeHoach").get(1)[2] = "Z";
    assertThrows(IllegalArgumentException.class, () -> dao.merge(book, true));
    assertTrue(dao.courses().isEmpty());
    book.get("KeHoach").get(1)[2] = "A";
    dao.merge(book, true);
    book.get("HocPhan").get(1)[1] = "Khác";
    assertThrows(IllegalArgumentException.class, () -> dao.merge(book, true));
    assertEquals("Lập trình", dao.courses().get(0).name);
  }

  @Test
  public void courseCrudAndPending() {
    dao.merge(book, true);
    dao.editCourse("IT", new String[] {"IT2", "Android", "4", "YES"});
    assertEquals(2, dao.courses().get(0).attempts.size());
    ExcelUtils.Book pending = new ExcelUtils.Book();
    pending
        .get("KetQuaHocTap")
        .add(new String[] {"IT2", "2026-1", "3", "IMPROVEMENT", "", "PENDING"});
    dao.merge(pending, true);
    dao.resolve("IT2", 3, "A", "FINAL", true);
    assertEquals("A", dao.courses().get(0).attempts.get(2).grade);
    dao.deleteCourse("IT2");
    assertTrue(dao.rows("SELECT * FROM course_attempt").isEmpty());
  }

  @Test
  public void rejectsInvalidHistoryAndWorkbook() throws Exception {
    book.get("KetQuaHocTap").get(2)[2] = "4";
    assertThrows(IllegalArgumentException.class, () -> dao.merge(book, true));
    book.get("HocPhan").set(0, new String[] {"Sai"});
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ExcelUtils.write(bytes, book);
    assertThrows(
        IOException.class, () -> ExcelUtils.read(new ByteArrayInputStream(bytes.toByteArray())));
  }
}
