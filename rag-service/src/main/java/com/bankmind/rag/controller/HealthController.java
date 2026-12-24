package com.bankmind.rag.controller;
import org.springframework.web.bind.annotation.*;import org.springframework.jdbc.core.JdbcTemplate;import java.util.Map;
@RestController public class HealthController {
 private final JdbcTemplate jdbc; public HealthController(JdbcTemplate j){jdbc=j;}
 @GetMapping("/actuator/health/rag-ready") public Map<String,String> ready(){jdbc.queryForObject("select 1",Integer.class);return Map.of("status","UP");}
}