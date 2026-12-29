package com.example.transcation_service.idempotency;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import java.time.Duration;
/** Bounded HTTP waits; no application-level retries of unprotected account effects. */
public final class AccountRequestFactory {
 private AccountRequestFactory() {}
 public static JdkClientHttpRequestFactory create() {
  var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
  factory.setReadTimeout(Duration.ofSeconds(10)); return factory;
 }
}
