package com.bankmind.agent.dto;
public record SourceReference(String documentName,String section,String version,String sourceReference,double similarityScore) {}