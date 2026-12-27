package com.example.omega.requests.controller;

import com.example.omega.catalog.domain.City;
import com.example.omega.catalog.repository.ProductRepository;
import com.example.omega.common.exception.BusinessException;
import com.example.omega.identity.repository.UserRepository;
import com.example.omega.identity.service.CurrentCustomer;
import com.example.omega.requests.domain.*;
import com.example.omega.requests.repository.RequestRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api/v1/requests")
@RequiredArgsConstructor
@Transactional
public class CheckoutController {
    private final CurrentCustomer customer;
    private final ProductRepository products;
    private final RequestRepository requests;
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final com.example.omega.admin.StoreSettings storeSettings;
    @Value("${app.whatsapp.number:}") private String number;
    @Value("${app.store.url:http://localhost:3000}") private String storeUrl;
    public record Line(@NotNull Long productId, @Min(1) @Max(99) int quantity, BigDecimal expectedPrice) {}
    public record Checkout(@NotBlank @Size(max=100) String key, @NotEmpty @Size(max=100) List<@Valid Line> items) {}
    public record PublicLine(String name, String sku, int quantity, BigDecimal price, BigDecimal subtotal) {}
    public record PublicRequest(String number, City city, BigDecimal total, List<PublicLine> items) {}
    public record Purchase(String number, City city, Instant createdAt, BigDecimal total, List<PublicLine> items) {}
    public record PurchasePage(List<Purchase> content, long totalElements, int totalPages, int number) {}

    @GetMapping("/history")
    @Transactional(readOnly = true)
    public PurchasePage history(@RequestParam(defaultValue = "0") int page, HttpServletRequest http) {
        Long userId = customer.userId(http);
        if (userId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректный номер страницы");
        var result = requests.findByUserAndStatusOrderByCreatedAtDesc(users.getReferenceById(userId),
                Request.RequestStatus.COMPLETED, org.springframework.data.domain.PageRequest.of(page, 10,
                        org.springframework.data.domain.Sort.by("id").descending()));
        return new PurchasePage(result.getContent().stream().map(order -> new Purchase(
                order.getRequestNumber(), order.getCity(), order.getCreatedAt(), order.getTotal(),
                order.getItems().stream().map(i -> new PublicLine(i.getProductName(), i.getProductSku(),
                        i.getQuantity(), i.getPriceAtTime(), i.getSubtotal())).toList())).toList(),
                result.getTotalElements(), result.getTotalPages(), result.getNumber());
    }

    @PostMapping public Map<String, String> checkout(@Valid @RequestBody Checkout body, HttpServletRequest http) throws Exception {
        City city = City.parse(http.getParameter("city"));
        String number = storeSettings.whatsapp();
        if (!number.matches("[1-9][0-9]{7,14}")) throw new BusinessException("WHATSAPP_NOT_CONFIGURED", "Номер WhatsApp магазина ещё не настроен");
        Long userId = customer.userId(http);
        String owner = userId == null ? "guest:" + customer.guestId(http) : "user:" + userId;
        String key = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((owner + ":" + body.key()).getBytes(StandardCharsets.UTF_8)));
        // Serializes duplicate attempts across application instances within this transaction.
        jdbc.queryForList("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))", key);
        Request order = requests.findByIdempotencyKey(key).orElse(null);
        if (order == null) {
            order = Request.builder().city(city).requestNumber("ORD-" + UUID.randomUUID().toString().substring(0, 18).toUpperCase(Locale.ROOT))
                    .token(UUID.randomUUID().toString()).tokenExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
                    .idempotencyKey(key).sessionId(userId == null ? customer.guestId(http) : null)
                    .user(userId == null ? null : users.findById(userId).orElseThrow()).build();
            Set<Long> seen = new HashSet<>();
            BigDecimal total = BigDecimal.ZERO;
            for (Line line : body.items()) {
                if (!seen.add(line.productId())) throw new IllegalArgumentException("Повторяющийся товар в заявке");
                var product = products.findByIdAndCity(line.productId(), city).filter(p -> p.getPublished()).orElseThrow(() -> new BusinessException("UNAVAILABLE", "Товар больше не доступен в выбранном городе"));
                if (product.getStockStatus() == com.example.omega.catalog.domain.Product.StockStatus.OUT_OF_STOCK ||
                    product.getStockQuantity() != null && product.getStockQuantity() < line.quantity())
                    throw new BusinessException("UNAVAILABLE", "Изменилось наличие: " + product.getName());
                BigDecimal price = product.getCurrentPrice();
                if (price == null ? line.expectedPrice() != null : line.expectedPrice() == null || price.compareTo(line.expectedPrice()) != 0)
                    throw new BusinessException("PRICE_CHANGED", "Изменилась цена. Проверьте обновлённую корзину и повторите оформление.");
                BigDecimal subtotal = price == null ? BigDecimal.ZERO : price.multiply(BigDecimal.valueOf(line.quantity()));
                total = total.add(subtotal);
                order.addItem(RequestItem.builder().product(product).productName(product.orderItemName()).productSku(product.getSku())
                        .productModel(product.getModelName()).productUrl(storeUrl + "/products/" + product.getSlug() + "?city=" + city.name())
                        .quantity(line.quantity()).priceAtTime(price).subtotal(subtotal).build());
            }
            order.setSubtotal(total); order.setTotal(total);
            order = requests.saveAndFlush(order);
        } else {
            Map<Long,Integer> saved = new HashMap<>();
            order.getItems().forEach(i -> saved.put(i.getProduct().getId(), i.getQuantity()));
            if (order.getCity() != city || body.items().size() != saved.size() || body.items().stream().anyMatch(i -> !Objects.equals(saved.get(i.productId()), i.quantity())))
                throw new BusinessException("KEY_REUSED", "Состав изменился. Повторите оформление с новым ключом.");
        }
        StringBuilder message = new StringBuilder("Здравствуйте! Хочу оформить заказ № " + order.getRequestNumber() + ".\nГород: " + city.label + "\n\n");
        for (RequestItem item : order.getItems()) message.append(item.getProductName()).append(", артикул ").append(item.getProductSku())
                .append("\nКоличество: ").append(item.getQuantity()).append(" шт. · ")
                .append(item.getPriceAtTime() == null ? "Цена по запросу" : item.getSubtotal() + " сом")
                .append("\n").append(item.getProductUrl()).append("\n\n");
        message.append("Сумма позиций с известной ценой: ").append(order.getTotal()).append(" сом.\nДоставка: уточнить у менеджера.\nПожалуйста, подтвердите наличие и условия заказа.");
        String full = message.toString();
        String url = "https://wa.me/" + number + "?text=" + URLEncoder.encode(full, StandardCharsets.UTF_8);
        if (url.length() > 1800) url = "https://wa.me/" + number + "?text=" + URLEncoder.encode("Заказ № " + order.getRequestNumber() + "\nГород: " + city.label + "\nСостав: " + storeUrl + "/requests/" + order.getToken(), StandardCharsets.UTF_8);
        return Map.of("url", url, "message", full, "number", order.getRequestNumber(), "phone", number);
    }
    @GetMapping("/public/{token}") public PublicRequest get(@PathVariable String token) {
        Request order = requests.findByToken(token).filter(o -> !o.isTokenExpired()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ссылка не найдена или срок её действия истёк"));
        return new PublicRequest(order.getRequestNumber(), order.getCity(), order.getTotal(), order.getItems().stream().map(i ->
                new PublicLine(i.getProductName(), i.getProductSku(), i.getQuantity(), i.getPriceAtTime(), i.getSubtotal())).toList());
    }
}
