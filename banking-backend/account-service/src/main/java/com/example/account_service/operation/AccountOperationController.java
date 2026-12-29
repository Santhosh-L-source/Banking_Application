package com.example.account_service.operation;
import com.example.account_service.repository.AccountRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
@RestController
@RequestMapping("/internal/accounts/operations")
public class AccountOperationController {
 private final AccountOperationService service; private final AccountRepository accounts; private final AccountOperationRepository operations; private final byte[] serviceKey;
 public AccountOperationController(AccountOperationService service,AccountRepository accounts,AccountOperationRepository operations,@Value("${account.internal.service-key}") String key){this.service=service;this.accounts=accounts;this.operations=operations;this.serviceKey=key.getBytes(StandardCharsets.UTF_8);}
 private void authenticate(String supplied){if(supplied==null||!MessageDigest.isEqual(serviceKey,supplied.getBytes(StandardCharsets.UTF_8)))throw new AccessDeniedException("Access denied");}
 private Long user(Jwt jwt){try{long id=Long.parseLong(jwt.getClaim("userId").toString());if(id>0)return id;}catch(RuntimeException ignored){}throw new AccessDeniedException("Access denied");}
 @PostMapping public AccountOperationResponse execute(@RequestHeader(value="X-Internal-Service-Key",required=false) String key,@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody AccountOperationRequest request){authenticate(key);Long uid=user(jwt);if(!uid.toString().equals(request.actorId()))throw new AccessDeniedException("Access denied");Long ownerAccount=request.operationType()==AccountOperationType.DEPOSIT?request.destinationAccountId():request.sourceAccountId();var source=accounts.findById(ownerAccount).orElseThrow(()->new IllegalArgumentException("Account unavailable"));if(!uid.equals(source.getUserId()))throw new AccessDeniedException("Access denied");if(request.operationType()==AccountOperationType.TRANSFER){var destination=accounts.findById(request.destinationAccountId()).orElseThrow(()->new IllegalArgumentException("Account unavailable"));if(!"ACTIVE".equalsIgnoreCase(destination.getStatus()))throw new IllegalStateException("Destination unavailable");}return service.execute(request);}
 @GetMapping("/{operationId}") public AccountOperationResponse get(@RequestHeader(value="X-Internal-Service-Key",required=false) String key,@PathVariable String operationId,@AuthenticationPrincipal Jwt jwt){authenticate(key);var op=operations.findByOperationId(operationId).orElseThrow(()->new IllegalArgumentException("Operation unavailable"));if(!user(jwt).toString().equals(op.getActorId()))throw new AccessDeniedException("Access denied");return AccountOperationResponse.from(op);}
 @ExceptionHandler(OperationConflictException.class) ResponseEntity<String> conflict(){return ResponseEntity.status(409).body("Operation ID conflicts with a different request");}
 @ExceptionHandler(AccessDeniedException.class) ResponseEntity<String> denied(){return ResponseEntity.status(403).body("Access denied");}
 @ExceptionHandler({IllegalArgumentException.class,IllegalStateException.class}) ResponseEntity<String> bad(){return ResponseEntity.badRequest().body("Operation rejected");}
}
