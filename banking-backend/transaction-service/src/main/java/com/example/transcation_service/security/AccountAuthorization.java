package com.example.transcation_service.security;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.AccessDeniedException;
@Service
public class AccountAuthorization {
 private final RestClient client; private final String url;
 public record Account(Long id,Long userId,String accountNumber,String status) {}
 public AccountAuthorization(RestClient.Builder builder,@Value("${services.account.url}") String url) { client=builder.build(); this.url=url; }
 public Long user(Jwt jwt) {
  try { Long id=Long.valueOf(jwt.getClaim("userId").toString()); if(id<=0) throw new IllegalArgumentException(); return id; }
  catch(RuntimeException ex) { throw new AccessDeniedException("Verified user identity required"); }
 }
 public Account get(Long id,Jwt jwt) {
  if(id==null || id<=0) throw new IllegalArgumentException("Valid account ID required");
  return client.get().uri(url+"/accounts/{id}",id).headers(h -> h.setBearerAuth(jwt.getTokenValue())).retrieve().body(Account.class);
 }
 public void owner(Long id,Jwt jwt) {
  Account account=get(id,jwt);
  if(account==null || !user(jwt).equals(account.userId())) throw new AccessDeniedException("Account access denied");
 }
 public void financialOwner(Long id,Jwt jwt) {
  Account account=get(id,jwt);
  if(account==null || !user(jwt).equals(account.userId())) throw new AccessDeniedException("Account access denied");
  if(!"ACTIVE".equalsIgnoreCase(account.status())) throw new IllegalArgumentException("Account must be active");
 }
 public Long destination(Long id,String number,Jwt jwt) {
  Account a;
  if(number!=null && !number.isBlank()) {
   a=client.get().uri(url+"/accounts/number/{number}",number.trim()).headers(h -> h.setBearerAuth(jwt.getTokenValue())).retrieve().body(Account.class);
   if(id!=null && (a==null || !id.equals(a.id()))) throw new IllegalArgumentException("Conflicting destination");
  } else a=get(id,jwt);
  if(a==null || !"ACTIVE".equalsIgnoreCase(a.status())) throw new IllegalArgumentException("Destination unavailable");
  return a.id();
 }
}
