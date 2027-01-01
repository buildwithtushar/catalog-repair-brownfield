package com.codewalnut.catalog;

import static com.codewalnut.catalog.CatalogQueryFixtures.givenProducts;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class CatalogCategoryTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final CatalogService service = new CatalogService(mongo);

    @ParameterizedTest
    @ValueSource(strings = {"TOOL", "tools", "INVALID", "ELECTRON"})
    void rejectsInvalidCategoriesBeforeReadingMongo(String category) {
        assertThatThrownBy(() -> service.search("Alpha", category, 0, 20))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(mongo);
    }

    @Test
    void combinesTrimmedCategoryWithNamePrefix() {
        givenProducts(mongo, List.of(
                new Product("1", "Alpha Drill", "alpha drill", "TOOLS", 100, true),
                new Product("2", "Alpha Notebook", "alpha notebook", "OFFICE", 200, true),
                new Product("3", "Beta Drill", "beta drill", "TOOLS", 300, true)));

        assertThat(service.search("Alpha", " TOOLS ", 0, 20).total()).isEqualTo(1);
        assertThat(service.search("Alpha", " ", 0, 20).total()).isEqualTo(2);
        assertThat(service.search("Alpha", "OFFICE", 0, 20).total()).isEqualTo(1);
    }
}
