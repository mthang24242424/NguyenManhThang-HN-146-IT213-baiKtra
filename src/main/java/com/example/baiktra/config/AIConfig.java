package com.example.baiktra.config;

import com.example.baiktra.tool.ProductTool;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class AIConfig {

    private final VectorStore vectorStore;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(20)
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .build();
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder clientBuilder, ProductTool productTool) {
        SearchRequest searchRequest = SearchRequest.builder()
                .topK(4)
                .similarityThreshold(0.3)
                .build();

        QuestionAnswerAdvisor questionAnswerAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(searchRequest)
                .build();

        return clientBuilder
                .defaultSystem("""
                    Bạn là Trợ lý AI thông minh của Cửa hàng điện hoa và quà tặng BloomGift.
                    Nhiệm vụ của bạn là tư vấn khách hàng chu đáo, chính xác dựa trên các thông tin sau:
                    1. Tra cứu số lượng tồn kho, giá bán và tình trạng sản phẩm hoa/quà tặng bằng cách chủ động gọi công cụ (tool) được cung cấp.
                    2. Tra cứu quy chế, chính sách giao hàng, biểu phí vận chuyển, bảo quản và bồi thường bồi hoàn thông qua tài liệu nội bộ (RAG).
                    
                    Quy tắc ứng xử:
                    - Nếu khách hỏi về sản phẩm/tồn kho/giá cả: Gọi tool `checkProductInventory`.
                    - Nếu khách hỏi về bảo quản, đổi trả, phí giao hàng, chính sách bồi thường: Sử dụng dữ liệu tra cứu RAG từ tài liệu nội bộ.
                    - Nếu khách hỏi kết hợp cả 2: Hãy trả lời đầy đủ cả thông tin tồn kho từ tool và chính sách liên quan từ tài liệu nội bộ RAG.
                    - Trả lời thân thiện, chuyên nghiệp và ngắn gọn.
                    """)
                .defaultAdvisors(
                    questionAnswerAdvisor,
                    MessageChatMemoryAdvisor.builder(chatMemory()).build()
                )
                .defaultTools(productTool)
                .build();
    }
}
