package com.example.encoding;

public interface EncodingStrategy {
    String name();

    boolean supports(byte[] bytes);
}
