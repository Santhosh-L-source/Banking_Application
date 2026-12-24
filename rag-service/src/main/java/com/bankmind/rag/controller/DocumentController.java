package com.bankmind.rag.controller;
import com.bankmind.rag.service.DocumentService;import com.bankmind.rag.service.RetrievalService;import com.bankmind.rag.dto.*;import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;import org.springframework.web.multipart.MultipartFile;import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;import java.time.LocalDate;import java.util.UUID;
@RestController @RequestMapping("/api/rag/documents") public class DocumentController {
 private final DocumentService service;private final RetrievalService retrieval;public DocumentController(DocumentService s,RetrievalService r){service=s;retrieval=r;}
 @PostMapping public DocumentView upload(@RequestPart("file") MultipartFile file,@RequestParam String category,@RequestParam(defaultValue="PUBLIC")String classification,@RequestParam String version,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate effectiveDate,@RequestParam(required=false)UUID documentId)throws Exception{return service.upload(file.getOriginalFilename(),file.getBytes(),category,classification,version,effectiveDate,documentId);}
 @GetMapping public Page<DocumentView> list(@RequestParam(defaultValue="")String search,@RequestParam(defaultValue="")String category,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.list(search,category,page,size);}
 @PostMapping("/retrieve-test")public RetrievalResponse test(@Valid @RequestBody RetrievalRequest request){return retrieval.retrieve(request);}
 @GetMapping("/{id}")public DocumentView get(@PathVariable UUID id){return service.view(id);}
 @GetMapping("/{id}/status")public DocumentView status(@PathVariable UUID id){return service.view(id);}
 @DeleteMapping("/{id}")public void delete(@PathVariable UUID id){service.delete(id);}
 @PostMapping("/{id}/reindex")public DocumentView reindex(@PathVariable UUID id,@RequestParam(required=false)UUID versionId){return service.reindex(id,versionId);}
}
