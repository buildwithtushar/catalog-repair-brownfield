package com.codewalnut.catalog;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CatalogController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.jwt-secret=test-only-signing-key-at-least-32-bytes")
class CatalogAuthorizationTest {
    @Autowired MockMvc mvc;
    @MockitoBean CatalogService service;

    @Test
    void viewerCannotUpdateVisibility() throws Exception {
        mvc.perform(patch("/api/products/FIX-001/visibility")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VIEWER")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void adminCanUpdateVisibility() throws Exception {
        mvc.perform(patch("/api/products/FIX-001/visibility")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isNoContent());
        verify(service).setVisibility("FIX-001", false);
    }

    @Test
    void missingOrInvalidTokenIsUnauthorized() throws Exception {
        mvc.perform(patch("/api/products/FIX-001/visibility")
                .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/products/FIX-001/visibility")
                .header("Authorization", "Bearer invalid-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
