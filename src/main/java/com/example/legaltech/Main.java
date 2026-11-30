package com.example.legaltech;

public final class Main {
  public static void main(String[] args) throws Exception {
    if (args.length < 2) throw new IllegalArgumentException("usage: Main <matter-id> <user-id>");
    InfraiClient client = new InfraiClient("https://api.infrai.cc");
    MatterIntakeService service = new MatterIntakeService(client::flagValue);
    System.out.println(service.intake(args[0], args[1]));
  }
}
