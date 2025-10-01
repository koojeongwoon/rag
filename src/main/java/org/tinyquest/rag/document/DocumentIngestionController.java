package org.tinyquest.rag.document;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documents")
public class DocumentIngestionController {

    private final DocumentIngestionService ingestionService;
    private final TikaTextExtractor textExtractor;

    public DocumentIngestionController(DocumentIngestionService ingestionService,
                                       TikaTextExtractor textExtractor) {
        this.ingestionService = ingestionService;
        this.textExtractor = textExtractor;
    }

    @PostMapping
    @Operation(summary = "Ingest document content as raw text")
    public ResponseEntity<Map<String, Object>> ingest(@RequestBody DocumentIngestionRequest request) {
        DocumentIngestionResult result = ingestionService.ingest(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(responsePayload(result));
    }

    @PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a PDF document",
            description = "Extracts text from the provided PDF and stores it using the ingestion pipeline.")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestPart("file") MultipartFile file,
            @RequestPart(value = "metadata", required = false) @Nullable DocumentUploadRequest metadata
    ) {
        String extractedText;
        try {
            extractedText = textExtractor.extractText(file);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), ex);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failed to read PDF file", ex);
        }

        DocumentUploadRequest meta = metadata;
        String title = meta != null && meta.title() != null && !meta.title().isBlank()
                ? meta.title()
                : defaultTitle(file);

        DocumentIngestionRequest request = new DocumentIngestionRequest(
                title,
                meta != null ? meta.source() : null,
                meta != null ? meta.docType() : null,
                meta != null ? meta.version() : null,
                meta != null ? meta.effectiveStartDate() : null,
                meta != null ? meta.effectiveEndDate() : null,
                meta != null ? meta.organization() : null,
                meta != null ? meta.confidentiality() : null,
                meta != null ? meta.summary() : null,
                extractedText,
                meta != null ? meta.tags() : null
        );

        DocumentIngestionResult result = ingestionService.ingest(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(responsePayload(result));
    }

    private Map<String, Object> responsePayload(DocumentIngestionResult result) {
        return Map.of(
                "document_id", result.metadata().id(),
                "chunk_dimensions", ingestionServiceDimensions(),
                "chunk_count", result.chunkCount(),
                "message", "Document ingested"
        );
    }

    private int ingestionServiceDimensions() {
        // Expose embedding dimensionality for quick sanity checks.
        return ingestionService.getEmbeddingDimensions();
    }

    private String defaultTitle(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "Uploaded Document";
        }
        int dotIndex = name.lastIndexOf('.');
        return dotIndex > 0 ? name.substring(0, dotIndex) : name;
    }
}
