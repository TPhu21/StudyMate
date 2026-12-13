package com.example.studymate.fragment;

import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.RecyclerView;
import com.example.studymate.R;
import com.example.studymate.dao.StudyDao;
import com.example.studymate.entity.*;
import com.example.studymate.utils.*;
import com.google.android.material.chip.ChipGroup;
import java.io.InputStream;
import java.util.*;

public class CoursesPage extends ExcelPage {
  private final ActivityResultLauncher<String[]> workbook =
      registerForActivityResult(new OpenDocument(), this::preview);

  private void preview(android.net.Uri uri) {
    if (uri == null) return;
    StudyDao d = dao();
    android.content.ContentResolver resolver = requireContext().getContentResolver();
    work(
        () -> {
          try (InputStream in = resolver.openInputStream(uri)) {
            ExcelUtils.Book book = ExcelUtils.read(in);
            return new Object[] {book, d.merge(book, false)};
          }
        },
        result -> {
          new AlertDialog.Builder(requireContext())
              .setTitle("Xem trước dữ liệu")
              .setMessage(result[1].toString())
              .setNegativeButton("Hủy", null)
              .setPositiveButton(
                  "Nhập toàn bộ",
                  (dlg, w) ->
                      work(
                          () -> d.merge((ExcelUtils.Book) result[0], true),
                          r -> {
                            refresh();
                            message("Đã nhập dữ liệu. " + r);
                          }))
              .show();
        });
  }

  String filter = "Tất cả", term = "", query = "";
  RecyclerView list;
  TextView count;
  Button reset;

  @Override
  public void onCreate(android.os.Bundle state) {
    super.onCreate(state);
    android.os.Bundle saved = host().courseListState;
    filter = saved.getString("status", "Tất cả");
    query = saved.getString("query", "");
    term = saved.getString("term", "");
  }

  @Override
  protected void openAction(String action) {
    if ("add".equals(action)) {
      edit(null);
      return;
    }
    if (Arrays.asList(filters).contains(action)) {
      filter = action;
      term = "";
      query = "";
      refresh();
    }
  }

  List<Course> courses;
  final String[] filters = {"Tất cả", "Đã đạt", "Chưa đạt", "Chưa có điểm"};

  @Override
  protected int layout() {
    return R.layout.fragment_courses;
  }

