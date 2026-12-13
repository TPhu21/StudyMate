package com.example.studymate.entity;

import java.util.ArrayList;
import java.util.List;

public class Course {
  public final String code, name;
  public final int credits;
  public final boolean counted;
  public final List<CourseAttempt> attempts = new ArrayList<>();

  public Course(String code, String name, int credits, boolean counted) {
    this.code = code;
    this.name = name;
    this.credits = credits;
    this.counted = counted;
  }

  // Tilde is reserved for workbook links and never occurs in a student-entered code.
  public static boolean isInternalKey(String key) {
    return key.matches("~[a-f0-9]{32}");
  }

  public String visibleCode() {
    return isInternalKey(code) ? "" : code;
  }

  @Override
  public String toString() {
    return visibleCode().isEmpty() ? name : code + " · " + name;
  }
}
