package com.example.studymate;

import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

import android.content.*;
import android.content.res.Configuration;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;

public class NavigationTest {
  @Test
  public void directGradeEntryAndFilter() {
    Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
    com.example.studymate.dao.StudyDao dao = new com.example.studymate.dao.StudyDao(ctx);
    String name = "Điện toán " + java.util.UUID.randomUUID().toString().substring(0, 8);
    String key = dao.saveCourse("", name, "3", "", true);
    SharedPreferences prefs = ctx.getSharedPreferences("appearance", 0);
    String before = prefs.getString("last_entry_term", null);
    try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
      screen.onActivity(a -> a.navigate(R.id.courses, "Chưa có điểm"));
      onView(withHint("Tìm tên hoặc mã học phần"))
          .perform(
              replaceText("dien toan " + name.substring(name.lastIndexOf(' ') + 1)),
              androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
      onView(withId(R.id.profile)).perform(click());
      onView(withId(R.id.courses)).perform(click());
      onView(withContentDescription("Nhập điểm " + name)).perform(click());
      onView(withId(R.id.gradeTerm))
          .perform(
              replaceText("2025-1"), androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
      onView(withId(R.id.gradeValue))
          .perform(
              replaceText("8.5"), androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
      onView(withText("Lưu")).perform(click());
      assertEquals("A", dao.one("SELECT grade FROM course_attempt WHERE course=?", key)[0]);
      onView(withText("Không tìm thấy học phần phù hợp")).check(matches(isDisplayed()));
      onView(withText("Xóa bộ lọc và tìm kiếm")).perform(click());
      onView(withText(name)).check(matches(isDisplayed()));
    } finally {
      dao.deleteCourse(key);
      dao.close();
      prefs.edit().putString("last_entry_term", before).commit();
    }
  }

  @Test
  public void monthPickerAndDeadlineEntry() {
    try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
      screen.onActivity(a -> a.navigate(R.id.goal, "goal"));
      onView(withText(org.hamcrest.Matchers.containsString(" / "))).perform(scrollTo(), click());
      onView(withText("Chọn tháng tốt nghiệp")).check(matches(isDisplayed()));
      onView(withText("Chọn")).perform(click());
      onView(withId(R.id.addGoalLimit)).perform(scrollTo(), click());
      onView(withId(R.id.retakeLimit)).check(matches(isDisplayed()));
      onView(withId(R.id.graduationGoalForm)).check(matches(withEffectiveVisibility(Visibility.GONE)));
      onView(withText("Hủy")).perform(click());
      onView(withText("Hủy")).perform(click());
      onView(withId(R.id.home)).perform(click());
      onView(withText("Xem tất cả deadline")).perform(scrollTo(), click());
      onView(withText("Thêm deadline")).perform(click());
      onView(withHint("Tên việc học")).check(matches(isDisplayed()));
      onView(withText("Hủy")).perform(click());
    }
  }

  @Test
  public void deadlineTabAndUpcomingPreview() {
    Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
    com.example.studymate.dao.StudyDao dao = new com.example.studymate.dao.StudyDao(ctx);
    long now = System.currentTimeMillis();
    long overdue = dao.saveTask(0, "Việc đã quá hạn", now - 3600000, -1);
    long upcoming = dao.saveTask(0, "Việc sắp đến hạn", now + 3600000, -1);
    try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
      onView(withText(org.hamcrest.Matchers.startsWith("Việc sắp đến hạn ·")))
          .perform(scrollTo())
          .check(matches(isDisplayed()));
      onView(withText(org.hamcrest.Matchers.startsWith("Việc đã quá hạn ·"))).check(doesNotExist());
      onView(withId(R.id.deadline)).perform(click());
      onView(withText("Thêm deadline")).check(matches(isDisplayed()));
      onView(withContentDescription("Hoàn thành Việc sắp đến hạn")).perform(scrollTo(), click());
      onView(withId(R.id.home)).perform(click());
      onView(withText(org.hamcrest.Matchers.startsWith("Việc sắp đến hạn ·")))
          .check(doesNotExist());
    } finally {
      dao.deleteTask(Long.toString(overdue));
      dao.deleteTask(Long.toString(upcoming));
      dao.close();
    }
  }

