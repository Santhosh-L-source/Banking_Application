package com.bankmind.rag.exception;
import org.springframework.web.bind.annotation.*; import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException; import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException; import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.Map;
@RestControllerAdvice public class ApiExceptionHandler {
 @ExceptionHandler(ResponseStatusException.class) ResponseEntity<?> status(ResponseStatusException e) { return ResponseEntity.status(e.getStatusCode()).body(Map.of("error",e.getReason()==null?"Request rejected":e.getReason())); }
 @ExceptionHandler({IllegalArgumentException.class,MethodArgumentNotValidException.class}) ResponseEntity<?> invalid(Exception e) { return ResponseEntity.badRequest().body(Map.of("error","Invalid request or document")); }
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<?> duplicate(Exception e) { return ResponseEntity.status(409).body(Map.of("error","Document content or version already exists")); }
 @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<?> size(Exception e) { return ResponseEntity.status(413).body(Map.of("error","Document exceeds the upload limit")); }
 @ExceptionHandler(Exception.class) ResponseEntity<?> failure(Exception e) { return ResponseEntity.status(503).body(Map.of("error","Knowledge service temporarily unavailable")); }
}