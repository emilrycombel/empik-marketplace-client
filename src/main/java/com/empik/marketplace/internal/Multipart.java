package com.empik.marketplace.internal;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * Builds multipart bodies for Mirakl's file-import and messaging endpoints.
 */
public final class Multipart {

    private final MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();

    public static Multipart create() {
        return new Multipart();
    }

    public Multipart file(String name, String fileName, byte[] content, MediaType type) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(type);
        ByteArrayResource resource = new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };
        parts.add(name, new HttpEntity<>(resource, headers));
        return this;
    }

    /** A JSON part such as {@code thread_input} or {@code message_input}; the value is serialised by Jackson. */
    public Multipart json(String name, Object value) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        parts.add(name, new HttpEntity<>(value, headers));
        return this;
    }

    public Multipart text(String name, String value) {
        if (value != null) {
            parts.add(name, value);
        }
        return this;
    }

    public MultiValueMap<String, Object> build() {
        return parts;
    }
}
