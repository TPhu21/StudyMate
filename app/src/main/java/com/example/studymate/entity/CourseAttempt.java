package com.example.studymate.entity;

public class CourseAttempt {
  public final String term, kind, grade, status;
  public final int number;

  public CourseAttempt(String term, int number, String kind, String grade, String status) {
    this.term = term;
    this.number = number;
    this.kind = kind;
    this.grade = grade;
    this.status = status;
  }
}
