package com.example.baiktra.config;

import com.example.baiktra.model.Product;
import com.example.baiktra.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        if (productRepository.count() == 0) {
            log.info("Khởi tạo dữ liệu mẫu cho sản phẩm BloomGift vào PostgreSQL...");
            List<Product> initialProducts = List.of(
                Product.builder()
                    .name("Hoa hồng đỏ")
                    .category("Hoa tươi")
                    .stockQuantity(45)
                    .price(350000.0)
                    .unit("bó")
                    .description("Bó 12 bông hoa hồng đỏ Đà Lạt rực rỡ, trao gửi yêu thương lãng mạn.")
                    .build(),

                Product.builder()
                    .name("Hoa lan hồ điệp")
                    .category("Hoa tươi")
                    .stockQuantity(18)
                    .price(1200000.0)
                    .unit("chậu")
                    .description("Chậu hoa lan hồ điệp 3 cành trắng tím sang trọng, thích hợp mừng khai trương, tặng đối tác.")
                    .build(),

                Product.builder()
                    .name("Hoa hướng dương")
                    .category("Hoa tươi")
                    .stockQuantity(30)
                    .price(280000.0)
                    .unit("bó")
                    .description("Bó hoa hướng dương rực rỡ mang năng lượng ấm áp, hy vọng.")
                    .build(),

                Product.builder()
                    .name("Hộp quà sinh nhật Premium")
                    .category("Quà tặng")
                    .stockQuantity(25)
                    .price(450000.0)
                    .unit("hộp")
                    .description("Hộp quà tinh tế gồm nến thơm cao cấp, thiệp chúc mừng thủ công và hoa khô trang trí.")
                    .build()
            );

            productRepository.saveAll(initialProducts);
            log.info("Khởi tạo thành công {} sản phẩm mẫu trong PostgreSQL Supabase.", initialProducts.size());
        } else {
            log.info("Dữ liệu sản phẩm trong PostgreSQL đã có sẵn (tổng cộng {} sản phẩm).", productRepository.count());
        }
    }
}
