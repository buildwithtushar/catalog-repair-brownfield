package com.codewalnut.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

class CatalogNameSearchTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final CatalogService service = new CatalogService(mongo);

    @Test
    void treatsPlusAsALiteralPrefix() {
        when(mongo.findAll(Product.class)).thenReturn(List.of(
                new Product("1", "A+B Adapter", "a+b adapter", "ELECTRONICS", 100, true),
                new Product("2", "A+B Cable", "a+b cable", "ELECTRONICS", 200, true),
                new Product("3", "AB Adapter", "ab adapter", "ELECTRONICS", 300, true)));

        assertThat(service.search("A+B", "", 0, 20).total()).isEqualTo(2);
        assertThat(service.search("AB", "", 0, 20).total()).isEqualTo(1);
    }

    @Test
    void treatsRegexMetacharactersLiterally() {
        when(mongo.findAll(Product.class)).thenReturn(List.of(
                new Product("1", "Alpha Drill", "alpha drill", "TOOLS", 100, true),
                new Product("2", ".* Adapter", ".* adapter", "ELECTRONICS", 200, true)));

        assertThat(service.search(".*", "", 0, 20).total()).isEqualTo(1);
        assertThat(service.search("[", "", 0, 20).total()).isZero();
    }

    @Test
    void trimsAndIgnoresCaseForPrefixes() {
        when(mongo.findAll(Product.class)).thenReturn(List.of(
                new Product("1", "Alpha Drill", "alpha drill", "TOOLS", 100, true),
                new Product("2", "Alpha Hidden", "alpha hidden", "TOOLS", 200, false)));

        assertThat(service.search("  ALpHa  ", "", 0, 20).total()).isEqualTo(1);
        assertThat(service.search("alpha", "", 0, 20).total()).isEqualTo(1);
    }
}
