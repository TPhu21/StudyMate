package com.example.studymate.fragment;

import android.view.View;
import android.widget.*;
import com.example.studymate.R;
import com.example.studymate.entity.*;
import com.example.studymate.utils.*;
import java.util.*;

public class HomePage extends Page {
  @Override
  public void onResume() {
    super.onResume();
    if (getView() != null) refresh();
  }

  @Override
  protected int layout() {
    return R.layout.fragment_home;
  }

  @Override
  protected void render() {
    StudentProfile p = dao().profile();
    GraduationGoal goal = dao().goal();
    int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    String greeting =
        hour < 12 ? "Chào buổi sáng" : hour < 18 ? "Chào buổi chiều" : "Chào buổi tối";
    bindAvatar(R.id.homeAvatar, p);
    text(R.id.homeGreeting, greeting + (p == null ? "" : ", " + p.getName()));
    String profile = p == null ? "" : profileLine(p).trim();
    text(R.id.homeProfile, profile);
    view(R.id.homeProfile).setVisibility(profile.isEmpty() ? View.GONE : View.VISIBLE);

    List<Course> courses = dao().courses();
    GpaUtils.Stats s = stats(courses, null, Collections.emptyMap());
    text(R.id.gpaValue, getString(R.string.gpa_value, fmt(s.gpa())));
    text(
        R.id.gpaGoal,
        goal == null
            ? "Chưa đặt mục tiêu"
            : "Mục tiêu " + fmt(Double.parseDouble(goal.getTarget())) + " · " + goal.getRank());
    LinearLayout tasks = view(R.id.homeDeadlineList);
    tasks.removeAllViews();
    List<String[]> upcoming = dao().upcomingTasks(System.currentTimeMillis());
    if (upcoming.isEmpty()) label(tasks, "Chưa có việc sắp đến hạn.", 15);
    for (String[] row : upcoming) {
      label(
          tasks,
          row[0]
              + " · "
              + android.text.format.DateFormat.format("dd/MM HH:mm", Long.parseLong(row[1])),
          15);
    }
    bindClick(R.id.viewDeadlines, () -> host().navigate(R.id.deadline, null));
    boolean empty = courses.isEmpty();
    view(R.id.homeStart).setVisibility(empty ? View.VISIBLE : View.GONE);
    view(R.id.homeOverview).setVisibility(empty ? View.GONE : View.VISIBLE);
    bindClick(R.id.firstCourse, () -> host().navigate(R.id.courses, "add"));
    if (empty) return;

    text(
        R.id.earnedCredits,
        s.earned + " / " + (p == null ? "—" : p.getTotal()) + " tín chỉ tốt nghiệp");
    ProgressBar creditBar = view(R.id.creditBar);
    creditBar.setVisibility(p == null ? View.GONE : View.VISIBLE);
    if (p != null) {
      creditBar.setMax(Integer.parseInt(p.getTotal()));
      creditBar.setProgress(s.earned);
    }
    text(R.id.gpaCredits, s.denominator + " tín chỉ tính GPA");
    bindMetric(R.id.passedMetric, R.id.passedCount, R.string.filter_passed, s.passed);
    bindMetric(R.id.failedMetric, R.id.failedCount, R.string.filter_failed, s.failed);
    bindMetric(R.id.ungradedMetric, R.id.ungradedCount, R.string.filter_ungraded, s.ungraded);

    LinearLayout graph = view(R.id.semesterGpaList);
    graph.removeAllViews();
    for (Semester t : dao().semesters()) {
      double g = stats(courses, t.getCode(), Collections.emptyMap()).gpa();
      if (!Double.isFinite(g)) continue;
      View row = getLayoutInflater().inflate(R.layout.semester_gpa_item, graph, false);
      ((TextView) row.findViewById(R.id.semesterGpaText))
          .setText(getString(R.string.semester_gpa_value, t.getCode(), fmt(g)));
      ((ProgressBar) row.findViewById(R.id.semesterGpaBar)).setProgress((int) Math.round(g * 100));
      graph.addView(row);
    }
    if (graph.getChildCount() == 0) label(graph, "Chưa có điểm học kỳ.", 15);
    if (s.failed > 0)
      nextStep(
          "Xem " + s.failed + " học phần chưa đạt",
          R.id.courses,
          getString(R.string.filter_failed));
    else if (s.ungraded > 0)
      nextStep("Nhập điểm học phần", R.id.courses, getString(R.string.filter_ungraded));
    else if (goal == null) nextStep("Đặt mục tiêu tốt nghiệp", R.id.goal, "goal");
    else nextStep("Mô phỏng điểm", R.id.goal, "simulate");
  }

  private void bindMetric(int tileId, int countId, int categoryId, int count) {
    String category = getString(categoryId);
    text(countId, String.valueOf(count));
    view(tileId).setContentDescription(category + ": " + count + ". Xem học phần");
    bindClick(tileId, () -> host().navigate(R.id.courses, category));
  }

  private void nextStep(String label, int tab, String action) {
    text(R.id.nextStep, label);
    bindClick(R.id.nextStep, () -> host().navigate(tab, action));
  }
}
