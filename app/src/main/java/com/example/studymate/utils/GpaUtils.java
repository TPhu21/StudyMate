package com.example.studymate.utils;

import com.example.studymate.entity.*;
import java.util.*;

public final class GpaUtils {
  public static final String[] LETTERS = {"F", "D", "D+", "C", "C+", "B", "B+", "A"};
  public static final double[] MINIMUM = {0, 4, 4.7, 5.5, 6.2, 7, 7.7, 8.5},
      POINTS = {0, 1, 1.5, 2, 2.5, 3, 3.5, 4};
  public final boolean highest, includeFailed;
  private final Map<String, Double> scale = new LinkedHashMap<>();
  private final NavigableMap<Double, String> boundaries = new TreeMap<>();

  public GpaUtils(boolean highest, boolean includeFailed) {
    this.highest = highest;
    this.includeFailed = includeFailed;
  }

  public void addGrade(String letter, double minimum, double points) {
    scale.put(letter, points);
    boundaries.put(minimum, letter);
  }

  public double points(String grade) {
    if ("P".equals(grade)) return 1; // Pass-only marker, excluded from the GPA denominator.
    Double p = scale.get(grade);
    if (p == null) throw new IllegalArgumentException("Điểm chữ không hợp lệ: " + grade);
    return p;
  }

  public String convert(double score, boolean counted) {
    if (!Double.isFinite(score) || score < 0 || score > 10)
      throw new IllegalArgumentException("Điểm hệ 10 phải từ 0 đến 10");
    score = Math.round(score * 10) / 10.0;
    if (!counted) return score >= 5 ? "P" : "F";
    return boundaries.floorEntry(score).getValue();
  }

  public String effective(Course c, String term) {
    String chosen = "";
    for (CourseAttempt a : c.attempts)
      if (a.status.equals("FINAL") && (term == null || term.equals(a.term)))
        if (chosen.isEmpty() || !highest || points(a.grade) > points(chosen)) chosen = a.grade;
    return chosen;
  }

  public static class Stats {
    public int earned, denominator, failed, passed, ungraded;
    public double weighted;

    public double gpa() {
      return denominator == 0 ? Double.NaN : weighted / denominator;
    }
  }

  // Substitutions exist only in the simulation call. Each course contributes once.
  public Stats calculate(Collection<Course> courses, String term, Map<String, String> simulation) {
    Stats s = new Stats();
    for (Course c : courses) {
      String grade = effective(c, term), prediction = simulation.get(c.code);
      if (prediction != null && (grade.isEmpty() || !highest || points(prediction) > points(grade)))
        grade = prediction;
      if (grade.isEmpty()) {
        s.ungraded++;
        continue;
      }
      double p = points(grade);
      if (p > 0) {
        s.earned += c.credits;
        s.passed++;
      } else s.failed++;
      if (c.counted && (term != null || includeFailed || p > 0)) {
        s.denominator += c.credits;
        s.weighted += p * c.credits;
      }
    }
    return s;
  }
}
