package com.codewalnut.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

class CatalogVisibilityTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final CatalogService service = new CatalogService(mongo);

    @Test
    void searchExcludesInactiveProductsFromItemsAndTotal() {
        when(mongo.findAll(Product.class)).thenReturn(List.of(
                new Product("active", "Alpha Drill", "alpha drill", "TOOLS", 1000, true),
                new Product("hidden", "Alpha Hidden", "alpha hidden", "TOOLS", 500, false)));

        SearchResponse result = service.search("Alpha", "", 0, 20);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.items()).noneMatch(product -> product.id().equals("hidden"));
    }

    @Test
    void hiddenProductDoesNotCountAsAnExactNameMatch() {
        when(mongo.findAll(Product.class)).thenReturn(List.of(
                new Product("hidden", "Alpha Hidden", "alpha hidden", "TOOLS", 500, false)));

        SearchResponse result = service.search("Alpha Hidden", "", 0, 20);

        assertThat(result.total()).isZero();
        assertThat(result.items()).isEmpty();
    }

    @Test
    void unhiddenProductCanBeFoundAgain() {
        when(mongo.findAll(Product.class)).thenReturn(List.of(
                new Product("restored", "Alpha Hidden", "alpha hidden", "TOOLS", 500, true)));

        assertThat(service.search("Alpha Hidden", "", 0, 20).total()).isEqualTo(1);
    }
}
