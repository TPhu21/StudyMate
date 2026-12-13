package com.example.studymate.utils;

public final class GraduationUtils {
  public static final String[] RANKS = {"Trung bình", "Khá", "Giỏi", "Xuất sắc"};

  public static int retakeCredits(
      java.util.Collection<com.example.studymate.entity.Course> courses) {
    int credits = 0;
    for (com.example.studymate.entity.Course c : courses) {
      if (c.attempts.stream()
          .anyMatch(a -> "RETAKE".equals(a.kind) && !"CANCELLED".equals(a.status)))
        credits += c.credits;
    }
    return credits;
  }

  public static boolean exceedsLimit(int credits, int total, int percent) {
    return 100L * credits > (long) total * percent;
  }

  public static double threshold(String rank) {
    switch (rank) {
      case "Khá":
        return 2.5;
      case "Giỏi":
        return 3.2;
      case "Xuất sắc":
        return 3.6;
      default:
        return 2;
    }
  }

  public static double required(GpaUtils.Stats s, int total, double goal) {
    int left = total - s.denominator;
    if (left < 0)
      throw new IllegalArgumentException("Tín chỉ tính GPA trong hồ sơ thấp hơn dữ liệu thực tế");
    if (left == 0) return s.weighted >= goal * total ? 0 : Double.POSITIVE_INFINITY;
    return Math.max(0, (goal * total - s.weighted) / left);
  }
}
