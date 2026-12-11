package com.dma;

import com.dma.config.SecurityConfig;
import com.dma.controller.HealthController;
import com.dma.exception.ApiException;
import com.dma.security.JwtUtil;
import com.dma.service.MlClient;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ProdConfigTests {

    @Test
    void healthEndpointReturnsOk() {
        HealthController controller = new HealthController();
        assertEquals(Map.of("status", "ok"), controller.health());
    }

    @Test
    void jwtRejectsShortSecretAndRoundTripsValidToken() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("too-short", 60_000));
        JwtUtil jwt = new JwtUtil("0123456789abcdef0123456789abcdef", 60_000);
        String token = jwt.generate("user@example.com");
        assertEquals("user@example.com", jwt.extractEmail(token));
    }

    @Test
    void corsNormalizesWhitespaceAndTrailingSlashes() throws Exception {
        SecurityConfig cfg = new SecurityConfig();
        CorsConfigurationSource source = (CorsConfigurationSource) ReflectionTestUtils.invokeMethod(
            cfg, "corsConfigurationSource", " https://app.vercel.app/ , http://localhost:5173/ ");
        assertNotNull(source);
        CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/health"));
        assertNotNull(cors);
        assertEquals(List.of("https://app.vercel.app", "http://localhost:5173"), cors.getAllowedOrigins());
        assertTrue(cors.getExposedHeaders().contains("Content-Disposition"));
    }

    @Test
    void mlClientSendsApiKeyAndHidesInternalUrlOnError() {
        MlClient client = new MlClient("https://internal-ml.example.com/", "my-secret-key");
        RestTemplate rt = (RestTemplate) ReflectionTestUtils.getField(client, "rest");
        MockRestServiceServer server = MockRestServiceServer.bindTo(rt).build();

        server.expect(requestTo("https://internal-ml.example.com/health"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header("X-ML-API-Key", "my-secret-key"))
            .andRespond(withSuccess("{\"status\":\"ok\"}", MediaType.APPLICATION_JSON));

        assertEquals("ok", client.get("/health").get("status"));
        server.verify();

        MockRestServiceServer failServer = MockRestServiceServer.bindTo(rt).build();
        failServer.expect(times(2), requestTo("https://internal-ml.example.com/health"))
            .andRespond(withServiceUnavailable());

        ApiException ex = assertThrows(ApiException.class, () -> client.get("/health"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertFalse(ex.getMessage().contains("internal-ml.example.com"));
        failServer.verify();
    }
}
