package com.example.transcation_service.idempotency;
import com.example.transcation_service.security.*;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.client.RestClient;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.http.MediaType;
import java.util.Date;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.junit.jupiter.api.Assertions.*;
class IdempotencySecurityTest {
 private static final String SECRET="01234567890123456789012345678901";
 private String token(String secret,long expiry,Long user) throws Exception {
  var claims=new JWTClaimsSet.Builder().subject("test-user").expirationTime(new Date(expiry));
  if(user!=null) claims.claim("userId",user);
  var jwt=new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),claims.build()); jwt.sign(new MACSigner(secret)); return jwt.serialize();
 }
 @Test void validTokenUsesAuthServicesRawSecret() throws Exception {
  assertEquals(1L,((Number)new SecurityConfig().jwtDecoder(SECRET).decode(token(SECRET,System.currentTimeMillis()+120000,1L)).getClaim("userId")).longValue());
 }
 @Test void expiredInvalidAndMissingIdentityAreRejected() throws Exception {
  var decoder=new SecurityConfig().jwtDecoder(SECRET);
  String expired=token(SECRET,System.currentTimeMillis()-120000,1L);
  String invalid=token("98765432109876543210987654321098",System.currentTimeMillis()+120000,1L);
  String noUser=token(SECRET,System.currentTimeMillis()+120000,null);
  for(String value:new String[]{expired,invalid,noUser,"invalid"}) assertThrows(JwtException.class,()->decoder.decode(value));
 }
 @Test void crossAccountOwnershipIsRejectedBeforeReplay() throws Exception {
  var builder=RestClient.builder(); var server=MockRestServiceServer.bindTo(builder).build();
  server.expect(requestTo("http://account-service/accounts/12")).andRespond(withSuccess("{\"id\":12,\"userId\":2,\"status\":\"Active\"}",MediaType.APPLICATION_JSON));
  var auth=new AccountAuthorization(builder,"http://account-service");
  var jwt=new SecurityConfig().jwtDecoder(SECRET).decode(token(SECRET,System.currentTimeMillis()+120000,1L));
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->auth.owner(12L,jwt)); server.verify();
 }
}
