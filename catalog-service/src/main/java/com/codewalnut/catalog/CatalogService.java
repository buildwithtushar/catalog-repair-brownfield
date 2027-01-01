package com.codewalnut.catalog;
import java.util.*;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Service
public class CatalogService {
    private static final Set<String> VALID_CATEGORIES = Set.of("TOOLS", "OFFICE", "ELECTRONICS");
    private final MongoTemplate mongo;
    public CatalogService(MongoTemplate mongo) { this.mongo=mongo; }
    public SearchResponse search(String q, String category, int page, int size) {

        if (page < 0 || page > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be between 0 and 1000");
        }
        if (size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Size must be between 1 and 100");
        }
        String trimmedQuery = q == null ? "" : q.trim();
        if (trimmedQuery.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query cannot exceed 80 characters");
        }

        String normalizedCategory = category == null ? "" : category.trim();
        if (!normalizedCategory.isEmpty() && !VALID_CATEGORIES.contains(normalizedCategory)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid category");
        }

        String namePrefix = trimmedQuery.toLowerCase(Locale.ROOT);
        List<Product> matches=mongo.findAll(Product.class).stream()
            .filter(Product::active)
            .filter(p -> p.nameKey().startsWith(namePrefix))
            .filter(p -> normalizedCategory.isEmpty() || normalizedCategory.equals(p.category()))
            .sorted(Comparator.comparing(Product::nameKey).thenComparing(Product::id))
            .toList();
        int start = Math.min(matches.size(), page * size);
        int end = Math.min(matches.size(), start + size);
        List<SearchResponse.ProductView> items=matches.subList(start,end).stream().map(SearchResponse.ProductView::from).toList();
        long total = matches.size();
        long totalPages = (total + size - 1) / size;
        return new SearchResponse(items, page, size, total, totalPages);

    }
    public void setVisibility(String id, boolean active) {

        var result=mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("active",active),Product.class);
        if(result.getMatchedCount()==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Unknown product");

    }
}
