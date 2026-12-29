package com.example.transcation_service.idempotency;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
@Service
public class RequestFingerprintService {
 public String fingerprint(String operation, Long source, Long destination, BigDecimal amount) {
  if (amount==null || amount.signum()<=0 || amount.precision()-amount.scale()>17) throw new IllegalArgumentException("Invalid amount");
  String normalized=amount.setScale(2,RoundingMode.UNNECESSARY).toPlainString();
  String canonical=operation+"|"+source+"|"+destination+"|"+normalized+"|INR";
  try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8))); }
  catch(java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 unavailable",ex); }
 }
 public void validateKey(String key) {
  if(key==null || !key.matches("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}")) throw new IllegalArgumentException("A valid Idempotency-Key of 1 to 128 characters is required");
 }
}
