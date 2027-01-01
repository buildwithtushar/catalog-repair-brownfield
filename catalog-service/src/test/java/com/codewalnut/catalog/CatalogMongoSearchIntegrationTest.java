package com.codewalnut.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.mongodb.core.MongoTemplate;

@EnabledIfEnvironmentVariable(named = "CATALOG_MONGO_TEST_URI", matches = ".+")
class CatalogMongoSearchIntegrationTest {
    private static final String DATABASE = "catalog_test_" + UUID.randomUUID().toString().replace("-", "");
    private static MongoClient client;
    private static CatalogService service;

    @BeforeAll
    static void setUp() {
        client = MongoClients.create(System.getenv("CATALOG_MONGO_TEST_URI"));
        MongoTemplate mongo = new MongoTemplate(client, DATABASE);
        new CatalogIndexes(mongo).run(null);
        mongo.insert(List.of(
                new Product("2", "Alpha Drill", "alpha drill", "TOOLS", 100, true),
                new Product("1", "Alpha Drill", "alpha drill", "TOOLS", 200, true),
                new Product("3", "Alpha Saw", "alpha saw", "TOOLS", 50, true),
                new Product("4", "Alpha Hidden", "alpha hidden", "TOOLS", 10, false),
                new Product("5", "Alpha Notebook", "alpha notebook", "OFFICE", 30, true),
                new Product("6", "A+B Adapter", "a+b adapter", "ELECTRONICS", 40, true),
                new Product("7", "AB Adapter", "ab adapter", "ELECTRONICS", 50, true)),
                Product.class);
        service = new CatalogService(mongo);
    }

    @AfterAll
    static void cleanUp() {
        if (client != null) {
            try {
                client.getDatabase(DATABASE).drop();
            } finally {
                client.close();
            }
        }
    }

    @Test
    void filtersAndPaginatesInStableOrder() {
        SearchResponse first = service.search(" ALPHA ", " TOOLS ", 0, 2);
        SearchResponse second = service.search("alpha", "TOOLS", 1, 2);
        SearchResponse beyond = service.search("alpha", "TOOLS", 2, 2);
        assertThat(first.items()).extracting(SearchResponse.ProductView::id).containsExactly("1", "2");
        assertThat(second.items()).extracting(SearchResponse.ProductView::id).containsExactly("3");
        assertThat(beyond.items()).isEmpty();
        assertThat(first.total()).isEqualTo(3);
        assertThat(first.totalPages()).isEqualTo(2);
        assertThat(beyond.total()).isEqualTo(3);
    }

    @Test
    void treatsRegexCharactersLiterally() {
        assertThat(service.search("A+B", "", 0, 20).items())
                .extracting(SearchResponse.ProductView::id).containsExactly("6");
        assertThat(service.search(".*", "", 0, 20).total()).isZero();
        assertThat(service.search("[", "", 0, 20).total()).isZero();
    }
}