  @Test
  public void courseOverflowOpensExcelPicker() {
    android.app.Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    IntentFilter filePicker = IntentFilter.create(Intent.ACTION_OPEN_DOCUMENT, "*/*");
    filePicker.addCategory(Intent.CATEGORY_OPENABLE);
    android.app.Instrumentation.ActivityMonitor monitor =
        instrumentation.addMonitor(
            filePicker,
            new android.app.Instrumentation.ActivityResult(
                android.app.Activity.RESULT_CANCELED, null),
            true);
    try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
      onView(withId(R.id.courses)).perform(click());
      openActionBarOverflowOrOptionsMenu(instrumentation.getTargetContext());
      onView(withText("Nhập Excel")).check(matches(isDisplayed())).perform(click());
      assertEquals(1, monitor.getHits());
      onView(withText("Thêm học phần")).check(matches(isDisplayed()));
    } finally {
      instrumentation.removeMonitor(monitor);
    }
  }

  @Test
  public void profileAndSemesterFormsOpenFromTheirScreens() {
    try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
      onView(withId(R.id.profile)).perform(click());
      onView(withId(R.id.editProfile)).perform(scrollTo(), click());
      onView(withId(R.id.profileName)).check(matches(isDisplayed()));
      onView(withId(R.id.profileTotal)).perform(scrollTo()).check(matches(isDisplayed()));
      onView(withText("Hủy")).perform(click());

      onView(withId(R.id.courses)).perform(click());
      onView(withId(R.id.selectSemester)).perform(click());
      onView(withText("Thêm học kỳ…")).perform(click());
      onView(withId(R.id.newSemesterCode)).check(matches(isDisplayed()));
      onView(withText("Hủy")).perform(click());
    }
  }

  @Test
  public void simpleCourseForm() {
    try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
      onView(withId(R.id.courses)).perform(click());
      onView(withText("Thêm học phần")).perform(click());
      onView(withId(R.id.editName)).check(matches(isDisplayed()));
      onView(withId(R.id.editCredits)).check(matches(withText("3")));
      onView(withId(R.id.editCode)).check(matches(org.hamcrest.Matchers.not(isDisplayed())));
      onView(withId(R.id.toggleExtras)).perform(click());
      onView(withId(R.id.editCode)).check(matches(withText("")));
      onView(withText("Hủy")).perform(click());
    }
  }

  @Test
  public void tabsColorAndDarkMode() {
    Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
    SharedPreferences prefs = ctx.getSharedPreferences("appearance", 0);
    boolean dark = prefs.getBoolean("dark", false);
    int color = prefs.getInt("color", 0);
    try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
      onView(withId(R.id.home)).perform(click());
      onView(withText("GPA tích lũy")).check(matches(isDisplayed()));
      onView(withId(R.id.courses)).perform(click());
      onView(withText("Thêm học phần")).check(matches(isDisplayed()));
      onView(withId(R.id.goal)).perform(click());
      onView(withText("Mô phỏng điểm")).perform(scrollTo()).check(matches(isDisplayed()));
      onView(withId(R.id.profile)).perform(click());
      onView(withText(org.hamcrest.Matchers.startsWith("Màu chủ đề ·")))
          .perform(scrollTo(), click());
      String chosen = color == 1 ? "Lavender" : "Soft Green";
      onView(withText(chosen)).perform(click());
      assertEquals(color == 1 ? 2 : 1, prefs.getInt("color", 0));
      onView(withText("Chế độ tối")).perform(scrollTo(), click());
      assertEquals(!dark, prefs.getBoolean("dark", false));
      screen.onActivity(
          a ->
              assertEquals(
                  !dark,
                  (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                      == Configuration.UI_MODE_NIGHT_YES));
    } finally {
      prefs.edit().putBoolean("dark", dark).putInt("color", color).commit();
    }
  }
}
