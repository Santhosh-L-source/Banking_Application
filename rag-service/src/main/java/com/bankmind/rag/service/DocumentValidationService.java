package com.bankmind.rag.service;
import org.springframework.stereotype.Service; import org.springframework.beans.factory.annotation.Autowired;
import com.bankmind.rag.config.RagProperties;
import java.nio.charset.StandardCharsets; import java.util.*; import java.util.zip.*; import java.io.*;
@Service public class DocumentValidationService {
 private final long maxBytes;
 @Autowired public DocumentValidationService(RagProperties p){this(p.maxBytes());}
 public DocumentValidationService(long maxBytes){this.maxBytes=maxBytes;}
 public String validate(String name,byte[] bytes){
  if(name==null||!name.matches("[\\p{L}\\p{N} _.()-]{1,170}\\.(?i:pdf|txt|md|docx)")||name.contains("..")||bytes.length==0||bytes.length>maxBytes) throw new IllegalArgumentException("Invalid file");
  String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
  if(ext.equals("pdf")&&!new String(bytes,0,Math.min(5,bytes.length),StandardCharsets.US_ASCII).equals("%PDF-")) throw new IllegalArgumentException("Invalid PDF");
  if(ext.equals("docx")) validateZip(bytes);
  if((ext.equals("txt")||ext.equals("md"))&&new String(bytes,StandardCharsets.UTF_8).indexOf(0)>=0) throw new IllegalArgumentException("Binary text");
  return name;
 }
 private void validateZip(byte[] bytes){
  long total=0; int entries=0; boolean document=false;
  try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){
   ZipEntry e; byte[] buffer=new byte[8192];
   while((e=zip.getNextEntry())!=null){
    if(++entries>500||e.getName().contains("..")) throw new IllegalArgumentException("Unsafe archive");
    if(e.getName().equals("word/document.xml"))document=true;
    int n; while((n=zip.read(buffer))!=-1){total+=n;if(total>20_000_000)throw new IllegalArgumentException("Archive expands beyond limit");}
   }
  }catch(IOException e){throw new IllegalArgumentException("Invalid DOCX");}
  if(!document)throw new IllegalArgumentException("Invalid DOCX");
 }
}