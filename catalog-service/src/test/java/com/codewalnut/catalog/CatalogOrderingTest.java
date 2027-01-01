package com.codewalnut.catalog;

import static com.codewalnut.catalog.CatalogQueryFixtures.givenProducts;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

class CatalogOrderingTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final CatalogService service = new CatalogService(mongo);

    @Test
    void ordersByNameKeyThenIdAcrossPagesRegardlessOfPriceOrInputOrder() {
        givenProducts(mongo, List.of(
                new Product("3", "Alpha Drill", "alpha drill", "TOOLS", 100, true),
                new Product("4", "Alpha Saw", "alpha saw", "TOOLS", 50, true),
                new Product("2", "Alpha Drill", "alpha drill", "TOOLS", 200, true),
                new Product("1", "Alpha Adapter", "alpha adapter", "TOOLS", 300, true)));

        SearchResponse first = service.search("alpha", "TOOLS", 0, 2);
        SearchResponse second = service.search("alpha", "TOOLS", 1, 2);
        SearchResponse repeat = service.search("alpha", "TOOLS", 0, 2);

        assertThat(first.items()).extracting(SearchResponse.ProductView::id).containsExactly("1", "2");
        assertThat(second.items()).extracting(SearchResponse.ProductView::id).containsExactly("3", "4");
        assertThat(repeat.items()).isEqualTo(first.items());
        assertThat(first.total()).isEqualTo(4);
        assertThat(second.totalPages()).isEqualTo(2);
    }
}
