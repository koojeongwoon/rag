package org.tinyquest.rag.retrieval;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/retrieval")
public class RetrievalController {

    private final RetrievalService retrievalService;

    public RetrievalController(RetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @PostMapping
    @SecurityRequirement(name = "basicAuth")
    public ResponseEntity<List<RetrievedChunk>> search(@RequestBody RetrievalRequest request) {
        List<RetrievedChunk> chunks = retrievalService.search(request);
        return ResponseEntity.ok(chunks);
    }
}
