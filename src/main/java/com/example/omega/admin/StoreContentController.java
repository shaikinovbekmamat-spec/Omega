package com.example.omega.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api/v1/store")
@RequiredArgsConstructor
public class StoreContentController {
    private final JdbcTemplate db;
    @GetMapping("/content") public Map<String,Object> content() {
        return Map.of("banners",db.queryForList("SELECT title,description,image_url,mobile_image_url,link_url FROM banners WHERE published=true AND (valid_from IS NULL OR valid_from<=now()) AND (valid_until IS NULL OR valid_until>now()) ORDER BY display_order,id"),
          "benefits",db.queryForList("SELECT title,description FROM benefits WHERE published=true ORDER BY display_order,id"));
    }
    @GetMapping("/pages/{slug}") public Map<String,Object> page(@PathVariable String slug) {
        var pages=db.queryForList("SELECT title,content,seo_title,seo_description FROM pages WHERE slug=? AND published=true",slug);
        return pages.isEmpty()?Map.of():pages.getFirst();
    }
    @GetMapping("/media/{id}") public ResponseEntity<byte[]> media(@PathVariable UUID id) {
        var result=db.query("SELECT data FROM media_files WHERE id=?",(rs,n)->rs.getBytes(1),id);
        if(result.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(365)).cachePublic().immutable()).body(result.getFirst());
    }
}
