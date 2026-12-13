package com.example.studymate.entity;

public class GraduationGoal {
  private String target;
  private String rank;
  private String deadline;
  private String conditions;
  private final int personalLimit;

  public boolean tracksPersonalLimit() {
    return personalLimit > 0;
  }

  public int limitPercent() {
    return personalLimit;
  }

  public GraduationGoal(
      String target, String rank, String deadline, String conditions, int personalLimit) {
    this.personalLimit = personalLimit;
    this.target = target;
    this.rank = rank;
    this.deadline = deadline;
    this.conditions = conditions;
  }

  public String getTarget() {
    return target;
  }

  public void setTarget(String value) {
    target = value;
  }

  public String getRank() {
    return rank;
  }

  public void setRank(String value) {
    rank = value;
  }

  public String getDeadline() {
    return deadline;
  }

  public void setDeadline(String value) {
    deadline = value;
  }

  public String getConditions() {
    return conditions;
  }

  public void setConditions(String value) {
    conditions = value;
  }
}
