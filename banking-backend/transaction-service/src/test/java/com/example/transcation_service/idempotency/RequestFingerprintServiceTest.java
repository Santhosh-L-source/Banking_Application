package com.example.transcation_service.idempotency;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class RequestFingerprintServiceTest {
 private final RequestFingerprintService service=new RequestFingerprintService();
 @Test void equivalentAmountsHaveIdenticalFingerprint() {
  String expected=service.fingerprint("TRANSFER",1L,2L,new BigDecimal("100"));
  for(String amount:new String[]{"100.0","100.00"}) assertEquals(expected,service.fingerprint("TRANSFER",1L,2L,new BigDecimal(amount)));
  assertNotEquals(expected,service.fingerprint("TRANSFER",1L,2L,new BigDecimal("101")));
 }
 @Test void invalidAmountsAndKeysAreRejected() {
  for(String key:new String[]{""," ","x".repeat(129),"a/b"}) assertThrows(IllegalArgumentException.class,()->service.validateKey(key));
  assertThrows(IllegalArgumentException.class,()->service.validateKey(null));
  for(String amount:new String[]{"0","-1","100000000000000000"}) assertThrows(IllegalArgumentException.class,()->service.fingerprint("DEPOSIT",null,1L,new BigDecimal(amount)));
  assertThrows(ArithmeticException.class,()->service.fingerprint("DEPOSIT",null,1L,new BigDecimal("0.001")));
 }
}
