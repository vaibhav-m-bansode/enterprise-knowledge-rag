package com.vaibhav.enterprise_knowledge_rag.common.exception;

public class InvalidDocumentException extends RuntimeException {
    public InvalidDocumentException(String message) {
        super(message);
    }
}