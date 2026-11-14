package com.example.omega;

import com.example.omega.catalog.domain.*;
import com.example.omega.catalog.dto.ProductResponse;
import com.example.omega.catalog.service.ProductQueryService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CatalogRegressionTests {
    @Autowired EntityManager em;
    @Autowired ProductQueryService catalog;

    @Test
    void publicCatalogExcludesDraftsAndUnpublishedProducts() {
        Product visible = product(true);
        Product draft = product(false);
        em.flush();
        assertThat(catalog.findAllPublished(PageRequest.of(0, 1000)).getContent())
                .extracting(ProductResponse::id).contains(visible.getId()).doesNotContain(draft.getId());
        assertThat(catalog.findBySlugWithDetails(draft.getSlug())).isEmpty();
    }

    @Test
    void responsesSerializeImagesAndCategoryHierarchyWithoutRecursion() {
        Product product = product(true);
        Category parent = Category.builder().name("Parent").slug(UUID.randomUUID().toString()).build();
        em.persist(parent);
        parent.addChild(product.getCategory());
        product.addImage(ProductImage.builder().imageUrl("/test.png").altText("Test image").build());
        em.flush();
        ProductResponse response = catalog.findBySlugWithDetails(product.getSlug()).orElseThrow();
        em.clear();
        String json = JsonMapper.builder().build().writeValueAsString(response);
        assertThat(json).contains("/test.png", "parentId").doesNotContain("hibernateLazyInitializer");
        assertThat(response.images()).hasSize(1);
    }

    @Test
    void pageSizesRemainIndependentAndUnpublishingIsImmediatelyVisible() {
        Product first = product(true);
        product(true);
        em.flush();
        assertThat(catalog.findNewProducts(PageRequest.of(0, 1)).getContent()).hasSize(1);
        assertThat(catalog.findNewProducts(PageRequest.of(0, 2)).getContent()).hasSize(2);
        assertThat(catalog.findBySlugWithDetails(first.getSlug())).isPresent();
        first.setPublished(false);
        em.flush();
        assertThat(catalog.findBySlugWithDetails(first.getSlug())).isEmpty();
    }

    private Product product(boolean published) {
        String key = UUID.randomUUID().toString();
        Brand brand = Brand.builder().name(key).slug(key).build();
        Category category = Category.builder().name(key).slug(key).build();
        em.persist(brand);
        em.persist(category);
        Product product = Product.builder().sku(key).slug(key).name("Regression test")
                .brand(brand).category(category).currentPrice(BigDecimal.TEN)
                .published(published).isNew(true).build();
        em.persist(product);
        return product;
    }
}
