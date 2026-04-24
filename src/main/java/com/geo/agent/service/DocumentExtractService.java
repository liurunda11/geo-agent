package com.geo.agent.service;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.ContentHandler;

@Service
@Slf4j
public class DocumentExtractService {

    private static final int MAX_CHARS = 20000;

    public Map<String, Object> extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("file is empty");
        }
        try (InputStream in = file.getInputStream()) {
            AutoDetectParser parser = new AutoDetectParser();
            ContentHandler handler = new BodyContentHandler(MAX_CHARS);
            Metadata metadata = new Metadata();
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, file.getOriginalFilename());
            parser.parse(in, handler, metadata, new ParseContext());
            String text = handler.toString().trim();
            boolean truncated = text.length() >= MAX_CHARS - 5;

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("fileName", file.getOriginalFilename());
            out.put("content", text);
            out.put("charCount", text.length());
            out.put("truncated", truncated);
            return out;
        } catch (Exception e) {
            log.warn("document extract failed, file={}: {}", file.getOriginalFilename(), e.getMessage());
            throw new IllegalArgumentException("document parse failed");
        }
    }
}