  private final TextWatcher searchWatcher =
      new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void afterTextChanged(Editable s) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
          query = s.toString();
          update();
        }
      };

  @Override
  protected void render() {
    Toolbar toolbar = view(R.id.courseToolbar);
    toolbar.setOnMenuItemClickListener(
        item -> {
          if (item.getItemId() != R.id.importExcel) return false;
          workbook.launch(new String[] {XLSX, "application/octet-stream", "application/zip"});
          return true;
        });
    courses = dao().courses();
    EditText search = view(R.id.courseSearch);
    search.removeTextChangedListener(searchWatcher);
    if (!query.contentEquals(search.getText())) search.setText(query);
    ChipGroup chips = view(R.id.courseFilters);
    int[] chipIds = {R.id.filterAll, R.id.filterPassed, R.id.filterFailed, R.id.filterUngraded};
    for (int i = 0; i < chipIds.length; i++) {
      String option = filters[i];
      if (option.equals(filter)) chips.check(chipIds[i]);
      bindClick(
          chipIds[i],
          () -> {
            filter = option;
            update();
          });
    }
    bindClick(R.id.addCourse, () -> edit(null));
    text(R.id.selectSemester, term.isEmpty() ? getString(R.string.all_semesters) : term);
    bindClick(R.id.selectSemester, this::semesters);
    count = view(R.id.courseCount);
    reset = view(R.id.clearCourseSearch);
    reset.setOnClickListener(
        v -> {
          filter = filters[0];
          term = "";
          query = "";
          refresh();
        });
    list = view(R.id.courseList);
    update();
    search.addTextChangedListener(searchWatcher);
  }

  private static String searchKey(String text) {
    return java.text.Normalizer.normalize(
            text.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "")
        .replace('đ', 'd')
        .trim();
  }

  String state(String grade) {
    return grade.isEmpty() ? filters[3] : grade.equals("F") ? filters[2] : filters[1];
  }

  void update() {
    host().courseListState.putString("status", filter);
    host().courseListState.putString("query", query);
    host().courseListState.putString("term", term);
    String normalized = searchKey(query);
    List<Course> shown = new ArrayList<>();
    for (Course c : courses) {
      if (!searchKey(c.toString()).contains(normalized)) continue;
      if (!term.isEmpty() && c.attempts.stream().noneMatch(a -> a.term.equals(term))) continue;
      String grade = rules.effective(c, term.isEmpty() ? null : term);
      if (filter.equals(filters[0]) || filter.equals(state(grade))) shown.add(c);
    }
    count.setText(
        courses.isEmpty()
            ? "Chưa có học phần"
            : shown.isEmpty() ? "Không tìm thấy học phần phù hợp" : shown.size() + " học phần");
    reset.setVisibility(
        shown.isEmpty() && (!query.isEmpty() || !term.isEmpty() || !filter.equals(filters[0]))
            ? View.VISIBLE
            : View.GONE);
    list.setAdapter(
        new com.example.studymate.adapter.CourseAdapter(
            shown, term, rules, this::detail, this::attempt));
  }

  void semesters() {
    List<String> terms = new ArrayList<>();
    terms.add(getString(R.string.all_semesters));
    terms.addAll(dao().semesterCodesNewestFirst());
    terms.add("Thêm học kỳ…");
    choose(
        "Chọn học kỳ",
        terms.toArray(new String[0]),
        i -> {
          if (i == terms.size() - 1) {
            View form = dialogForm(R.layout.courses_forms, R.id.semesterEntryForm);
            showForm(
                "Thêm học kỳ",
                form,
                () -> {
                  String code = input(form, R.id.newSemesterCode);
                  dao().term(code);
                  term = code;
                });
            return;
          }
          term = i == 0 ? "" : terms.get(i);
          refresh();
        });
  }

  void edit(Course c) {
    View view = dialogForm(R.layout.courses_forms, R.id.courseDetailsForm);
    EditText name = view.findViewById(com.example.studymate.R.id.editName);
    EditText credits = view.findViewById(com.example.studymate.R.id.editCredits);
    EditText code = view.findViewById(com.example.studymate.R.id.editCode);
    androidx.appcompat.widget.SwitchCompat counted =
        view.findViewById(com.example.studymate.R.id.editCounted);
    name.setText(c == null ? "" : c.name);
    credits.setText(c == null ? "3" : String.valueOf(c.credits));
    code.setText(c == null ? "" : c.visibleCode());
    counted.setChecked(c == null || c.counted);
    View extras = view.findViewById(com.example.studymate.R.id.courseExtras);
    Button more = view.findViewById(com.example.studymate.R.id.toggleExtras);
    more.setOnClickListener(
        v -> {
          boolean expand = extras.getVisibility() != View.VISIBLE;
          extras.setVisibility(expand ? View.VISIBLE : View.GONE);
          more.setText(expand ? "Thu gọn" : "Mã học phần và tùy chọn GPA");
        });
    AlertDialog dialog =
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle(c == null ? "Thêm học phần" : "Sửa học phần")
            .setView(view)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              try {
                String savedKey =
                    dao()
                        .saveCourse(
                            c == null ? "" : c.code,
                            name.getText().toString(),
                            credits.getText().toString(),
                            code.getText().toString(),
                            counted.isChecked());
                dialog.dismiss();
                if (c == null) {
                  query = "";
                  filter = filters[0];
                  term = "";
                }
                refresh();
                for (Course saved : courses)
                  if (saved.code.equals(savedKey)) {
                    com.google.android.material.snackbar.Snackbar.make(
                            body,
                            c == null ? "Đã thêm học phần" : "Đã lưu thay đổi",
                            com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                        .setAnchorView(com.example.studymate.R.id.nav)
                        .setAction("Nhập điểm", w -> attempt(saved))
                        .show();
                    break;
                  }
              } catch (IllegalArgumentException e) {
                EditText field =
                    name.getText().toString().trim().isEmpty()
                        ? name
                        : !credits.getText().toString().matches("[1-9][0-9]*") ? credits : code;
                if (field == code && extras.getVisibility() != View.VISIBLE) more.performClick();
                field.setError(e.getMessage());
                field.requestFocus();
              }
            });
  }

  private String statusLabel(String status) {
    return status.equals("FINAL") ? "Đã có điểm" : status.equals("PENDING") ? "Chờ điểm" : "Đã hủy";
  }

  private String kindLabel(String kind) {
    return kind.equals("FIRST")
        ? "Học lần đầu"
        : kind.equals("RETAKE") ? "Học lại" : "Học cải thiện";
  }

  void detail(Course c) {
    StringBuilder history = new StringBuilder();
    for (int i = c.attempts.size() - 1; i >= 0; i--) {
      CourseAttempt a = c.attempts.get(i);
      history
          .append("\n\n")
          .append(a.term)
          .append(" · ")
          .append(kindLabel(a.kind))
          .append("\n")
          .append(a.grade.isEmpty() ? statusLabel(a.status) : "Điểm " + a.grade);
    }
    new AlertDialog.Builder(requireContext())
        .setTitle(c.name)
        .setMessage(
            (c.visibleCode().isEmpty() ? "" : c.visibleCode() + " · ")
                + c.credits
                + " tín chỉ"
                + (history.length() == 0 ? "\n\nChưa có kết quả học tập." : history.toString()))
        .setPositiveButton("Nhập điểm", (d, w) -> attempt(c))
        .setNegativeButton("Đóng", null)
        .setNeutralButton(
            "Tùy chọn",
            (d, w) ->
                choose(
                    c.name,
                    new String[] {"Sửa học phần", "Xóa học phần"},
                    i -> {
                      if (i == 0) {
                        edit(c);
                        return;
                      }
                      new AlertDialog.Builder(requireContext())
                          .setMessage("Xóa " + c.name + " cùng toàn bộ lịch sử và kế hoạch?")
                          .setNegativeButton("Giữ lại", null)
                          .setPositiveButton(
                              "Xóa",
                              (dlg, n) -> {
                                dao().deleteCourse(c.code);
                                refresh();
                              })
                          .show();
                    }))
        .show();
  }

  void attempt(Course c) {
    CourseAttempt last = c.attempts.isEmpty() ? null : c.attempts.get(c.attempts.size() - 1);
    boolean pending = last != null && last.status.equals("PENDING");
    String effective = rules.effective(c, null);
    String kind =
        pending
            ? last.kind
            : effective.isEmpty() ? "FIRST" : effective.equals("F") ? "RETAKE" : "IMPROVEMENT";
    View view = dialogForm(R.layout.courses_forms, R.id.gradeEntryForm);
    AutoCompleteTextView semester = view.findViewById(com.example.studymate.R.id.gradeTerm);
    AutoCompleteTextView grade = view.findViewById(com.example.studymate.R.id.gradeValue);
    Spinner status = view.findViewById(com.example.studymate.R.id.gradeStatus);
    TextView context = view.findViewById(com.example.studymate.R.id.gradeContext);
    context.setText(
        getString(
            com.example.studymate.R.string.attempt_label,
            kindLabel(kind),
            pending ? last.number : c.attempts.size() + 1));
    List<String> periods = new ArrayList<>();
    periods.addAll(dao().semesterCodesNewestFirst());
    String remembered = host().settings.getString("last_entry_term", "");
    String suggested = pending ? last.term : !term.isEmpty() ? term : remembered;
    if (suggested.isEmpty() && periods.size() == 1) suggested = periods.get(0);
    if (last != null && suggested.compareTo(last.term) < 0) suggested = last.term;
    semester.setText(suggested);
    semester.setEnabled(!pending);
    semester.setAdapter(
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, periods));
    semester.setOnClickListener(
        v -> {
          if (!periods.isEmpty()) semester.showDropDown();
        });
    String[] letters =
        c.counted
            ? new String[] {"A", "B+", "B", "C+", "C", "D+", "D", "F"}
            : new String[] {"P", "F"};
    grade.setAdapter(
        new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, letters));
    grade.setOnClickListener(v -> grade.showDropDown());
    String[] statuses =
        pending
            ? new String[] {"FINAL", "CANCELLED"}
            : new String[] {"FINAL", "PENDING", "CANCELLED"};
    String[] labels = Arrays.stream(statuses).map(this::statusLabel).toArray(String[]::new);
    status.setAdapter(
        new ArrayAdapter<>(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, labels));
    View gradeBox = view.findViewById(com.example.studymate.R.id.gradeBox);
    status.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onNothingSelected(AdapterView<?> p) {}

          public void onItemSelected(AdapterView<?> p, View v, int i, long id) {
            gradeBox.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
          }
        });
    AlertDialog dialog =
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle(c.name)
            .setView(view)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              String t = semester.getText().toString().trim(),
                  st = statuses[status.getSelectedItemPosition()];
              if (!t.matches("[0-9]{4}-[12]") || (last != null && t.compareTo(last.term) < 0)) {
                semester.setError("Chọn kỳ hợp lệ, ví dụ 2025-1, từ kỳ học trước trở đi");
                semester.requestFocus();
                return;
              }
              try {
                String g =
                    st.equals("FINAL")
                        ? grade.getText().toString().trim().toUpperCase(Locale.ROOT)
                        : "";
                if (st.equals("FINAL")) {
                  if (g.matches("[0-9]+([.,][0-9]+)?"))
                    g = rules.convert(Double.parseDouble(g.replace(',', '.')), c.counted);
                  if (!Arrays.asList(letters).contains(g)) {
                    grade.setError("Chọn điểm chữ hoặc nhập điểm từ 0 đến 10");
                    grade.requestFocus();
                    return;
                  }
                }
                if (pending) dao().resolve(c.code, last.number, g, st, c.counted);
                else {
                  ExcelUtils.Book book = new ExcelUtils.Book();
                  book.get("KetQuaHocTap")
                      .add(new String[] {c.code, t, "" + (c.attempts.size() + 1), kind, g, st});
                  dao().merge(book, true);
                }
                host().settings.edit().putString("last_entry_term", t).apply();
                dialog.dismiss();
                refresh();
                com.google.android.material.snackbar.Snackbar.make(
                        body,
                        "Đã lưu kết quả · " + c.name,
                        com.google.android.material.snackbar.Snackbar.LENGTH_SHORT)
                    .setAnchorView(com.example.studymate.R.id.nav)
                    .show();
              } catch (IllegalArgumentException e) {
                grade.setError(e.getMessage());
              }
            });
  }
}
