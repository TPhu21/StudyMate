package com.example.studymate.fragment;

import android.view.View;
import android.widget.*;
import com.example.studymate.R;
import com.example.studymate.entity.*;
import com.example.studymate.utils.*;
import java.util.*;

public class GoalPage extends Page {
  private final Map<String, String> scenario = new LinkedHashMap<>();
  private List<Course> courses;
  private static final String[] PASS = {"D", "D+", "C", "C+", "B", "B+", "A"};

  private String courseName(String key) {
    for (Course c : courses) if (c.code.equals(key)) return c.name;
    return key;
  }

  @Override
  protected int layout() {
    return R.layout.fragment_goal;
  }

  @Override
  protected void render() {
    courses = dao().courses();
    StudentProfile p = dao().profile();
    GraduationGoal g = dao().goal();
    GpaUtils.Stats current = stats(courses, null, Collections.emptyMap());
    text(
        R.id.goalHeading,
        g == null ? "Mục tiêu tốt nghiệp" : g.getRank() + " · " + g.getDeadline());
    LinearLayout target = view(R.id.goalSummary);
    target.removeAllViews();
    if (g == null) {
      label(target, "GPA hiện tại", 14);
      label(target, fmt(current.gpa()) + " / 4", 28);
    }
    if (g != null) {
      double desired =
          Math.max(Double.parseDouble(g.getTarget()), GraduationUtils.threshold(g.getRank()));
      label(target, fmt(current.gpa()) + " → " + fmt(desired), 28);
      if (Double.isFinite(current.gpa()))
        label(target, "Chênh lệch mục tiêu: " + fmt(desired - current.gpa()), 15);
      if (p != null) {
        if (desired >= 3.2) {
          int retakes = GraduationUtils.retakeCredits(courses),
              program = Integer.parseInt(p.getTotal());
          label(target, "Điều kiện · Tín chỉ học lại", 16);
          label(
              target,
              retakes + " / " + program + " tín chỉ (" + fmt(100.0 * retakes / program) + "%)",
              15);
          label(
              target,
              GraduationUtils.exceedsLimit(retakes, program, 5)
                  ? "Vượt ngưỡng tham chiếu 5% · cần đối chiếu hạ hạng."
                  : "Trong ngưỡng tham chiếu 5%.",
              14);
          if (g.tracksPersonalLimit())
            label(
                target,
                (GraduationUtils.exceedsLimit(retakes, program, g.limitPercent())
                        ? "Đã vượt"
                        : "Trong")
                    + " giới hạn cá nhân "
                    + g.limitPercent()
                    + "%.",
                14);
        }
        int total = Integer.parseInt(p.getCounted());
        label(
            target,
            "Còn "
                + Math.max(0, Integer.parseInt(p.getTotal()) - current.earned)
                + " tín chỉ tốt nghiệp · "
                + Math.max(0, total - current.denominator)
                + " tín chỉ GPA",
            16);
        if (total < current.denominator)
          label(target, "Kiểm tra lại tổng tín chỉ GPA trong hồ sơ.", 16);
        else {
          double req = GraduationUtils.required(current, total, desired);
          label(
              target,
              req > 4
                  ? "Riêng các tín chỉ còn lại chưa đủ để đạt mục tiêu. Hãy thử cải thiện điểm đã"
                      + " đạt."
                  : req == 0
                      ? "Đã đủ điểm tích lũy cho ngưỡng mục tiêu."
                      : "GPA trung bình cần đạt ở phần còn lại: " + fmt(req),
              16);
        }
      } else
        label(target, "Thiết lập tín chỉ chương trình ở mục Cá nhân để đánh giá mục tiêu.", 15);
      label(
          target,
          g.tracksPersonalLimit()
              ? "Điều kiện cá nhân: tín chỉ học lại tối đa " + g.limitPercent() + "%"
              : "Điều kiện cá nhân: Không",
          14);
      if (!g.getConditions().isEmpty()) label(target, "Ghi chú: " + g.getConditions(), 14);
    }
    text(R.id.editGoal, g == null ? "Đặt mục tiêu" : "Chỉnh mục tiêu");
    bindClick(R.id.editGoal, () -> editGoal(g));
    LinearLayout sim = view(R.id.simulationList);
    sim.removeAllViews();
    GpaUtils.Stats predicted = stats(courses, null, scenario);
    text(
        R.id.simulationSummary,
        "GPA thực tế " + fmt(current.gpa()) + "   →   dự kiến " + fmt(predicted.gpa()));
    for (Map.Entry<String, String> pair : scenario.entrySet()) {
      Map<String, String> without = new HashMap<>(scenario);
      without.remove(pair.getKey());
      double base = stats(courses, null, without).gpa();
      label(
          sim,
          courseName(pair.getKey())
              + " · "
              + pair.getValue()
              + " · thay đổi GPA "
              + fmt(predicted.gpa() - base),
          15);
    }
    bindClick(R.id.selectSimulation, () -> pick(false));
    view(R.id.clearSimulation).setVisibility(scenario.isEmpty() ? View.GONE : View.VISIBLE);
    bindClick(
        R.id.clearSimulation,
        () -> {
          scenario.clear();
          refresh();
        });
    LinearLayout rec = view(R.id.recommendations);
    rec.removeAllViews();
    List<Course> ranked = new ArrayList<>(courses);
    ranked.removeIf(
        c -> {
          String e = rules.effective(c, null);
          return e.isEmpty() || e.equals("A") || e.equals("P");
        });
    ranked.sort(
        (a, b) -> {
          String x = rules.effective(a, null), y = rules.effective(b, null);
          int cmp = Boolean.compare(y.equals("F"), x.equals("F"));
          if (cmp != 0) return cmp;
          return Double.compare(gain(b), gain(a));
        });
    if (ranked.isEmpty()) label(rec, "Chưa có học phần cần học lại hoặc cải thiện.", 15);
    for (Course c : ranked) {
      String grade = rules.effective(c, null);
      String best = c.counted ? "A" : "P";
      label(
          rec,
          c.name
              + " · "
              + (grade.equals("F") ? "Học lại" : "Cải thiện")
              + " · "
              + grade
              + " → "
              + best
              + " · "
              + c.credits
              + " TC",
          16);
      double after = stats(courses, null, Collections.singletonMap(c.code, best)).gpa();
      label(rec, "GPA dự kiến " + fmt(after), 14);
      action(rec, "Lên kế hoạch cho " + c.name, () -> planCourse(c));
    }
    LinearLayout plan = view(R.id.planList);
    plan.removeAllViews();
    bindClick(R.id.createPlan, () -> pick(true));
    Map<String, String> forecast = new LinkedHashMap<>();
    List<StudyPlan> plans = dao().plans();
    for (int i = 0; i < plans.size(); i++) {
      StudyPlan r = plans.get(i);
      String earlier = forecast.get(r.getCourse());
      if (earlier == null || !rules.highest || rules.points(r.getGrade()) > rules.points(earlier))
        forecast.put(r.getCourse(), r.getGrade());
      if (i == plans.size() - 1 || !plans.get(i + 1).getTerm().equals(r.getTerm())) {
        GpaUtils.Stats projection = stats(courses, null, forecast);
        label(plan, "Cuối kỳ " + r.getTerm() + " · GPA dự kiến " + fmt(projection.gpa()), 16);
        if (p != null && g != null && Integer.parseInt(p.getCounted()) >= projection.denominator) {
          double required =
              GraduationUtils.required(
                  projection,
                  Integer.parseInt(p.getCounted()),
                  Math.max(
                      Double.parseDouble(g.getTarget()), GraduationUtils.threshold(g.getRank())));
          label(
              plan,
              required > 4
                  ? "Sau kỳ này vẫn cần cải thiện thêm."
                  : "GPA cần cho phần còn lại: " + fmt(required),
              14);
        }
      }
    }
    for (StudyPlan r : plans) {
      action(
          plan,
          r.getTerm() + " · " + courseName(r.getCourse()) + " → " + r.getGrade(),
          () ->
              new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                  .setMessage("Gỡ học phần khỏi kế hoạch kỳ " + r.getTerm() + "?")
                  .setNegativeButton("Giữ lại", null)
                  .setPositiveButton(
                      "Gỡ",
                      (d, w) -> {
                        dao().removePlan(r.getCourse(), r.getTerm());
                        refresh();
                      })
                  .show());
    }
  }

