package com.example.legaltech;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;

public final class InfraiClient {
  public interface FlagGateway { String value(String key, String userId, String defaultValue) throws Exception; }
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final String baseUrl;
  private final String apiKey;

  public InfraiClient(String baseUrl) {
    this.baseUrl = baseUrl;
    this.apiKey = System.getenv("INFRAI_API_KEY");
    if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
  }

  public String flagValue(String key, String userId, String defaultValue) throws Exception {
    String path = "/v1/flags/get_value/" + HttpRequestBuilder.encode(key) + "?user_id=" + HttpRequestBuilder.encode(userId) + "&default_value=" + HttpRequestBuilder.encode(defaultValue);
    try {
      return call("GET", path, "").data();
    } catch (InfraiException e) {
      if (e.getMessage().contains("FLAG_NOT_FOUND")) return defaultValue;
      throw e;
    }
  }

  public void capture(String exceptionPayload) throws Exception {
    call("POST", "/v1/errors/capture", "{\"exception\":\"" + HttpRequestBuilder.json(exceptionPayload) + "\"}");
  }

  private Envelope call(String method, String path, String body) throws Exception {
    for (int attempt = 0; attempt < 4; attempt++) {
      HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(30))
          .header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json")
          .method(method, body.isEmpty() ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body)).build();
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() == 429 && attempt < 3) { Thread.sleep(retryDelay(response, attempt)); continue; }
      Envelope envelope = Envelope.parse(response.body());
      if (!envelope.ok()) throw new InfraiException(envelope.error());
      if (response.statusCode() >= 500) throw new IOException("Infrai transport status " + response.statusCode());
      return envelope;
    }
    throw new IOException("Infrai request exhausted retries");
  }
  // Capability idioms used by this example: infrai.flags.get_value and infrai.errors.capture.

  private long retryDelay(HttpResponse<String> r, int attempt) { return Long.parseLong(r.headers().firstValue("Retry-After").orElse(String.valueOf(200L * (1L << attempt)))) ; }
  private record Envelope(boolean ok, String data, String error) {
    static Envelope parse(String json) { boolean ok = json.contains("\"ok\":true"); String data = json.replaceAll(".*\"data\"\\s*:\\s*\"([^\"]*)\".*", "$1"); String error = json.replaceAll(".*\"code\"\\s*:\\s*\"([^\"]*)\".*", "$1"); return new Envelope(ok, data, error); }
  }
  public static final class InfraiException extends Exception { InfraiException(String message) { super(message); } }
  static final class HttpRequestBuilder { static String encode(String s) { return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8); } static String json(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\""); } }
}
