package com.example.studymate;

import static org.junit.Assert.*;

import com.example.studymate.entity.*;
import com.example.studymate.utils.*;
import java.util.*;
import org.junit.Test;

public class AcademicTest {
  GpaUtils rules = new GpaUtils(true, false);

  @org.junit.Before
  public void loadScale() {
    for (int i = 0; i < GpaUtils.LETTERS.length; i++)
      rules.addGrade(GpaUtils.LETTERS[i], GpaUtils.MINIMUM[i], GpaUtils.POINTS[i]);
  }

  Course c = new Course("IT", "Android", 3, true);

  void add(String term, String grade, String status) {
    c.attempts.add(new CourseAttempt(term, c.attempts.size() + 1, "FIRST", grade, status));
  }

  GpaUtils.Stats stats(String term) {
    return rules.calculate(Collections.singletonList(c), term, Collections.emptyMap());
  }

  @Test
  public void personalAndReferenceLimits() {
    c.attempts.add(new CourseAttempt("2025-1", 1, "FIRST", "F", "FINAL"));
    c.attempts.add(new CourseAttempt("2025-2", 2, "RETAKE", "F", "FINAL"));
    c.attempts.add(new CourseAttempt("2026-1", 3, "RETAKE", "B", "FINAL"));
    Course other = new Course("MA", "Toán", 5, true);
    other.attempts.add(new CourseAttempt("2025-2", 2, "IMPROVEMENT", "A", "FINAL"));
    other.attempts.add(new CourseAttempt("2026-1", 3, "RETAKE", "", "CANCELLED"));
    assertEquals(3, GraduationUtils.retakeCredits(Arrays.asList(c, other)));
    assertFalse(GraduationUtils.exceedsLimit(12, 120, 10));
    assertTrue(GraduationUtils.exceedsLimit(13, 120, 10));
    assertFalse(GraduationUtils.exceedsLimit(6, 120, 5));
    assertTrue(GraduationUtils.exceedsLimit(7, 120, 5));
  }

  @Test
  public void emptyAndPending() {
    assertTrue(Double.isNaN(stats(null).gpa()));
    add("2025-1", "", "PENDING");
    assertEquals(0, stats(null).failed);
  }

  @Test
  public void failureThenRetake() {
    add("2025-1", "F", "FINAL");
    assertEquals(1, stats(null).failed);
    assertEquals(0, stats(null).denominator);
    assertEquals(0, stats("2025-1").gpa(), 0);
    add("2025-2", "B", "FINAL");
    assertEquals(3, stats(null).earned);
    assertEquals(3, stats(null).gpa(), 0);
  }

  @Test
  public void improvementAndLowerResult() {
    add("2025-1", "C", "FINAL");
    add("2025-2", "A", "FINAL");
    add("2026-1", "D", "FINAL");
    assertEquals(4, stats(null).gpa(), 0);
    assertEquals(1, stats("2026-1").gpa(), 0);
    assertEquals(3, stats(null).denominator);
  }

  @Test
  public void weightedAndUncounted() {
    add("2025-1", "B", "FINAL");
    Course other = new Course("X", "X", 1, true);
    other.attempts.add(new CourseAttempt("2025-1", 1, "FIRST", "A", "FINAL"));
    Course pe = new Course("PE", "GDTC", 2, false);
    pe.attempts.add(new CourseAttempt("2025-1", 1, "FIRST", "P", "FINAL"));
    GpaUtils.Stats s = rules.calculate(Arrays.asList(c, other, pe), null, Collections.emptyMap());
    assertEquals(3.25, s.gpa(), 0);
    assertEquals(6, s.earned);
  }

  @Test
  public void simulationIsTemporary() {
    add("2025-1", "C", "FINAL");
    assertEquals(
        4,
        rules
            .calculate(Collections.singletonList(c), null, Collections.singletonMap("IT", "A"))
            .gpa(),
        0);
    assertEquals(2, stats(null).gpa(), 0);
  }

  @Test
  public void goalBounds() {
    add("2025-1", "C", "FINAL");
    assertEquals(3, GraduationUtils.required(stats(null), 6, 2.5), 0);
    assertTrue(GraduationUtils.required(stats(null), 4, 3.5) > 4);
    assertTrue(Double.isInfinite(GraduationUtils.required(stats(null), 3, 3)));
  }

  @Test
  public void scale() {
    assertEquals("B+", rules.convert(7.65, true));
    assertEquals("F", rules.convert(3.9, true));
    assertEquals("P", rules.convert(5, false));
    assertThrows(IllegalArgumentException.class, () -> rules.convert(11, true));
    assertThrows(IllegalArgumentException.class, () -> rules.points("Q"));
  }
}
