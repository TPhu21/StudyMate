package com.example.studymate.entity;

public class StudyPlan {
  private String course;
  private String term;
  private String grade;

  public StudyPlan(String course, String term, String grade) {
    this.course = course;
    this.term = term;
    this.grade = grade;
  }

  public String getCourse() {
    return course;
  }

  public void setCourse(String value) {
    course = value;
  }

  public String getTerm() {
    return term;
  }

  public void setTerm(String value) {
    term = value;
  }

  public String getGrade() {
    return grade;
  }

  public void setGrade(String value) {
    grade = value;
  }
}
