package com.bankmind.rag.service;
import com.bankmind.rag.config.RagProperties;import org.springframework.boot.ApplicationArguments;import org.springframework.boot.ApplicationRunner;import org.springframework.core.io.support.PathMatchingResourcePatternResolver;import org.springframework.stereotype.Component;import java.nio.file.*;import java.time.LocalDate;import java.util.*;
@Component public class DemoSeeder implements ApplicationRunner{
 private final RagProperties properties;private final DocumentService service;
 public DemoSeeder(RagProperties p,DocumentService s){properties=p;service=s;}
 @Override public void run(ApplicationArguments args)throws Exception{
 if(!properties.seedEnabled())return;
 Path root=Path.of(properties.seedPath()).toAbsolutePath().normalize();if(!Files.isDirectory(root))return;
 try(var paths=Files.walk(root)){for(Path path:paths.filter(Files::isRegularFile).sorted().toList()){
 String category=path.getParent().getFileName().toString().toUpperCase(Locale.ROOT);if(!Set.of("ACCOUNT","TRANSACTION","SUPPORT","FRAUD","FINANCIAL","SECURITY").contains(category))continue;
 byte[] bytes=Files.readAllBytes(path);try{service.upload(path.getFileName().toString(),bytes,category,"PUBLIC","1.0",LocalDate.of(2026,1,1),null);}catch(org.springframework.web.server.ResponseStatusException duplicate){if(duplicate.getStatusCode().value()!=409)throw duplicate;}
 }}
 }
}