package com.budget.buoy.receipt;

import com.budget.buoy.service.ReceiptScanService;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/receipt")
public class ReceiptController {
    private static final Logger log = LoggerFactory.getLogger(ReceiptController.class);

    private final ReceiptScanService receiptScanService;

    public ReceiptController(ReceiptScanService receiptScanService) {
        this.receiptScanService = receiptScanService;
    }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> scan(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please select a receipt image."));
        }

        String mediaType = file.getContentType();
        if (mediaType == null || !mediaType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            return ResponseEntity.badRequest().body(Map.of("error", "The uploaded file must be an image."));
        }

        try {
            return ResponseEntity.ok(receiptScanService.scan(file.getBytes(), mediaType));
        } catch (IOException e) {
            log.error("Failed to read uploaded receipt image", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to read uploaded receipt image."));
        }
    }

    @ExceptionHandler(ReceiptScanException.class)
    public ResponseEntity<Map<String, String>> handleReceiptScanException(ReceiptScanException e) {
        return ResponseEntity.unprocessableEntity().body(Map.of("error", e.getMessage()));
    }
}