  @Override
  protected void openAction(String action) {
    if ("goal".equals(action)) editGoal(dao().goal());
    if ("simulate".equals(action)) pick(false);
  }

  void editGoal(GraduationGoal g) {
    View form = dialogForm(R.layout.goal_forms, R.id.graduationGoalForm);
    EditText target = form.findViewById(R.id.goalGpa);
    target.setText(g == null ? "3.2" : g.getTarget());
    Spinner rank = form.findViewById(R.id.goalRank);
    rank.setAdapter(
        new ArrayAdapter<>(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            GraduationUtils.RANKS));
    rank.setSelection(
        Arrays.asList(GraduationUtils.RANKS).indexOf(g == null ? "Giỏi" : g.getRank()));
    Calendar selected = Calendar.getInstance();
    if (g != null) {
      String[] y = g.getDeadline().split("-");
      selected.set(Integer.parseInt(y[0]), Integer.parseInt(y[1]) - 1, 1);
    }
    Button month = form.findViewById(R.id.goalMonth);
    Runnable showMonth =
        () ->
            month.setText(
                String.format(
                    Locale.ROOT,
                    "%02d / %04d",
                    selected.get(Calendar.MONTH) + 1,
                    selected.get(Calendar.YEAR)));
    showMonth.run();
    month.setOnClickListener(
        v -> {
          View wheels = dialogForm(R.layout.goal_forms, R.id.graduationMonthForm);
          NumberPicker m = wheels.findViewById(R.id.monthPicker);
          NumberPicker y = wheels.findViewById(R.id.yearPicker);
          m.setMinValue(1);
          m.setMaxValue(12);
          m.setFormatter(n -> "Tháng " + n);
          m.setValue(selected.get(Calendar.MONTH) + 1);
          y.setMinValue(Math.min(2000, selected.get(Calendar.YEAR)));
          y.setMaxValue(Math.max(2100, selected.get(Calendar.YEAR)));
          y.setValue(selected.get(Calendar.YEAR));
          new androidx.appcompat.app.AlertDialog.Builder(requireContext())
              .setTitle("Chọn tháng tốt nghiệp")
              .setView(wheels)
              .setNegativeButton("Hủy", null)
              .setPositiveButton(
                  "Chọn",
                  (d, w) -> {
                    wheels.clearFocus();
                    selected.set(y.getValue(), m.getValue() - 1, 1);
                    showMonth.run();
                  })
              .show();
        });
    Spinner choice = form.findViewById(R.id.goalLimit);
    List<Integer> values = new ArrayList<>();
    values.add(0);
    values.addAll(dao().retakeLimits());
    java.util.function.IntConsumer select =
        n -> {
          List<String> labels = new ArrayList<>();
          for (int pct : values)
            labels.add(pct == 0 ? "Không" : "Tín chỉ học lại tối đa " + pct + "%");
          choice.setAdapter(
              new ArrayAdapter<>(
                  requireContext(), android.R.layout.simple_spinner_dropdown_item, labels));
          choice.setSelection(values.indexOf(n));
        };
    select.accept(g == null ? 0 : g.limitPercent());
    form.findViewById(R.id.addGoalLimit)
        .setOnClickListener(
            clicked -> {
              View limitForm = dialogForm(R.layout.goal_forms, R.id.retakeLimitSection);
              EditText input = limitForm.findViewById(R.id.retakeLimit);
              androidx.appcompat.app.AlertDialog d =
                  new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                      .setTitle("Tín chỉ học lại tối đa (%)")
                      .setView(limitForm)
                      .setNegativeButton("Hủy", null)
                      .setPositiveButton("Thêm", null)
                      .show();
              d.getButton(-1)
                  .setOnClickListener(
                      v -> {
                        try {
                          int n = Integer.parseInt(input.getText().toString());
                          dao().addLimit(n);
                          if (!values.contains(n)) {
                            values.add(n);
                            Collections.sort(values);
                          }
                          select.accept(n);
                          d.dismiss();
                        } catch (IllegalArgumentException e) {
                          input.setError("Nhập số nguyên từ 1 đến 100");
                        }
                      });
            });
    androidx.appcompat.app.AlertDialog dialog =
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Mục tiêu tốt nghiệp")
            .setView(form)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              try {
                String date =
                    String.format(
                        Locale.ROOT,
                        "%04d-%02d",
                        selected.get(Calendar.YEAR),
                        selected.get(Calendar.MONTH) + 1);
                dao()
                    .goal(
                        new String[] {
                          target.getText().toString(),
                          rank.getSelectedItem().toString(),
                          date,
                          g == null ? "" : g.getConditions()
                        },
                        values.get(choice.getSelectedItemPosition()));
                dialog.dismiss();
                refresh();
              } catch (IllegalArgumentException e) {
                target.setError("GPA từ 2 đến 4");
              }
            });
  }

  double gain(Course c) {
    return c.counted ? c.credits * (4 - rules.points(rules.effective(c, null))) : 0;
  }

  void planCourse(Course c) {
    String[] grades = c.counted ? PASS : new String[] {"P"};
    View form = dialogForm(R.layout.goal_forms, R.id.studyPlanForm);
    Spinner grade = form.findViewById(R.id.planGrade);
    grade.setAdapter(
        new ArrayAdapter<>(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, grades));
    grade.setSelection(grades.length - 1);
    showForm(
        "Kế hoạch · " + c.name,
        form,
        () -> {
          ExcelUtils.Book book = new ExcelUtils.Book();
          book.get("KeHoach")
              .add(
                  new String[] {
                    c.code, input(form, R.id.planTerm), grade.getSelectedItem().toString()
                  });
          dao().merge(book, true);
        });
  }

  void pick(boolean plan) {
    if (courses.isEmpty()) {
      new androidx.appcompat.app.AlertDialog.Builder(requireContext())
          .setMessage("Thêm học phần đầu tiên để mô phỏng điểm và lập kế hoạch.")
          .setPositiveButton(
              "Thêm học phần", (d, w) -> host().navigate(com.example.studymate.R.id.courses, "add"))
          .setNegativeButton("Đóng", null)
          .show();
      return;
    }
    choose(
        "Chọn học phần",
        courses.stream().map(Course::toString).toArray(String[]::new),
        i -> {
          Course c = courses.get(i);

          if (!plan) {
            String[] choices = c.counted ? GpaUtils.LETTERS : new String[] {"F", "P"};
            choose(
                "Điểm giả định",
                choices,
                k -> {
                  scenario.put(c.code, choices[k]);
                  refresh();
                });
            return;
          }
          planCourse(c);
        });
  }
}
