package com.bankmind.rag.service;
import com.bankmind.rag.config.RagProperties;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.model.openai.OpenAiTokenCountEstimator;
import dev.langchain4j.data.segment.TextSegment;
import org.apache.tika.parser.*; import org.apache.tika.parser.pdf.PDFParser;
import org.apache.tika.parser.microsoft.ooxml.OOXMLParser;
import org.apache.tika.metadata.Metadata; import org.apache.tika.sax.BodyContentHandler;
import org.apache.tika.extractor.EmbeddedDocumentExtractor;
import org.springframework.stereotype.Service;
import java.util.*; import java.io.*; import java.nio.charset.StandardCharsets;
@Service public class DocumentParsingService {
 private final RagProperties p;
 public DocumentParsingService(RagProperties p){this.p=p;}
 public List<TextSegment> parse(String name,byte[] bytes){
  String text;
  try{
   if(name.toLowerCase().endsWith(".pdf")||name.toLowerCase().endsWith(".docx")){
    Parser parser=name.toLowerCase().endsWith(".pdf")?new PDFParser():new OOXMLParser();
    var handler=new BodyContentHandler(p.maxCharacters());
    var context=new ParseContext();
    context.set(EmbeddedDocumentExtractor.class,new EmbeddedDocumentExtractor(){
     public boolean shouldParseEmbedded(Metadata m,ParseContext c){return false;}
     public void parseEmbedded(org.apache.tika.io.TikaInputStream i,org.xml.sax.ContentHandler h,Metadata m,ParseContext c,boolean html){}
    });
    try(var input=org.apache.tika.io.TikaInputStream.get(bytes)){parser.parse(input,handler,new Metadata(),context);}text=handler.toString();
   }else{text=new String(bytes,StandardCharsets.UTF_8);}
  }catch(Exception e){throw new IllegalArgumentException("Document could not be safely parsed");}
  text=text.replace("\u0000","").replace("\r\n","\n").strip();
  if(text.length()>p.maxCharacters())throw new IllegalArgumentException("Extracted text too large");
  KnowledgeSafety.validate(text);
  var splitter=DocumentSplitters.recursive(p.chunkSize(),p.chunkOverlap(),new OpenAiTokenCountEstimator("gpt-4o"));
  List<TextSegment> chunks=new ArrayList<>();
  for(String section:text.split("(?m)(?=^#{1,6} )")){
   if(section.isBlank())continue;
   String title=section.lines().findFirst().orElse("").replaceFirst("^#+\\s*","").strip();
   if(!section.startsWith("#"))title="";
   for(TextSegment chunk:splitter.split(Document.from(section))){
    chunk.metadata().put("section",title.substring(0,Math.min(title.length(),200)));chunks.add(chunk);
   }
  }
  if(chunks.isEmpty()||chunks.size()>p.maxChunks())throw new IllegalArgumentException("Invalid chunk count");
  return chunks;
 }
}