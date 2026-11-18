package com.example.omega;

import com.example.omega.catalog.domain.*;
import com.example.omega.requests.controller.CheckoutController;
import com.example.omega.common.exception.BusinessException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"app.whatsapp.number=996700000000", "spring.mail.password=test-only"})
@Transactional
class StorefrontFlowTests {
    @Autowired EntityManager em;
    @Autowired CheckoutController checkout;
    @Autowired WebApplicationContext context;
    @org.springframework.test.context.bean.override.mockito.MockitoBean org.springframework.mail.javamail.JavaMailSender mail;

    @Test void publicEndpointsWorkAndWritesRequireCsrf() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mvc.perform(get("/api/v1/store/categories")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/store/products").param("min", "10").param("max", "10000")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isOk()).andExpect(jsonPath("$.authenticated").value(false));
        mvc.perform(post("/api/v1/cart/items").contentType("application/json").content("{\"productId\":1,\"quantity\":1}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/wishlist")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/requests/history")).andExpect(status().isUnauthorized());
    }

    @Test void purchaseHistoryOnlyIncludesOwnCompletedPurchases() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var owner = com.example.omega.identity.domain.User.builder()
                .email(UUID.randomUUID()+"@example.test").password("test-hash").build();
        var other = com.example.omega.identity.domain.User.builder()
                .email(UUID.randomUUID()+"@example.test").password("test-hash").build();
        em.persist(owner); em.persist(other);
        Product product = product();
        String completedNumber = null;
        for (var state : com.example.omega.requests.domain.Request.RequestStatus.values()) {
            var order = com.example.omega.requests.domain.Request.builder().user(owner).status(state)
                    .requestNumber(UUID.randomUUID().toString()).subtotal(BigDecimal.TEN).total(BigDecimal.TEN)
                    .token(UUID.randomUUID().toString()).idempotencyKey(UUID.randomUUID().toString())
                    .tokenExpiresAt(java.time.Instant.now().minusSeconds(86400)).build();
            order.addItem(com.example.omega.requests.domain.RequestItem.builder().product(product)
                    .productName("Название на момент покупки").productSku("SNAPSHOT-SKU")
                    .quantity(1).priceAtTime(BigDecimal.TEN).subtotal(BigDecimal.TEN).build());
            em.persist(order);
            if (state == com.example.omega.requests.domain.Request.RequestStatus.COMPLETED) completedNumber=order.getRequestNumber();
        }
        em.persist(com.example.omega.requests.domain.Request.builder().user(other)
                .status(com.example.omega.requests.domain.Request.RequestStatus.COMPLETED)
                .requestNumber(UUID.randomUUID().toString()).subtotal(BigDecimal.ONE).total(BigDecimal.ONE)
                .token(UUID.randomUUID().toString()).idempotencyKey(UUID.randomUUID().toString()).build());
        em.flush(); em.clear();
        mvc.perform(get("/api/v1/requests/history").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(owner.getEmail())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].number").value(completedNumber))
                .andExpect(jsonPath("$.content[0].items[0].name").value("Название на момент покупки"))
                .andExpect(jsonPath("$.content[0].items[0].price").value(10))
                .andExpect(jsonPath("$.content[0].token").doesNotExist());
        mvc.perform(get("/api/v1/requests/history").param("page","1").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(owner.getEmail())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get("/api/v1/requests/history").param("page","-1").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(owner.getEmail())))
                .andExpect(status().isBadRequest());
    }

    @Test void customerCanRegisterAndAuthenticateWithRealSecurity() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String email = UUID.randomUUID() + "@example.test";
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                .content("{\"email\":\"" + email + "\",\"password\":\"Test-password-123\",\"fullName\":\"Тестовый покупатель\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.verificationRequired").value(true));
        var message = org.mockito.ArgumentCaptor.forClass(org.springframework.mail.SimpleMailMessage.class);
        org.mockito.Mockito.verify(mail).send(message.capture());
        String code = java.util.regex.Pattern.compile("[0-9]{6}").matcher(message.getValue().getText()).results().findFirst().orElseThrow().group();
        mvc.perform(post("/api/v1/auth/login").with(csrf()).param("username", email).param("password", "Test-password-123"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/verify-email").with(csrf()).contentType("application/json")
                .content("{\"registration\":{\"email\":\"" + email + "\",\"password\":\"Test-password-123\",\"fullName\":\"Customer\"},\"code\":\"" + code + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email)).andExpect(jsonPath("$.password").doesNotExist());
        em.flush();
        mvc.perform(post("/api/v1/auth/login").with(csrf()).param("username", email).param("password", "Test-password-123"))
                .andExpect(status().isNoContent()).andExpect(authenticated().withUsername(email));
    }

    @Test void checkoutUsesServerPricesAndRetriesDoNotDuplicate() throws Exception {
        Product p = product();
        var request = new MockHttpServletRequest();
        var body = new CheckoutController.Checkout("test-key", List.of(new CheckoutController.Line(p.getId(), 2, new BigDecimal("1250.50"))));
        var first = checkout.checkout(body, request);
        var second = checkout.checkout(body, request);
        assertThat(second.get("number")).isEqualTo(first.get("number"));
        assertThat(first.get("message")).contains("2501.00 сом", p.getSku());
        assertThat(first.get("url")).startsWith("https://wa.me/996700000000?text=");
        assertThatThrownBy(() -> checkout.checkout(new CheckoutController.Checkout("changed-price",
                List.of(new CheckoutController.Line(p.getId(), 2, BigDecimal.ONE))), request))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Изменилась цена");
        var other = checkout.checkout(body, new MockHttpServletRequest());
        assertThat(other.get("number")).isNotEqualTo(first.get("number"));
    }

    @Test void checkoutRejectsHiddenProductsAndExcessQuantity() {
        Product p = product();
        var request = new MockHttpServletRequest();
        assertThatThrownBy(() -> checkout.checkout(new CheckoutController.Checkout("stock",
                List.of(new CheckoutController.Line(p.getId(), 9, p.getCurrentPrice()))), request))
                .isInstanceOf(BusinessException.class).hasMessageContaining("наличие");
        p.setPublished(false); em.flush();
        assertThatThrownBy(() -> checkout.checkout(new CheckoutController.Checkout("hidden",
                List.of(new CheckoutController.Line(p.getId(), 1, p.getCurrentPrice()))), request))
                .isInstanceOf(BusinessException.class).hasMessageContaining("доступен");
    }

    private Product product() {
        String id = UUID.randomUUID().toString();
        Brand brand = Brand.builder().name(id).slug(id).build();
        Category category = Category.builder().name(id).slug(id).build();
        em.persist(brand); em.persist(category);
        Product p = Product.builder().sku(id).slug(id).name("Тестовая техника")
                .brand(brand).category(category).published(true).currentPrice(new BigDecimal("1250.50")).stockQuantity(3).build();
        em.persist(p); em.flush(); return p;
    }
}
