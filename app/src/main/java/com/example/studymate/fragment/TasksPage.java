package com.example.studymate.fragment;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission;
import androidx.appcompat.app.AlertDialog;
import com.example.studymate.R;
import com.example.studymate.TaskReminder;
import java.util.*;

public class TasksPage extends Page {
  private enum Filter {
    ALL,
    UPCOMING,
    OVERDUE,
    DONE
  }

  private Filter filter = Filter.ALL;
  private LinearLayout list;
  private final ActivityResultLauncher<String> notificationPermission =
      registerForActivityResult(
          new RequestPermission(),
          granted -> {
            if (granted) {
              for (String[] row : dao().reminderTasks(System.currentTimeMillis())) {
                TaskReminder.schedule(requireContext(), row);
              }
            } else {
              Toast.makeText(
                      requireContext(),
                      "Đã lưu deadline. Bật thông báo trong cài đặt Android để nhận lời nhắc.",
                      Toast.LENGTH_LONG)
                  .show();
            }
          });

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    if (state != null) filter = Filter.valueOf(state.getString("taskFilter", Filter.ALL.name()));
  }

  @Override
  public void onSaveInstanceState(Bundle state) {
    super.onSaveInstanceState(state);
    state.putString("taskFilter", filter.name());
  }

  @Override
  protected int layout() {
    return R.layout.fragment_tasks;
  }

  @Override
  protected void render() {
    bindClick(R.id.addDeadline, () -> edit(null));
    Spinner filters = view(R.id.deadlineFilter);
    list = view(R.id.deadlineList);
    filters.setOnItemSelectedListener(null);
    filters.setSelection(filter.ordinal());
    filters.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(
              AdapterView<?> parent, android.view.View view, int position, long id) {
            filter = Filter.values()[position];
            renderList();
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });
    renderList();
  }

  @Override
  public void onResume() {
    super.onResume();
    renderList();
  }

  private void renderList() {
    list.removeAllViews();
    long now = System.currentTimeMillis();
    Calendar midnight = Calendar.getInstance();
    midnight.set(Calendar.HOUR_OF_DAY, 0);
    midnight.set(Calendar.MINUTE, 0);
    midnight.set(Calendar.SECOND, 0);
    midnight.set(Calendar.MILLISECOND, 0);
    midnight.add(Calendar.DATE, 1);
    String group = "";
    List<String[]> rows = dao().tasks();
    for (String[] r : rows) {
      long due = Long.parseLong(r[2]);
      boolean done = r[3].equals("1");
      boolean overdue = due < now;
      if ((filter == Filter.UPCOMING && (done || overdue))
          || (filter == Filter.OVERDUE && (done || !overdue))
          || (filter == Filter.DONE && !done)) continue;
      String section =
          done
              ? "Đã xong"
              : overdue ? "Quá hạn" : due < midnight.getTimeInMillis() ? "Hôm nay" : "Sắp tới";
      if (!group.equals(section)) {
        label(list, section, 20);
        group = section;
      }
      View line = getLayoutInflater().inflate(R.layout.deadline_item, list, false);
      CheckBox check = line.findViewById(R.id.deadlineDone);
      check.setContentDescription("Hoàn thành " + r[1]);
      check.setChecked(done);
      check.setOnCheckedChangeListener(
          (b, on) -> {
            dao().taskDone(r[0], on);
            r[3] = on ? "1" : "0";
            TaskReminder.schedule(requireContext(), r);
            renderList();
          });
      TextView item = line.findViewById(R.id.deadlineDetails);
      item.setText(
          getString(
              R.string.deadline_details,
              r[1],
              android.text.format.DateFormat.format("dd/MM/yyyy · HH:mm", due)));
      item.setOnClickListener(v -> edit(r));
      list.addView(line);
    }
    if (list.getChildCount() == 0) {
      label(
          list,
          filter == Filter.ALL ? "Chưa có deadline." : "Không có deadline trong mục này.",
          16);
    }
  }

  private void edit(String[] r) {
    View form = getLayoutInflater().inflate(R.layout.deadline_form, null);
    EditText title = form.findViewById(R.id.deadlineName);
    if (r != null) title.setText(r[1]);
    Calendar due = Calendar.getInstance();
    if (r != null) due.setTimeInMillis(Long.parseLong(r[2]));
    else due.add(Calendar.HOUR, 1);
    due.set(Calendar.SECOND, 0);
    due.set(Calendar.MILLISECOND, 0);
    Button day = form.findViewById(R.id.deadlineDay);
    Button time = form.findViewById(R.id.deadlineTime);
    Runnable refresh =
        () -> {
          day.setText(android.text.format.DateFormat.format("dd/MM/yyyy", due));
          time.setText(android.text.format.DateFormat.format("HH:mm", due));
        };
    refresh.run();
    day.setOnClickListener(
        v ->
            new DatePickerDialog(
                    requireContext(),
                    (d, y, m, n) -> {
                      due.set(y, m, n);
                      refresh.run();
                    },
                    due.get(Calendar.YEAR),
                    due.get(Calendar.MONTH),
                    due.get(Calendar.DAY_OF_MONTH))
                .show());
    time.setOnClickListener(
        v ->
            new TimePickerDialog(
                    requireContext(),
                    (d, h, m) -> {
                      due.set(Calendar.HOUR_OF_DAY, h);
                      due.set(Calendar.MINUTE, m);
                      refresh.run();
                    },
                    due.get(Calendar.HOUR_OF_DAY),
                    due.get(Calendar.MINUTE),
                    true)
                .show());
    Spinner remind = form.findViewById(R.id.deadlineReminder);
    int[] leads = {-1, 0, 60, 1440};
    if (r != null)
      for (int i = 0; i < leads.length; i++)
        if (leads[i] == Integer.parseInt(r[4])) remind.setSelection(i);
    AlertDialog.Builder b =
        new AlertDialog.Builder(requireContext())
            .setTitle(r == null ? "Thêm deadline" : "Sửa deadline")
            .setView(form)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null);
    if (r != null)
      b.setNeutralButton(
          "Xóa",
          (d, w) ->
              new AlertDialog.Builder(requireContext())
                  .setMessage("Xóa " + r[1] + "?")
                  .setNegativeButton("Giữ lại", null)
                  .setPositiveButton(
                      "Xóa",
                      (di, wi) -> {
                        r[3] = "1";
                        TaskReminder.schedule(requireContext(), r);
                        dao().deleteTask(r[0]);
                        renderList();
                      })
                  .show());
    AlertDialog dialog = b.show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              if (title.getText().toString().trim().isEmpty()) {
                title.setError("Điền tên việc học");
                return;
              }
              int lead = leads[remind.getSelectedItemPosition()];
              long id =
                  dao()
                      .saveTask(
                          r == null ? 0 : Long.parseLong(r[0]),
                          title.getText().toString(),
                          due.getTimeInMillis(),
                          lead);
              TaskReminder.schedule(requireContext(), dao().task(id));
              dialog.dismiss();
              renderList();
              if (lead >= 0
                  && Build.VERSION.SDK_INT >= 33
                  && requireContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                      != android.content.pm.PackageManager.PERMISSION_GRANTED)
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            });
  }
}
