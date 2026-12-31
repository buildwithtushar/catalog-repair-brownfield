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

        String normalizedCategory = category == null ? "" : category.trim();
        if (!normalizedCategory.isEmpty() && !VALID_CATEGORIES.contains(normalizedCategory)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid category");
        }

        String namePrefix = q.trim().toLowerCase(Locale.ROOT);
        List<Product> matches=mongo.findAll(Product.class).stream()
            .filter(Product::active)
            .filter(p -> p.nameKey().startsWith(namePrefix))
            .filter(p -> normalizedCategory.isEmpty() || normalizedCategory.equals(p.category()))
            .sorted(Comparator.comparing(Product::priceCents))
            .toList();
        int start=Math.min(matches.size(),Math.max(0,(page+1)*size));
        int end=Math.min(matches.size(),Math.max(start,start+size));
        List<SearchResponse.ProductView> items=matches.subList(start,end).stream().map(SearchResponse.ProductView::from).toList();
        return new SearchResponse(items,page,size,matches.size(),size>0?(matches.size()+size-1L)/size:0);

    }
    public void setVisibility(String id, boolean active) {

        var result=mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("active",active),Product.class);
        if(result.getMatchedCount()==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Unknown product");

    }
}
