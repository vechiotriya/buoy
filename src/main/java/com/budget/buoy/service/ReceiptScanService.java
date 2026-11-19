package com.budget.buoy.service;

import com.budget.buoy.receipt.ReceiptData;
import com.budget.buoy.receipt.ReceiptScanException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ReceiptScanService {
    private static final Logger log = LoggerFactory.getLogger(ReceiptScanService.class);

    private static final String PROMPT = """
        You are a receipt parser. Extract data from the receipt image.
        Rules: use numbers without currency symbols or thousand separators.
        If a field is unreadable, do not guess: use null for date.
        If the image is not a receipt, return merchant as "NOT_A_RECEIPT".
        """;

    private final Client client;
    private final ObjectMapper mapper;
    private final Validator validator;
    private final String model;

    public ReceiptScanService(Client client, ObjectMapper mapper,
                              Validator validator, @Value("${gemini.model}") String model) {
        this.client = client; 
        this.mapper = mapper;
        this.validator = validator; 
        this.model = model;
    }

    public ReceiptData scan(byte[] image, String mediaType) {
        // Build Gemini content parts: text prompt + inline image data part
        Content content = Content.fromParts(
            Part.fromText(PROMPT),
            Part.fromBytes(image, mediaType) // SDK handles inline data parts cleanly
        );

        // Optional: configure strict JSON output mime type
        GenerateContentConfig config = GenerateContentConfig.builder()
            .maxOutputTokens(1000)
            .responseMimeType("application/json")
            .build();

        long start = System.currentTimeMillis();
        GenerateContentResponse resp = client.models.generateContent(model, content, config);

        log.info("receipt_scan latencyMs={}", System.currentTimeMillis() - start);

        String text = resp.text();
        try {
            if (text == null || text.contains("\"NOT_A_RECEIPT\"")) {
                throw new ReceiptScanException("That doesn't look like a receipt.");
            }
            ReceiptData data = mapper.readValue(text, ReceiptData.class);
            
            Set<ConstraintViolation<ReceiptData>> violations = validator.validate(data);
            if (!violations.isEmpty()) {
                String err = violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .collect(Collectors.joining("; "));
                throw new ReceiptScanException("Validation failed: " + err);
            }
            return data;
        } catch (JsonProcessingException e) {
            throw new ReceiptScanException("Couldn't parse receipt response schema.");
        }
    }

}