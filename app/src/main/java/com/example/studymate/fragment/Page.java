package com.example.studymate.fragment;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.IdRes;
import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.example.studymate.*;
import com.example.studymate.dao.*;
import com.example.studymate.entity.*;
import com.example.studymate.utils.*;
import java.util.*;

public abstract class Page extends Fragment {
  protected View body;
  protected GpaUtils rules;

  protected MainActivity host() {
    return (MainActivity) requireActivity();
  }

  protected StudyDao dao() {
    return host().dao;
  }

  protected abstract int layout();

  protected abstract void render();

  protected void openAction(String action) {}

  @Override
  public void onViewCreated(View view, Bundle state) {
    super.onViewCreated(view, state);
    Bundle args = getArguments();
    if (args != null && args.containsKey("action")) {
      String action = args.getString("action");
      args.remove("action");
      openAction(action);
    }
  }

  @Override
  public View onCreateView(LayoutInflater inf, ViewGroup parent, Bundle state) {
    body = inf.inflate(layout(), parent, false);
    refresh();
    return body;
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    body = null;
  }

  protected void refresh() {
    rules = dao().rules();
    render();
  }

  protected <T extends View> T view(int id) {
    return body.findViewById(id);
  }

  protected void text(int id, CharSequence value) {
    ((TextView) view(id)).setText(value);
  }

  protected void bindClick(int id, Runnable action) {
    view(id).setOnClickListener(v -> action.run());
  }

  protected void label(LinearLayout parent, String value, int size) {
    TextView row = (TextView) getLayoutInflater().inflate(R.layout.text_row, parent, false);
    row.setText(value);
    row.setTextSize(size);
    parent.addView(row);
  }

  protected String profileLine(StudentProfile p) {
    List<String> parts = new ArrayList<>();
    if (!p.getMajor().isEmpty()) parts.add(p.getMajor());
    if (!p.getCohort().isEmpty()) parts.add(p.getCohort());
    return parts.isEmpty() ? "" : android.text.TextUtils.join(" · ", parts) + "\n";
  }

  protected void action(LinearLayout parent, String name, Runnable run) {
    Button button = (Button) getLayoutInflater().inflate(R.layout.outlined_action, parent, false);
    button.setText(name);
    button.setOnClickListener(v -> run.run());
    parent.addView(button);
  }

  protected void message(String s) {
    new AlertDialog.Builder(requireContext()).setMessage(s).setPositiveButton("Đóng", null).show();
  }

  protected void choose(String name, String[] options, java.util.function.IntConsumer callback) {
    new AlertDialog.Builder(requireContext())
        .setTitle(name)
        .setItems(options, (d, i) -> callback.accept(i))
        .show();
  }

  @SuppressLint("InflateParams") // AlertDialog attaches its content view.
  protected View dialogForm(@LayoutRes int layout, @IdRes int section) {
    View form = getLayoutInflater().inflate(layout, null);
    form.findViewById(section).setVisibility(View.VISIBLE);
    return form;
  }

  protected String input(View form, int id) {
    return ((EditText) form.findViewById(id)).getText().toString().trim();
  }

  protected void showForm(String heading, View form, Runnable save) {
    AlertDialog dialog =
        new AlertDialog.Builder(requireContext())
            .setTitle(heading)
            .setView(form)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xác nhận", null)
            .show();
    dialog
        .getButton(AlertDialog.BUTTON_POSITIVE)
        .setOnClickListener(
            v -> {
              try {
                save.run();
                dialog.dismiss();
                refresh();
              } catch (RuntimeException e) {
                message("Kiểm tra dữ liệu. " + e.getMessage());
              }
            });
  }

  protected static String fmt(double n) {
    return Double.isFinite(n) ? String.format(new Locale("vi", "VN"), "%.2f", n) : "—";
  }

  protected GpaUtils.Stats stats(List<Course> courses, String term, Map<String, String> scenario) {
    return rules.calculate(courses, term, scenario);
  }

  protected void bindAvatar(int id, StudentProfile profile) {
    ImageView image = view(id);
    if (profile == null || profile.getAvatar().isEmpty()) {
      image.setImageDrawable(null);
      image.setVisibility(View.GONE);
      return;
    }
    try {
      image.setImageURI(android.net.Uri.parse(profile.getAvatar()));
      image.setVisibility(View.VISIBLE);
    } catch (RuntimeException ignored) {
      image.setVisibility(View.GONE);
    }
  }
}
