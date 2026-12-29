package com.example.transcation_service.idempotency;
import com.example.transcation_service.entity.Transcation;
import com.example.transcation_service.repository.TranscationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
@Testcontainers(disabledWithoutDocker=true)
@org.springframework.test.annotation.DirtiesContext(classMode=org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=create","eureka.client.enabled=false","banking.jwt.secret=test-only-secret-with-at-least-32-bytes"})
class IdempotencyConcurrencyTest {
 @Container static final MySQLContainer<?> mysql=new MySQLContainer<>("mysql:8.0.36");
 @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
  r.add("spring.datasource.url",mysql::getJdbcUrl); r.add("spring.datasource.username",mysql::getUsername); r.add("spring.datasource.password",mysql::getPassword);
 }
 @Autowired IdempotencyService service;
 @Autowired IdempotencyRepository records;
 @Autowired TranscationRepository transactions;
 @org.junit.jupiter.api.BeforeEach void clear() { records.deleteAll(); transactions.deleteAll(); }
 @Test void tenConcurrentDuplicatesHaveOneFinancialEffectAndOneRecord() throws Exception {
  AtomicInteger effects=new AtomicInteger(); CountDownLatch start=new CountDownLatch(1);
  try(var pool=Executors.newFixedThreadPool(10)) {
   var futures=new java.util.ArrayList<Future<?>>();
   for(int i=0;i<10;i++) futures.add(pool.submit(()->{start.await(); return service.execute(1L,"DEPOSIT","concurrent","fp",()->{},()->{
    effects.incrementAndGet(); Transcation t=new Transcation(); t.setAmount(new BigDecimal("100.00")); t.setType("DEPOSIT"); t.setStatus("SUCCESS"); t.setCreatedAt(LocalDateTime.now()); return transactions.saveAndFlush(t);
   });}));
   start.countDown(); for(var future:futures) future.get(30,TimeUnit.SECONDS);
  }
  assertEquals(1,effects.get()); assertEquals(1,records.count()); assertEquals(1,transactions.count());
  service.execute(1L,"DEPOSIT","concurrent","fp",()->{},()->{fail("Duplicate executed"); return null;});
  assertThrows(IdempotencyConflictException.class,()->service.execute(1L,"DEPOSIT","concurrent","changed",()->{},()->null));
 }
 @Test void differentUsersAreScopedAndReconstructedServiceDoesNotRepeatUnknownOutcome() {
  AtomicInteger effects=new AtomicInteger();
  for(long user:new long[]{7L,8L}) service.execute(user,"DEPOSIT","shared","fp",()->{},()->{effects.incrementAndGet(); throw new org.springframework.web.client.ResourceAccessException("timeout");});
  assertEquals(2,records.count()); assertEquals(2,effects.get());
  var restarted=new IdempotencyService(records,transactions,manager);
  restarted.execute(7L,"DEPOSIT","shared","fp",()->{},()->{fail("Unknown operation repeated"); return null;});
  assertEquals(IdempotencyStatus.UNKNOWN,records.findByUserIdAndOperationTypeAndRequestKey(7L,"DEPOSIT","shared").orElseThrow().getStatus());
 }
 @Autowired org.springframework.transaction.PlatformTransactionManager manager;
 @Autowired javax.sql.DataSource dataSource;
 @Test void manualMigrationEnforcesUniqueScope() {
  var jdbc=new org.springframework.jdbc.core.JdbcTemplate(dataSource);
  jdbc.execute("DROP TABLE idempotency_records"); // Disposable container database only.
  new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
    new org.springframework.core.io.FileSystemResource("database/migrations/V002__idempotency_records.sql")).execute(dataSource);
  String insert="INSERT INTO idempotency_records(user_id,operation_type,request_key,fingerprint,status,created_at,updated_at) VALUES(?,?,?,?,?,CURRENT_TIMESTAMP(6),CURRENT_TIMESTAMP(6))";
  jdbc.update(insert,1,"DEPOSIT","key","fp","PROCESSING");
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update(insert,1,"DEPOSIT","key","fp","PROCESSING"));
  jdbc.update(insert,2,"DEPOSIT","key","fp","PROCESSING");
  jdbc.update(insert,1,"WITHDRAW","key","fp","PROCESSING");
  assertEquals(3,records.count());
 }
 @Test void applicationContextsRestartAgainstSameDatabaseWithoutRepeatingEffect() throws Exception {
  AtomicInteger effects=new AtomicInteger();
  for(int boot=0;boot<2;boot++) {
   try(var context=new org.springframework.boot.builder.SpringApplicationBuilder(com.example.transcation_service.TranscationServiceApplication.class)
    .run("--server.port=0","--services.account.url=http://127.0.0.1:1","--spring.datasource.url="+mysql.getJdbcUrl(),
         "--spring.datasource.username="+mysql.getUsername(),"--spring.datasource.password="+mysql.getPassword(),
         "--spring.jpa.hibernate.ddl-auto=validate","--eureka.client.enabled=false",
         "--banking.jwt.secret=test-only-secret-with-at-least-32-bytes")) {
    int port=context.getEnvironment().getRequiredProperty("local.server.port",Integer.class);
    assertHttpRejections(port);
    context.getBean(IdempotencyService.class).execute(9L,"DEPOSIT","restart","fp",()->{},()->{
     effects.incrementAndGet(); throw new org.springframework.web.client.ResourceAccessException("lost response");
    });
   }
  }
  assertEquals(1,effects.get());
 }
 private void assertHttpRejections(int port) throws Exception {
  var client=java.net.http.HttpClient.newHttpClient();
  String secret="test-only-secret-with-at-least-32-bytes";
  var claims=new com.nimbusds.jwt.JWTClaimsSet.Builder().subject("test-user").claim("userId",9L).expirationTime(new java.util.Date(System.currentTimeMillis()+120000)).build();
  var token=new com.nimbusds.jwt.SignedJWT(new com.nimbusds.jose.JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256),claims);
  token.sign(new com.nimbusds.jose.crypto.MACSigner(secret));
  for(int mode=0;mode<4;mode++) {
   var request=java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://127.0.0.1:"+port+"/transactions/deposit"))
    .header("Content-Type","application/json").POST(java.net.http.HttpRequest.BodyPublishers.ofString("{\"accountId\":1,\"amount\":100}"));
   if(mode>0) request.header("Authorization","Bearer "+(mode==1?"invalid":token.serialize()));
   if(mode==3) request.header("Idempotency-Key","bad/key");
   assertEquals(mode<2?401:400,client.send(request.build(),java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode());
  }
 }
}
