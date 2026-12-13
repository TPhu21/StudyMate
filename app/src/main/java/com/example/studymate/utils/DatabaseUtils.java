package com.example.studymate.utils;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseUtils extends SQLiteOpenHelper {
  private static final String PERSONAL_LIMIT_COLUMN =
      "personal_limit INTEGER NOT NULL DEFAULT 0 CHECK(personal_limit IN (0,1))";

  public DatabaseUtils(Context context) {
    super(context, "studymate.db", null, 3);
  }

  @Override
  public void onConfigure(SQLiteDatabase db) {
    db.setForeignKeyConstraintsEnabled(true);
  }

  @Override
  public void onCreate(SQLiteDatabase db) {
    db.execSQL(
        "CREATE TABLE regulation(id TEXT PRIMARY KEY, highest INTEGER NOT NULL, include_failed"
            + " INTEGER NOT NULL)");
    db.execSQL("INSERT INTO regulation VALUES('HaUI 744 sửa đổi',1,0)");
    db.execSQL(
        "CREATE TABLE grade_scale(regulation_id TEXT REFERENCES regulation(id), letter TEXT,"
            + " minimum REAL, points REAL, PRIMARY KEY(regulation_id,letter))");
    for (int i = 0; i < GpaUtils.LETTERS.length; i++)
      db.execSQL(
          "INSERT INTO grade_scale VALUES('HaUI 744 sửa đổi',?,?,?)",
          new Object[] {GpaUtils.LETTERS[i], GpaUtils.MINIMUM[i], GpaUtils.POINTS[i]});
    db.execSQL(
        "CREATE TABLE student_profile(id INTEGER PRIMARY KEY CHECK(id=1), name TEXT NOT NULL, major"
            + " TEXT NOT NULL, cohort TEXT NOT NULL, total INTEGER NOT NULL CHECK(total>0), counted"
            + " INTEGER NOT NULL CHECK(counted BETWEEN 1 AND total), regulation_id TEXT NOT NULL"
            + " REFERENCES regulation(id), avatar TEXT NOT NULL DEFAULT '')");
    db.execSQL(
        "CREATE TABLE graduation_goal(id INTEGER PRIMARY KEY CHECK(id=1), target REAL NOT NULL"
            + " CHECK(target BETWEEN 2 AND 4), rank TEXT NOT NULL, deadline TEXT NOT NULL,"
            + " conditions TEXT NOT NULL,"
            + PERSONAL_LIMIT_COLUMN
            + ")");
    db.execSQL(
        "CREATE TABLE course(code TEXT PRIMARY KEY NOT NULL COLLATE NOCASE, name TEXT NOT NULL"
            + " CHECK(length(trim(name))>0), credits INTEGER NOT NULL CHECK(credits>0), counted"
            + " TEXT NOT NULL CHECK(counted IN ('YES','NO')))");
    db.execSQL("CREATE TABLE semester(code TEXT PRIMARY KEY NOT NULL)");
    db.execSQL(
        "CREATE TABLE course_attempt(course TEXT NOT NULL REFERENCES course(code) ON UPDATE CASCADE"
            + " ON DELETE CASCADE, term TEXT NOT NULL REFERENCES semester(code), number INTEGER NOT"
            + " NULL CHECK(number>0), kind TEXT NOT NULL CHECK(kind IN"
            + " ('FIRST','RETAKE','IMPROVEMENT')), grade TEXT NOT NULL, status TEXT NOT NULL"
            + " CHECK(status IN ('FINAL','PENDING','CANCELLED')), PRIMARY KEY(course,number))");
    db.execSQL(
        "CREATE TABLE study_plan(course TEXT NOT NULL REFERENCES course(code) ON UPDATE CASCADE ON"
            + " DELETE CASCADE, term TEXT NOT NULL REFERENCES semester(code), grade TEXT NOT NULL,"
            + " PRIMARY KEY(course,term))");
    createPlanner(db);
  }

  private void createPlanner(SQLiteDatabase db) {
    db.execSQL(
        "ALTER TABLE graduation_goal ADD COLUMN limit_percent INTEGER NOT NULL DEFAULT 0"
            + " CHECK(limit_percent BETWEEN 0 AND 100)");
    db.execSQL("UPDATE graduation_goal SET limit_percent=10 WHERE personal_limit=1");
    db.execSQL(
        "CREATE TABLE limit_choice(percent INTEGER PRIMARY KEY CHECK(percent BETWEEN 1 AND 100))");
    db.execSQL("INSERT INTO limit_choice VALUES(10)");
    db.execSQL(
        "CREATE TABLE task(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,due INTEGER NOT"
            + " NULL,done INTEGER NOT NULL DEFAULT 0,lead INTEGER NOT NULL DEFAULT -1)");
  }

  @Override
  public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    if (oldVersion < 2)
      db.execSQL("ALTER TABLE graduation_goal ADD COLUMN " + PERSONAL_LIMIT_COLUMN);
    if (oldVersion < 3) createPlanner(db);
  }
}
