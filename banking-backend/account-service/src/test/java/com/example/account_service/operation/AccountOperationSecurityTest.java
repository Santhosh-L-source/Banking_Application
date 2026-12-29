package com.example.account_service.operation;

import com.example.account_service.entity.Account;
import com.example.account_service.repository.AccountRepository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.Date;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

@SpringBootTest(properties={"eureka.client.enabled=false", "account.internal.service-key=test-only-account-service-key-32-chars"})
@AutoConfigureMockMvc
class AccountOperationSecurityTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired org.springframework.security.oauth2.jwt.JwtDecoder decoder;
 @Value("${banking.jwt.secret}") String secret;
 @MockitoBean AccountOperationService service; @MockitoBean AccountOperationRepository operations; @MockitoBean AccountRepository accounts;
 private String jwt(long user,long expiry,String signingKey) throws Exception {
  var claims=new JWTClaimsSet.Builder().subject("user"+user).claim("userId",user).expirationTime(new Date(expiry)).build();
  var token=new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),claims);token.sign(new MACSigner(signingKey));return token.serialize();
 }
 private String valid(long uid)throws Exception{return jwt(uid,System.currentTimeMillis()+120000,secret);}
 private String key(){return "test-only-account-service-key-32-chars";}
 private String body(long actor,long source){return "{\"operationId\":\"op1\",\"transactionReference\":\"txn1\",\"operationType\":\"WITHDRAWAL\",\"actorId\":\""+actor+"\",\"sourceAccountId\":"+source+",\"amount\":100.00}";}
 private Account account(long id,long owner){Account a=new Account();a.setId(id);a.setUserId(owner);a.setStatus("ACTIVE");return a;}
 @Test void missingInvalidServiceKeyAndMissingJwtRejectedBeforeExecution()throws Exception{
  for(String k:new String[]{null,"wrong"}){var req=post("/internal/accounts/operations").contentType(MediaType.APPLICATION_JSON).content(body(1,10));if(k!=null)req.header("X-Internal-Service-Key",k);mvc.perform(req.header("Authorization","Bearer "+valid(1))).andExpect(status().isForbidden());}
  mvc.perform(post("/internal/accounts/operations").header("X-Internal-Service-Key",key()).contentType(MediaType.APPLICATION_JSON).content(body(1,10))).andExpect(status().isUnauthorized());
  verifyNoInteractions(service);
 }
 @Test void invalidAndExpiredJwtAreRejected()throws Exception{
  String bad=jwt(1,System.currentTimeMillis()+120000,"xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx");String expired=jwt(1,System.currentTimeMillis()-10000,secret);
  for(String token:new String[]{bad,expired,"malformed"}) mvc.perform(post("/internal/accounts/operations").header("X-Internal-Service-Key",key()).header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).content(body(1,10))).andExpect(status().isUnauthorized());
  verifyNoInteractions(service);
 }
 @Test void authorizedCustomerPassesAndForeignAccountDenied()throws Exception{
  when(accounts.findById(10L)).thenReturn(Optional.of(account(10,1)));
  when(service.execute(any())).thenReturn(new AccountOperationResponse("op1","txn1",AccountOperationType.WITHDRAWAL,AccountOperationStatus.APPLIED,new BigDecimal("100.00"),10L,null,"APPLIED:op1",null,null));
  mvc.perform(post("/internal/accounts/operations").header("X-Internal-Service-Key",key()).header("Authorization","Bearer "+valid(1)).contentType(MediaType.APPLICATION_JSON).content(body(1,10))).andExpect(status().isOk());
  mvc.perform(post("/internal/accounts/operations").header("X-Internal-Service-Key",key()).header("Authorization","Bearer "+valid(2)).contentType(MediaType.APPLICATION_JSON).content(body(2,10))).andExpect(status().isForbidden());
  verify(service,times(1)).execute(any());
 }
 @Test void legacyMutationPathsAreGoneAndJwtDecoderRejectsBadClaims()throws Exception{
  for(String path:new String[]{"/accounts/10/credit?amount=1","/accounts/10/debit?amount=1","/accounts/transfer?fromAccountId=10&toAccountNumber=20&amount=1"}) mvc.perform(post(path).header("Authorization","Bearer "+valid(1))).andExpect(status().isMethodNotAllowed());
  
  org.junit.jupiter.api.Assertions.assertThrows(org.springframework.security.oauth2.jwt.JwtException.class,()->decoder.decode(jwtWithoutIdentity()));
 }
 private String jwtWithoutIdentity()throws Exception {var c=new JWTClaimsSet.Builder().subject("x").expirationTime(new Date(System.currentTimeMillis()+60000)).build();var t=new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),c);t.sign(new MACSigner(secret));return t.serialize();}
}
