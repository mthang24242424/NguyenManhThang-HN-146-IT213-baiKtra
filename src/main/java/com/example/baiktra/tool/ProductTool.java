package com.example.baiktra.tool;

import com.example.baiktra.model.Product;
import com.example.baiktra.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductTool {

    private final ProductRepository productRepository;

    @Tool(
        name = "checkProductInventory",
        description = """
            Kiểm tra số lượng tồn kho, giá bán và thông tin chi tiết của sản phẩm (hoa tươi, quà tặng) trong cửa hàng BloomGift theo tên sản phẩm.
            Sử dụng tool này khi khách hàng hỏi về số lượng tồn kho, số lượng còn lại, tình trạng còn hàng, hoặc giá bán của một mặt hàng cụ thể (ví dụ: 'Hoa hồng đỏ', 'Hoa lan hồ điệp', 'Hoa hướng dương').
            """
    )
    public String checkProductInventory(
        @ToolParam(description = "Tên hoặc từ khóa tên sản phẩm cần tra cứu (ví dụ: 'Hoa hồng đỏ', 'Hoa lan hồ điệp')")
        String productName
    ) {
        log.info("Tool [checkProductInventory] được gọi với productName='{}'", productName);
        
        if (productName == null || productName.trim().isEmpty()) {
            return listAllProducts();
        }

        List<Product> products = productRepository.findByNameContainingIgnoreCase(productName.trim());
        if (products.isEmpty()) {
            return listAllProductsWithNotice(productName);
        }

        StringBuilder result = new StringBuilder();
        for (Product p : products) {
            result.append(String.format("Sản phẩm: %s | Tồn kho: %d %s | Giá bán: %,.0f VNĐ | Danh mục: %s | Mô tả: %s\n",
                    p.getName(), p.getStockQuantity(), p.getUnit(), p.getPrice(), p.getCategory(), p.getDescription()));
        }
        return result.toString();
    }

    private String listAllProducts() {
        List<Product> allProducts = productRepository.findAll();
        if (allProducts.isEmpty()) {
            return "Hệ thống hiện tại chưa có dữ liệu sản phẩm trong kho.";
        }
        StringBuilder sb = new StringBuilder("Danh sách toàn bộ sản phẩm trong kho BloomGift:\n");
        for (Product p : allProducts) {
            sb.append(String.format("- %s: tồn kho %d %s, giá %,.0f VNĐ\n", p.getName(), p.getStockQuantity(), p.getUnit(), p.getPrice()));
        }
        return sb.toString();
    }

    private String listAllProductsWithNotice(String productName) {
        List<Product> allProducts = productRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Không tìm thấy sản phẩm khớp với tên '%s'. ", productName));
        if (allProducts.isEmpty()) {
            sb.append("Kho hàng hiện tại chưa có dữ liệu.");
        } else {
            sb.append("Các sản phẩm hiện có trong kho: ");
            for (Product p : allProducts) {
                sb.append(String.format("[%s: %d %s] ", p.getName(), p.getStockQuantity(), p.getUnit()));
            }
        }
        return sb.toString();
    }
}
