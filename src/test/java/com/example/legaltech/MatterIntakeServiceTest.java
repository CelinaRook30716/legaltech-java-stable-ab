package com.example.legaltech;

public final class MatterIntakeServiceTest {
  public static void main(String[] args) {
    MatterIntakeService service = new MatterIntakeService((key, user, fallback) -> user.equals("student-7") ? "guided" : fallback);
    var first = service.intake("matter-1", "student-7");
    var second = service.intake("matter-2", "student-7");
    if (!first.equals(new MatterIntakeService.MatterPlan("guided", "signed-link-with-checklist", "remind-in-2-days"))) throw new AssertionError(first);
    if (!second.equals(first)) throw new AssertionError("assignment drifted");
    System.out.println("stable assignment test passed");
  }
}
