package com.example.legaltech;

public final class MatterIntakeService {
  public record MatterPlan(String bucket, String delivery, String followUp) {}
  private final InfraiClient.FlagGateway flags;
  public MatterIntakeService(InfraiClient.FlagGateway flags) { this.flags = flags; }
  public MatterPlan intake(String matterId, String userId) {
    try {
      String bucket = flags.value("legal-intake-experiment", userId, "control");
      String delivery = bucket.equals("guided") ? "signed-link-with-checklist" : "signed-link";
      String followUp = bucket.equals("guided") ? "remind-in-2-days" : "remind-in-5-days";
      return new MatterPlan(bucket, delivery, followUp);
    } catch (Exception e) { throw new IllegalStateException("matter " + matterId + " could not be assigned", e); }
  }
}
