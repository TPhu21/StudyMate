package com.example.studymate;

import android.content.SharedPreferences;
import android.os.Bundle;
import androidx.appcompat.app.*;
import androidx.core.view.*;
import androidx.fragment.app.Fragment;
import com.example.studymate.dao.StudyDao;
import com.example.studymate.fragment.*;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
  public StudyDao dao;
  public SharedPreferences settings;
  public static final int[] THEMES = {
    R.style.Theme_StudyMate,
    R.style.Theme_StudyMate_Green,
    R.style.Theme_StudyMate_Lavender,
    R.style.Theme_StudyMate_Orange
  };

  static final String OPEN_DEADLINE = "openDeadline";
  private String nextAction;
  public Bundle courseListState = new Bundle();

  @Override
  protected void onSaveInstanceState(Bundle state) {
    state.putBundle("courseListState", courseListState);
    super.onSaveInstanceState(state);
  }

  public void navigate(int tab, String action) {
    nextAction = action;
    ((BottomNavigationView) findViewById(R.id.nav)).setSelectedItemId(tab);
  }

  @Override
  protected void onCreate(Bundle state) {
    if (state != null && state.getBundle("courseListState") != null)
      courseListState = state.getBundle("courseListState");
    settings = getSharedPreferences("appearance", MODE_PRIVATE);
    getDelegate()
        .setLocalNightMode(
            settings.getBoolean("dark", false)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    setTheme(THEMES[settings.getInt("color", 0)]);
    super.onCreate(state);
    dao = new StudyDao(this);
    setContentView(R.layout.activity_main);
    boolean light =
        (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            != android.content.res.Configuration.UI_MODE_NIGHT_YES;
    WindowCompat.getInsetsController(getWindow(), findViewById(R.id.root))
        .setAppearanceLightStatusBars(light);
    ViewCompat.setOnApplyWindowInsetsListener(
        findViewById(R.id.root),
        (v, insets) -> {
          androidx.core.graphics.Insets b =
              insets.getInsets(
                  WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
          v.setPadding(b.left, b.top, b.right, b.bottom);
          return WindowInsetsCompat.CONSUMED;
        });
    BottomNavigationView nav = findViewById(R.id.nav);
    nav.setOnItemSelectedListener(
        item -> {
          int id = item.getItemId();
          Fragment page =
              id == R.id.courses
                  ? new CoursesPage()
                  : id == R.id.goal
                      ? new GoalPage()
                      : id == R.id.profile
                          ? new ProfilePage()
                          : id == R.id.deadline ? new TasksPage() : new HomePage();
          if (nextAction != null) {
            Bundle args = new Bundle();
            args.putString("action", nextAction);
            page.setArguments(args);
            nextAction = null;
          }
          getSupportFragmentManager().beginTransaction().replace(R.id.content, page).commit();
          return true;
        });
    if (state == null && !openDeadline(getIntent())) nav.setSelectedItemId(R.id.home);
  }

  @Override
  protected void onNewIntent(android.content.Intent intent) {
    super.onNewIntent(intent);
    openDeadline(intent);
  }

  private boolean openDeadline(android.content.Intent intent) {
    if (!intent.getBooleanExtra(OPEN_DEADLINE, false)) return false;
    intent.removeExtra(OPEN_DEADLINE);
    navigate(R.id.deadline, null);
    return true;
  }
}
