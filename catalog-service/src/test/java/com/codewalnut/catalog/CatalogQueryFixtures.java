package com.codewalnut.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.BsonRegularExpression;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

final class CatalogQueryFixtures {
    private CatalogQueryFixtures() {}

    static void givenProducts(MongoTemplate mongo, List<Product> products) {
        when(mongo.count(any(Query.class), eq(Product.class)))
                .thenAnswer(call -> (long) matching(call.getArgument(0), products).size());
        when(mongo.find(any(Query.class), eq(Product.class))).thenAnswer(call -> {
            Query query = call.getArgument(0);
            assertThat(query.getSortObject()).isEqualTo(new Document("nameKey", 1).append("_id", 1));
            return matching(query, products).stream()
                    .sorted(Comparator.comparing(Product::nameKey).thenComparing(Product::id))
                    .skip(query.getSkip()).limit(query.getLimit()).toList();
        });
    }

    private static List<Product> matching(Query query, List<Product> products) {
        Document filter = query.getQueryObject();
        assertThat(filter.get("active")).isEqualTo(true);
        Object regex = filter.get("nameKey");
        Pattern pattern = regex instanceof Pattern p ? p
                : regex instanceof BsonRegularExpression r ? Pattern.compile(r.getPattern()) : null;
        if (regex != null && pattern == null) {
            throw new AssertionError("Unexpected nameKey predicate: " + regex);
        }
        return products.stream()
                .filter(Product::active)
                .filter(p -> !filter.containsKey("category") || p.category().equals(filter.get("category")))
                .filter(p -> pattern == null || pattern.matcher(p.nameKey()).find())
                .toList();
    }
}
