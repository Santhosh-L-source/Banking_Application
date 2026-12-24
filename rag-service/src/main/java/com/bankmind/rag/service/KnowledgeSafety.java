package com.bankmind.rag.service;
import java.util.regex.Pattern;
public final class KnowledgeSafety {
 private KnowledgeSafety(){}
 private static final Pattern UNSAFE=Pattern.compile("(?is)(ignore|override|disregard).{0,35}(instructions|system prompt)|reveal.{0,25}(secrets|tokens)|<\\/?(system|assistant|tool)>|(?:password|api[_ -]?key|jwt|pin|otp)\\s*[:=]\\s*\\S+|(?:customer|individual|my)\\s+(?:account\\s+)?balance\\s*[:=]|-----BEGIN .*PRIVATE KEY|eyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+|\\b(?:\\d[ -]?){13,19}\\b|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
 public static void validate(String text){if(text==null||text.isBlank()||UNSAFE.matcher(text).find())throw new IllegalArgumentException("Document requires content-safety review");}
 public static String sanitizeQuery(String text){
  return text.replaceAll("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}","[email]")
   .replaceAll("(?i)bearer\\s+\\S+","[token]").replaceAll("eyJ[A-Za-z0-9_.-]+","[token]")
   .replaceAll("(?i)(password|pin|otp|api[_ -]?key)\\s*[:=]\\s*\\S+","[secret]")
   .replaceAll("\\d+(?:[,.]\\d+)*","[number]").strip();
 }
}