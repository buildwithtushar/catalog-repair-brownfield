package com.codewalnut.catalog;

import static com.codewalnut.catalog.CatalogQueryFixtures.givenProducts;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

class CatalogPaginationTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final CatalogService service = new CatalogService(mongo);

    @Test
    void returnsFirstNextAndOutOfRangePagesWithUnchangedTotals() {
        givenProducts(mongo, List.of(
                new Product("1", "Alpha One", "alpha one", "TOOLS", 100, true),
                new Product("2", "Alpha Two", "alpha two", "TOOLS", 200, true),
                new Product("3", "Alpha Three", "alpha three", "TOOLS", 300, true)));

        SearchResponse first = service.search("alpha", "TOOLS", 0, 2);
        SearchResponse second = service.search("alpha", "TOOLS", 1, 2);
        SearchResponse beyond = service.search("alpha", "TOOLS", 2, 2);

        assertThat(first.items()).extracting(SearchResponse.ProductView::id).containsExactly("1", "3");
        assertThat(second.items()).extracting(SearchResponse.ProductView::id).containsExactly("2");
        assertThat(beyond.items()).isEmpty();
        for (SearchResponse result : List.of(first, second, beyond)) {
            assertThat(result.total()).isEqualTo(3);
            assertThat(result.totalPages()).isEqualTo(2);
        }
    }

    @ParameterizedTest
    @CsvSource({"-1,20", "1001,20", "0,0", "0,101"})
    void rejectsInvalidBoundsBeforeReadingMongo(int page, int size) {
        assertBadRequest(() -> service.search("", "", page, size));
        verifyNoInteractions(mongo);
    }

    @Test
    void validatesQueryLengthAfterTrimming() {
        assertBadRequest(() -> service.search("x".repeat(81), "", 0, 20));
        verifyNoInteractions(mongo);
        assertThat(service.search("  " + "x".repeat(80) + "  ", "", 1000, 100).total()).isZero();
    }

    @Test
    void noMatchesHaveZeroPages() {
        SearchResponse result = service.search("missing", "", 0, 20);
        assertThat(result.items()).isEmpty();
        assertThat(result.total()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    @Test
    void nonNumericParametersReturnBadRequest() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new CatalogController(service)).build();
        mvc.perform(get("/api/products/search").param("size", "abc"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/products/search").param("page", "abc"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(mongo);
    }

    private static void assertBadRequest(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
