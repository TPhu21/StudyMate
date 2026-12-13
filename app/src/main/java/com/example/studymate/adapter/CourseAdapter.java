package com.example.studymate.adapter;

import android.view.*;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.example.studymate.R;
import com.example.studymate.entity.Course;
import com.example.studymate.utils.GpaUtils;
import java.util.List;
import java.util.function.Consumer;

public class CourseAdapter extends RecyclerView.Adapter<CourseAdapter.Holder> {
  private final List<Course> courses;
  private final String term;
  private final GpaUtils rules;
  private final Consumer<Course> select, enterGrade;

  public CourseAdapter(
      List<Course> courses,
      String term,
      GpaUtils rules,
      Consumer<Course> select,
      Consumer<Course> enterGrade) {
    this.enterGrade = enterGrade;
    this.rules = rules;
    this.courses = courses;
    this.term = term;
    this.select = select;
  }

  public static class Holder extends RecyclerView.ViewHolder {
    final TextView title, meta, result, tile;

    Holder(View view) {
      super(view);
      tile = view.findViewById(R.id.gradeTile);
      title = view.findViewById(R.id.courseName);
      meta = view.findViewById(R.id.courseMeta);
      result = view.findViewById(R.id.courseResult);
    }
  }

  public int getItemCount() {
    return courses.size();
  }

  public Holder onCreateViewHolder(ViewGroup parent, int type) {
    return new Holder(
        LayoutInflater.from(parent.getContext()).inflate(R.layout.course_item, parent, false));
  }

  public void onBindViewHolder(Holder h, int index) {
    Course c = courses.get(index);
    String grade = rules.effective(c, term.isEmpty() ? null : term);
    String lastTerm =
        term.isEmpty() && !c.attempts.isEmpty() ? c.attempts.get(c.attempts.size() - 1).term : term;
    h.title.setText(c.name);
    android.content.res.Resources res = h.itemView.getResources();
    String meta =
        c.visibleCode().isEmpty()
            ? c.credits + " TC"
            : res.getString(R.string.course_meta, c.code, c.credits);
    h.meta.setText(lastTerm.isEmpty() ? meta : res.getString(R.string.course_term, meta, lastTerm));
    String status = grade.isEmpty() ? "Chưa có điểm" : grade.equals("F") ? "Chưa đạt" : "Đã đạt";
    h.result.setText(status);
    int textColor, fillColor;
    if (grade.isEmpty()) {
      textColor = R.color.grade_ungraded_text;
      fillColor = R.color.grade_ungraded_fill;
    } else if (grade.equals("F")) {
      textColor = R.color.grade_failed_text;
      fillColor = R.color.grade_failed_fill;
    } else if (c.counted && rules.points(grade) < 2) {
      textColor = R.color.grade_low_text;
      fillColor = R.color.grade_low_fill;
    } else {
      textColor = R.color.grade_passed_text;
      fillColor = R.color.grade_passed_fill;
    }
    h.tile.setBackgroundTintList(
        android.content.res.ColorStateList.valueOf(res.getColor(fillColor, null)));
    h.tile.setTextColor(res.getColor(textColor, null));
    h.tile.setText(grade.isEmpty() ? "—" : grade);
    android.view.View edit = h.itemView.findViewById(R.id.enterGrade);
    edit.setContentDescription("Nhập điểm " + c.name);
    edit.setOnClickListener(v -> enterGrade.accept(c));
    h.itemView.setOnClickListener(v -> select.accept(c));
  }
}
