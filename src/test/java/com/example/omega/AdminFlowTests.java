package com.example.omega;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.UUID;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class AdminFlowTests {
 @Autowired WebApplicationContext context;
 @Autowired JdbcTemplate db;
 MockMvc mvc(){return MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();}
 String account(String role){String email=UUID.randomUUID()+"@admin.test";Long id=db.queryForObject("INSERT INTO users(email,password) VALUES (?,?) RETURNING id",Long.class,email,"unused");db.update("INSERT INTO user_roles(user_id,role) VALUES (?,?)",id,role);return email;}
 @Test void adminRequiresRealRoleAndManagerCannotEditSettings() throws Exception {
  String customer=account("CUSTOMER"),manager=account("MANAGER"),admin=account("ADMIN");
  mvc().perform(get("/api/v1/admin/products")).andExpect(status().isUnauthorized());
  mvc().perform(get("/api/v1/admin/products").with(user(customer).roles("CUSTOMER"))).andExpect(status().isForbidden());
  mvc().perform(get("/api/v1/admin/products").with(user(customer).roles("ADMIN"))).andExpect(status().isForbidden());
  mvc().perform(get("/api/v1/admin/settings").with(user(manager).roles("MANAGER"))).andExpect(status().isForbidden());
  mvc().perform(get("/api/v1/admin/products").with(user(manager).roles("MANAGER"))).andExpect(status().isOk());
  mvc().perform(get("/api/v1/admin/users").with(user(admin).roles("ADMIN"))).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].password").doesNotExist());
  mvc().perform(post("/api/v1/admin/brands").with(user(admin).roles("ADMIN")).contentType("application/json").content("{}" )).andExpect(status().isForbidden());
 }
 @Test void crudPersistsAuditsAndRejectsConflictingEdits() throws Exception {
  String admin=account("ADMIN"),slug="brand-"+UUID.randomUUID();
  mvc().perform(post("/api/v1/admin/brands").with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content("{\"name\":\"Brand\",\"slug\":\""+slug+"\",\"published\":true}" )).andExpect(status().isOk());
  Long id=db.queryForObject("SELECT id FROM brands WHERE slug=?",Long.class,slug);
  String body="{\"version\":0,\"name\":\"Updated\",\"slug\":\""+slug+"\",\"published\":false}";
  mvc().perform(put("/api/v1/admin/brands/"+id).with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.published").value(false));
  mvc().perform(put("/api/v1/admin/brands/"+id).with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content(body)).andExpect(status().isConflict());
  assertThat(db.queryForObject("SELECT count(*) FROM audit_log WHERE entity_type='brands' AND entity_id=?",Long.class,id)).isEqualTo(2);
 }
 @Test void cannotRemoveOwnAdminOrPublishUnsafeLinks() throws Exception {
  String admin=account("ADMIN");Long id=db.queryForObject("SELECT id FROM users WHERE email=?",Long.class,admin);
  mvc().perform(put("/api/v1/admin/users/"+id).with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content("{\"version\":0,\"enabled\":true,\"roles\":[\"CUSTOMER\"]}" )).andExpect(status().isBadRequest());
  mvc().perform(post("/api/v1/admin/banners").with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content("{\"title\":\"Unsafe\",\"image_url\":\"javascript:alert(1)\"}" )).andExpect(status().isBadRequest());
 }
 @Test void managerCanFilterAndReassignProductsByCity() throws Exception {
  String manager=account("MANAGER"),sku=UUID.randomUUID().toString();
  Long brand=db.queryForObject("INSERT INTO brands(name,slug) VALUES ('Brand',?) RETURNING id",Long.class,sku);
  Long category=db.queryForObject("INSERT INTO categories(name,slug) VALUES ('Category',?) RETURNING id",Long.class,sku);
  Long id=db.queryForObject("INSERT INTO products(name,sku,slug,brand_id,category_id) VALUES ('Item',?,?,?,?) RETURNING id",Long.class,sku,sku,brand,category);
  mvc().perform(get("/api/v1/admin/products").param("q",sku).param("city","BISHKEK").with(user(manager).roles("MANAGER")))
      .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
  mvc().perform(post("/api/v1/admin/products/bulk").with(user(manager).roles("MANAGER")).with(csrf())
      .contentType("application/json").content("{\"ids\":["+id+"],\"field\":\"city\",\"value\":\"KARAKOL\"}"))
      .andExpect(status().isOk());
  mvc().perform(get("/api/v1/admin/products").param("q",sku).param("city","BISHKEK").with(user(manager).roles("MANAGER")))
      .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
  mvc().perform(get("/api/v1/admin/products").param("q",sku).param("city","KARAKOL").with(user(manager).roles("MANAGER")))
      .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].city").value("KARAKOL"));
 }
 @Test void managerCanImportAndUpdateIndividualColors() throws Exception {
  String manager=account("MANAGER"),group=UUID.randomUUID().toString();
  Long brand=db.queryForObject("INSERT INTO brands(name,slug) VALUES (?,?) RETURNING id",Long.class,group,group);
  Long category=db.queryForObject("INSERT INTO categories(name,slug) VALUES ('Category',?) RETURNING id",Long.class,group);
  String row="""
   {"name":"Модель","brand_id":%d,"category_id":%d,"color_group":"%s","published":true,
    "sku":"%s","slug":"%s","color_name":"%s","color_hex":"%s","images":"%s","current_price":%d,"stock_quantity":3}
   """;
  String white=row.formatted(brand,category,group,group,group,"Белый","#ffffff","/w1.jpg|/w2.jpg",100);
  String black=row.formatted(brand,category,group,group+"b",group+"b","Чёрный","#000000","/b.jpg",120);
  String duplicate=row.formatted(brand,category,group,group+"c",group+"c","Чёрный","#000000","/c.jpg",150);
  String bad=row.formatted(brand,category,group,group+"x",group+"x","Зелёный","X","/x.jpg",110);
  var client=mvc();
  client.perform(post("/api/v1/admin/products/import").with(user(manager).roles("MANAGER")).with(csrf())
      .contentType("application/json").content("{\"preview\":false,\"rows\":["+white+","+black+","+duplicate+","+bad+"]}"))
      .andExpect(status().isOk()).andExpect(jsonPath("$[0].ok").value(true)).andExpect(jsonPath("$[1].ok").value(true))
      .andExpect(jsonPath("$[2].ok").value(false)).andExpect(jsonPath("$[3].ok").value(false));
  client.perform(post("/api/v1/admin/products/import").with(user(manager).roles("MANAGER")).with(csrf())
      .contentType("application/json").content("{\"preview\":false,\"rows\":[{\"sku\":\""+group+"b\",\"images\":\"/dark.jpg\",\"current_price\":130}]}"))
      .andExpect(status().isOk()).andExpect(jsonPath("$[0].ok").value(true));
  client.perform(get("/api/v1/products/"+group)).andExpect(status().isOk())
      .andExpect(jsonPath("$.images.length()").value(2)).andExpect(jsonPath("$.images[1].imageUrl").value("/w2.jpg"))
      .andExpect(jsonPath("$.currentPrice").value(100)).andExpect(jsonPath("$.stockQuantity").value(3))
      .andExpect(jsonPath("$.otherColors.length()").value(1)).andExpect(jsonPath("$.otherColors[0].images[0].imageUrl").value("/dark.jpg"))
      .andExpect(jsonPath("$.otherColors[0].currentPrice").value(130));
 }
 @Test void categoryCyclesAreRejected() throws Exception {
  String admin=account("ADMIN"),slug="category-"+UUID.randomUUID();Long id=db.queryForObject("INSERT INTO categories(name,slug) VALUES ('Category',?) RETURNING id",Long.class,slug);
  mvc().perform(put("/api/v1/admin/categories/"+id).with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content("{\"version\":0,\"name\":\"Category\",\"slug\":\""+slug+"\",\"parent_id\":"+id+"}" )).andExpect(status().isBadRequest());
 }
}
