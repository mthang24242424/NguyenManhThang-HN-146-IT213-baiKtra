package com.example.baiktra.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RAGService {

    private final VectorStore vectorStore;

    // Danh sách tài liệu nội bộ sẽ được nạp vào PGVector
    private static final List<String> INTERNAL_DOCUMENTS = List.of(
            "BloomGift_Policy.md",
            "BloomGift_CareGuide.md"
    );

    /**
     * Nạp toàn bộ tài liệu nội bộ (Policy + CareGuide) vào PGVector.
     * Kiểm tra trùng lặp theo source metadata trước khi nạp để tránh duplicate embeddings.
     */
    public String ingestInternalDocuments() {
        int totalChunks = 0;
        int skippedFiles = 0;
        StringBuilder report = new StringBuilder();

        for (String fileName : INTERNAL_DOCUMENTS) {
            try {
                Resource resource = new ClassPathResource(fileName);
                if (!resource.exists()) {
                    log.warn("Không tìm thấy file: {}", fileName);
                    report.append(String.format("⚠️ Bỏ qua (không tìm thấy): %s\n", fileName));
                    continue;
                }

                // Kiểm tra trùng lặp: tìm xem đã có embedding của file này chưa
                List<Document> existingDocs = vectorStore.similaritySearch(
                        SearchRequest.builder()
                                .query("BloomGift " + fileName)
                                .topK(1)
                                .filterExpression("source == '" + fileName + "'")
                                .build()
                );

                if (!existingDocs.isEmpty()) {
                    log.info("Tài liệu '{}' đã tồn tại trong PGVector, bỏ qua để tránh duplicate.", fileName);
                    report.append(String.format("⏭️ Đã tồn tại (bỏ qua): %s\n", fileName));
                    skippedFiles++;
                    continue;
                }

                // Đọc nội dung file
                String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

                // Tạo Document với Metadata đầy đủ
                Document doc = new Document(content, Map.of(
                        "source", fileName,
                        "type", fileName.contains("CareGuide") ? "Hướng dẫn bảo quản hoa" : "Quy chế & Chính sách BloomGift"
                ));

                // Chunk tài liệu bằng TokenTextSplitter (Spring AI 2.x API)
                TokenTextSplitter splitter = TokenTextSplitter.builder().build();

                List<Document> chunks = splitter.split(List.of(doc));
                log.info("Nạp {} chunks từ '{}' vào PGVector...", chunks.size(), fileName);
                vectorStore.add(chunks);
                log.info("Nạp thành công {} chunks từ '{}'!", chunks.size(), fileName);

                report.append(String.format("✅ Đã nạp: %s (%d chunks)\n", fileName, chunks.size()));
                totalChunks += chunks.size();

            } catch (Exception e) {
                log.error("Lỗi khi nạp file '{}': ", fileName, e);
                report.append(String.format("❌ Lỗi khi nạp %s: %s\n", fileName, e.getMessage()));
            }
        }

        if (skippedFiles == INTERNAL_DOCUMENTS.size()) {
            return "Tất cả tài liệu đã được nạp trước đó. Không có dữ liệu mới.\n" + report;
        }

        return String.format("Hoàn tất nạp dữ liệu RAG vào PGVector! Tổng cộng %d chunks mới.\n%s", totalChunks, report);
    }

    /**
     * Tìm kiếm đoạn văn bản liên quan trong PGVector (similarity search)
     */
    public List<Document> searchSimilarDocuments(String query, int topK) {
        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(0.3)
                .build();
        return vectorStore.similaritySearch(searchRequest);
    }
}
