package com.example.studymate.fragment;

import androidx.appcompat.app.AlertDialog;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

abstract class ExcelPage extends Page {
  static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
  private static final ExecutorService IO = Executors.newSingleThreadExecutor();

  interface Job<T> {
    T run() throws Exception;
  }

  <T> void work(Job<T> job, java.util.function.Consumer<T> done) {
    AlertDialog progress =
        new AlertDialog.Builder(requireContext())
            .setMessage("Đang xử lý tệp Excel…")
            .setCancelable(false)
            .show();
    android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    IO.execute(
        () -> {
          try {
            T result = job.run();
            ui.post(
                () -> {
                  if (progress.isShowing()) progress.dismiss();
                  if (isAdded() && getView() != null) done.accept(result);
                });
          } catch (Exception e) {
            ui.post(
                () -> {
                  if (progress.isShowing()) progress.dismiss();
                  if (isAdded() && getView() != null)
                    message("Không thể xử lý tệp. " + e.getMessage());
                });
          }
        });
  }

}
