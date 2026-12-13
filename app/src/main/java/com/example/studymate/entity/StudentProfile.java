package com.example.studymate.entity;

public class StudentProfile {
  private String name;
  private String major;
  private String cohort;
  private String total;
  private String counted;
  private String regulation;
  private String avatar;

  public StudentProfile(
      String name,
      String major,
      String cohort,
      String total,
      String counted,
      String regulation,
      String avatar) {
    this.name = name;
    this.major = major;
    this.cohort = cohort;
    this.total = total;
    this.counted = counted;
    this.regulation = regulation;
    this.avatar = avatar;
  }

  public String getName() {
    return name;
  }

  public void setName(String value) {
    name = value;
  }

  public String getMajor() {
    return major;
  }

  public void setMajor(String value) {
    major = value;
  }

  public String getCohort() {
    return cohort;
  }

  public void setCohort(String value) {
    cohort = value;
  }

  public String getTotal() {
    return total;
  }

  public void setTotal(String value) {
    total = value;
  }

  public String getCounted() {
    return counted;
  }

  public void setCounted(String value) {
    counted = value;
  }

  public String getRegulation() {
    return regulation;
  }

  public void setRegulation(String value) {
    regulation = value;
  }

  public String getAvatar() {
    return avatar;
  }

  public void setAvatar(String value) {
    avatar = value;
  }
}
