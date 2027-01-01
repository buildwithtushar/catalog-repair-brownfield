package com.codewalnut.catalog;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogService {
    private static final Set<String> VALID_CATEGORIES = Set.of("TOOLS", "OFFICE", "ELECTRONICS");
    private static final Sort SEARCH_ORDER = Sort.by(Sort.Direction.ASC, "nameKey", "_id");
    private final MongoTemplate mongo;

    public CatalogService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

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

        String prefix = trimmedQuery.toLowerCase(Locale.ROOT);
        long total = mongo.count(searchQuery(prefix, normalizedCategory), Product.class);
        Query pageQuery = searchQuery(prefix, normalizedCategory)
                .with(SEARCH_ORDER)
                .skip((long) page * size)
                .limit(size);
        var items = mongo.find(pageQuery, Product.class).stream()
                .map(SearchResponse.ProductView::from)
                .toList();
        long totalPages = (total + size - 1) / size;
        return new SearchResponse(items, page, size, total, totalPages);
    }

    private Query searchQuery(String prefix, String category) {
        Criteria criteria = Criteria.where("active").is(true);
        if (!category.isEmpty()) {
            criteria.and("category").is(category);
        }
        if (!prefix.isEmpty()) {
            // Escape only regex metacharacters so MongoDB can still use the anchored prefix.
            StringBuilder escaped = new StringBuilder(prefix.length());
            for (char c : prefix.toCharArray()) {
                if ("\\.^$|?*+()[]{}".indexOf(c) >= 0) {
                    escaped.append('\\');
                }
                escaped.append(c);
            }
            criteria.and("nameKey").regex(Pattern.compile("^" + escaped));
        }
        return Query.query(criteria);
    }

    public void setVisibility(String id, boolean active) {
        var result = mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),
                new Update().set("active", active), Product.class);
        if (result.getMatchedCount() == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown product");
        }
    }
}
