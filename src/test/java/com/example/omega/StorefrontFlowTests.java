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

    @Test void catalogAndProductLinksOnlyShowTheSelectedCity() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        Product bishkek = product(), karakol = product();
        karakol.setCity(City.KARAKOL);
        karakol.setIsHit(true);
        em.flush();
        mvc.perform(get("/api/v1/store/products").param("q", karakol.getSku()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/v1/store/products").param("city","karakol").param("hit","true").param("q", karakol.getSku()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].city").value("KARAKOL"));
        mvc.perform(get("/api/v1/store/selection").param("city","KARAKOL").param("ids", bishkek.getId()+","+karakol.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(karakol.getId()));
        mvc.perform(get("/api/v1/products/"+karakol.getSlug())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/products/"+karakol.getSlug()).param("city","KARAKOL")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/products/"+karakol.getId()+"/availability")).andExpect(jsonPath("$.available").value(false));
        mvc.perform(get("/api/v1/store/products").param("city","unknown")).andExpect(status().isBadRequest());
    }

    @Test void clearingCartKeepsTheOtherCityAndCheckoutRejectsMixedItems() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var session = new org.springframework.mock.web.MockHttpSession();
        Product bishkek = product(), karakol = product();
        karakol.setCity(City.KARAKOL);
        em.flush();
        for (Product p : List.of(bishkek,karakol)) {
            mvc.perform(post("/api/v1/cart/items").session(session).with(csrf()).param("city",p.getCity().name())
                    .contentType("application/json").content("{\"productId\":"+p.getId()+",\"quantity\":1}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].product.city").value(p.getCity().name()));
        }
        mvc.perform(delete("/api/v1/cart").session(session).with(csrf())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/cart").session(session)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/cart").session(session).param("city","KARAKOL"))
                .andExpect(jsonPath("$[0].product.id").value(karakol.getId()));
        var request = new MockHttpServletRequest();
        request.setParameter("city","KARAKOL");
        var local = new CheckoutController.Line(karakol.getId(),1,karakol.getCurrentPrice());
        var other = new CheckoutController.Line(bishkek.getId(),1,bishkek.getCurrentPrice());
        var result = checkout.checkout(new CheckoutController.Checkout("local",List.of(local)),request);
        assertThat(result.get("message")).contains("Каракол","?city=KARAKOL");
        assertThatThrownBy(() -> checkout.checkout(new CheckoutController.Checkout("mixed",List.of(local,other)),request))
                .isInstanceOf(BusinessException.class).hasMessageContaining("городе");
    }

    @Test void colorsUseOwnStockPhotosAndCheckoutWithinBranch() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        Product white=product();
        String group=white.getSku();
        white.setColorGroup(group); white.setColorName("Белый"); white.setColorHex("#FFFFFF");
        white.addImage(ProductImage.builder().imageUrl("/white.jpg").altText("Белый").build());
        Product dark=Product.builder().brand(white.getBrand()).category(white.getCategory())
                .sku(group+"-dark").slug(group+"-dark").name("Тестовая техника").published(true)
                .colorGroup(group).colorName("Графит").colorHex("#343434")
                .stockQuantity(1).currentPrice(BigDecimal.TEN).build();
        dark.addImage(ProductImage.builder().imageUrl("/dark.jpg").altText("Графит").build());
        em.persist(dark);
        for (City city : City.values()) {
            em.persist(Product.builder().brand(white.getBrand()).category(white.getCategory())
                    .sku(group+city).slug(group+city).city(city).name("Скрытый")
                    .colorGroup(group).colorName("Синий").colorHex("#223399")
                    .published(city==City.KARAKOL).build());
        }
        em.flush(); em.clear();
        mvc.perform(get("/api/v1/products/"+white.getSlug())).andExpect(status().isOk())
                .andExpect(jsonPath("$.images[0].imageUrl").value("/white.jpg"))
                .andExpect(jsonPath("$.otherColors.length()").value(1))
                .andExpect(jsonPath("$.otherColors[0].images[0].imageUrl").value("/dark.jpg"))
                .andExpect(jsonPath("$.otherColors[0].stockQuantity").value(1))
                .andExpect(jsonPath("$.otherColors[0].otherColors.length()").value(0));
        mvc.perform(get("/api/v1/store/products").param("category",group).param("sort","price-asc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].colorName").value("Графит"));
        mvc.perform(get("/api/v1/store/products").param("category",group).param("min","100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].colorName").value("Белый"));
        mvc.perform(get("/api/v1/store/products").param("q",dark.getSku()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(dark.getId()));
        var result=checkout.checkout(new CheckoutController.Checkout(group,List.of(
                new CheckoutController.Line(dark.getId(),1,BigDecimal.TEN),
                new CheckoutController.Line(white.getId(),1,white.getCurrentPrice()))),new MockHttpServletRequest());
        assertThat(result.get("message")).contains("Графит", "Белый", dark.getSku(), white.getSku());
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
