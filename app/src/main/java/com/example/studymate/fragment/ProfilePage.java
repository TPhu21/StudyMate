package com.example.studymate.fragment;

import android.content.*;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts.*;
import androidx.appcompat.widget.SwitchCompat;
import com.example.studymate.R;
import com.example.studymate.dao.*;
import com.example.studymate.entity.StudentProfile;
import com.example.studymate.utils.*;
import java.io.*;

public class ProfilePage extends ExcelPage {
  final ActivityResultLauncher<String[]> photo =
      registerForActivityResult(
          new OpenDocument(),
          uri -> {
            if (uri != null)
              try {
                requireContext()
                    .getContentResolver()
                    .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                dao().avatar(uri.toString());
                refresh();
              } catch (RuntimeException e) {
                message("Không lưu được ảnh: " + e.getMessage());
              }
          });
  final ActivityResultLauncher<String> template =
      registerForActivityResult(new CreateDocument(XLSX), uri -> write(uri, true));
  final ActivityResultLauncher<String> export =
      registerForActivityResult(new CreateDocument(XLSX), uri -> write(uri, false));

  void write(Uri uri, boolean blank) {
    if (uri == null) return;
    StudyDao d = dao();
    ContentResolver resolver = requireContext().getContentResolver();
    work(
        () -> {
          ExcelUtils.Book b = blank ? new ExcelUtils.Book() : d.exportBook();
          try (OutputStream out = resolver.openOutputStream(uri, "wt")) {
            ExcelUtils.write(out, b);
          }
          return true;
        },
        ok -> message("Đã lưu tệp Excel."));
  }

  private void edit(StudentProfile p) {
    View form = getLayoutInflater().inflate(R.layout.profile_form, null);
    if (p != null) {
      ((EditText) form.findViewById(R.id.profileName)).setText(p.getName());
      ((EditText) form.findViewById(R.id.profileMajor)).setText(p.getMajor());
      ((EditText) form.findViewById(R.id.profileCohort)).setText(p.getCohort());
      ((EditText) form.findViewById(R.id.profileTotal)).setText(p.getTotal());
      if (!p.getTotal().equals(p.getCounted())) {
        ((EditText) form.findViewById(R.id.profileCounted)).setText(p.getCounted());
      }
    }
    showForm(
        "Hồ sơ sinh viên",
        form,
        () ->
            dao()
                .profile(
                    new String[] {
                      input(form, R.id.profileName),
                      input(form, R.id.profileMajor),
                      input(form, R.id.profileCohort),
                      input(form, R.id.profileTotal),
                      input(form, R.id.profileCounted)
                    }));
  }

  @Override
  protected int layout() {
    return R.layout.fragment_profile;
  }

  @Override
  protected void render() {
    StudentProfile p = dao().profile();
    text(R.id.profileHeading, p == null ? "Thiết lập hồ sơ" : p.getName());
    int profileVisibility = p == null ? View.GONE : View.VISIBLE;
    view(R.id.profileDetails).setVisibility(profileVisibility);
    view(R.id.selectAvatar).setVisibility(profileVisibility);
    bindAvatar(R.id.profileAvatar, p);
    if (p != null) {
      text(
          R.id.profileDetails,
          profileLine(p)
              + p.getTotal()
              + " tín chỉ tốt nghiệp · "
              + p.getCounted()
              + " tín chỉ GPA");
    }
    bindClick(R.id.selectAvatar, () -> photo.launch(new String[] {"image/*"}));
    bindClick(R.id.editProfile, () -> edit(p));
    bindClick(
        R.id.policyReference,
        () ->
            message("744/QĐ-ĐHCN, sửa đổi 666/2023. Đối chiếu phạm vi áp dụng với khóa của bạn."));
    String[] colors = {"Academic Blue", "Soft Green", "Lavender", "Warm Orange"};
    text(R.id.themeColor, "Màu chủ đề · " + colors[host().settings.getInt("color", 0)]);
    bindClick(
        R.id.themeColor,
        () ->
            choose(
                "Màu chủ đề",
                colors,
                i -> {
                  host().settings.edit().putInt("color", i).apply();
                  host().recreate();
                }));
    SwitchCompat dark = view(R.id.darkMode);
    dark.setOnCheckedChangeListener(null);
    dark.setChecked(host().settings.getBoolean("dark", false));
    dark.setOnCheckedChangeListener(
        (b, on) -> {
          host().settings.edit().putBoolean("dark", on).apply();
          host().recreate();
        });
    bindClick(R.id.downloadTemplate, () -> template.launch("StudyMate_Template_v1.xlsx"));
    bindClick(R.id.exportExcel, () -> export.launch("StudyMate_Export.xlsx"));
  }
}
