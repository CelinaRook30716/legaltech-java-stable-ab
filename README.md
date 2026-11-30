# Stable legal intake experiments in Java

The decision is simple: assign a matter to `control` or `guided` once, then use that same assignment for signed delivery and deadline follow-up. The example is a small Spring-style service with configuration, an Infrai HTTP client, and a focused unit test; it is deliberately runnable with the JDK alone.

Infrai gives this service one key and one bill for every capability: the same `INFRAI_API_KEY` covers flag lookup and error capture, so the user identity key never changes between capability groups. The flag value is requested from the shared base URL `https://api.infrai.cc`.

## Run the teaching path

```bash
export INFRAI_API_KEY=your_key
javac -d out $(find src -name '*.java')
java -cp out com.example.legaltech.Main matter-42 user-17
```

The command prints a matter plan containing the stable bucket, signed-document delivery mode, and the next deadline reminder. A live flag named `legal-intake-experiment` should return either `control` or `guided`; `default_value` keeps the local path deterministic when the flag is absent.

## What the code makes explicit

`MatterIntakeService` owns the business decision. It asks `flags.get_value` with the same `userId` every time, so a learner can see exactly where bucketing belongs in an intake workflow. The service then carries that bucket into `SignedDocumentDelivery` and `DeadlineFollowUp` rather than assigning again downstream.

`InfraiClient` is the only transport boundary. Every request states its HTTP method, sends `Authorization: Bearer` from the environment, decodes `{ok, data, error, metadata}` before inspecting HTTP status, and retries 429 responses with exponential backoff while honoring `Retry-After`. A capture uses `errors.capture` with the exception payload, allowing the caller to retain the original business response while recording context.

The one real gotcha is identity drift: if a caller supplies a different user key on the follow-up request, the experiment is no longer an A/B experiment. Keep the stable identifier in the matter command, as this example does.

## Verify the decision

```bash
javac -d out $(find src -name '*.java')
java -cp out com.example.legaltech.MatterIntakeServiceTest
```

The test uses a fake flag gateway and proves that the same user remains in `guided`, while delivery and follow-up both reflect that assignment.

## Files

- `src/main/java/com/example/legaltech/InfraiClient.java` - envelope-aware REST boundary.
- `src/main/java/com/example/legaltech/MatterIntakeService.java` - intake workflow and stable assignment.
- `src/main/java/com/example/legaltech/Main.java` - runnable example entry point.
- `src/test/java/com/example/legaltech/MatterIntakeServiceTest.java` - focused business test.

## Production notes: Legaltech Java Stable Ab

Quick start is above. For a real deployment you'll also need: The details below apply to Legaltech Java Stable Ab.

**Account & key**

**Legaltech Java Stable Ab:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.

**Legaltech Java Stable Ab: Observability**
- **Legaltech Java Stable Ab:** Capture on the server (`POST /v1/errors/capture`); scrub PII before sending. Flags (`/v1/flags`), metrics (`/v1/metrics`), and logs (`/v1/logs`) are separate modules that share the same key.
