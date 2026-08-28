package com.example.baiktra.controller;

import com.example.baiktra.model.Product;
import com.example.baiktra.repository.ProductRepository;
import com.example.baiktra.service.RAGService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ChatController {

    private final ChatClient chatClient;
    private final RAGService ragService;
    private final ProductRepository productRepository;

    @Data
    public static class ChatRequest {
        private String prompt;
        private String conversationId;
    }

    /**
     * Endpoint chat tổng hợp (kết hợp @Tool + RAG PGVector).
     * QuestionAnswerAdvisor tự động tìm RAG context; @Tool được AI chủ động gọi khi cần.
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(@RequestBody ChatRequest request) {
        if (request.getPrompt() == null || request.getPrompt().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Prompt không được để trống!"));
        }

        String conversationId = (request.getConversationId() != null && !request.getConversationId().isBlank())
                ? request.getConversationId()
                : "default-session";

        log.info("[Session: {}] Nhận câu hỏi: '{}'", conversationId, request.getPrompt());

        try {
            String aiResponse = chatClient.prompt()
                    .user(request.getPrompt())
                    .advisors(advisorSpec -> advisorSpec
                            .param("chat_memory_conversation_id", conversationId))
                    .call()
                    .content();

            log.info("[Session: {}] Trả lời thành công.", conversationId);

            return ResponseEntity.ok(Map.of(
                    "prompt", request.getPrompt(),
                    "response", aiResponse,
                    "conversationId", conversationId
            ));

        } catch (Exception e) {
            log.error("[Session: {}] Lỗi khi xử lý AI: ", conversationId, e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "Lỗi xử lý AI: " + e.getMessage()
            ));
        }
    }

    /**
     * Endpoint nạp (ingest) dữ liệu văn bản nội bộ vào PGVector.
     * Kiểm tra trùng lặp tự động — an toàn khi gọi nhiều lần.
     */
    @PostMapping("/rag/ingest")
    public ResponseEntity<Map<String, String>> ingestData() {
        log.info("Bắt đầu tiến trình nạp dữ liệu nội bộ vào PGVector...");
        String result = ragService.ingestInternalDocuments();
        log.info("Kết quả nạp RAG: {}", result);
        return ResponseEntity.ok(Map.of("status", result));
    }

    /**
     * Endpoint tìm kiếm trực tiếp dữ liệu tương đồng trong PGVector (RAG similarity search).
     */
    @GetMapping("/rag/search")
    public ResponseEntity<List<Document>> searchRag(
            @RequestParam String query,
            @RequestParam(defaultValue = "3") int topK) {
        log.info("RAG similarity search: query='{}', topK={}", query, topK);
        List<Document> documents = ragService.searchSimilarDocuments(query, topK);
        return ResponseEntity.ok(documents);
    }

    /**
     * Endpoint xem danh sách sản phẩm trong kho PostgreSQL (Supabase).
     */
    @GetMapping("/products")
    public ResponseEntity<List<Product>> getProducts() {
        return ResponseEntity.ok(productRepository.findAll());
    }
}
