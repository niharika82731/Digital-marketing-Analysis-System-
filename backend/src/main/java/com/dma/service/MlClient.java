package com.dma.service;

import com.dma.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.*;
import java.util.Map;

/** Java -> Python bridge. All calls to the FastAPI ML service go through this class. */
@Component
public class MlClient {
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};
    private final RestTemplate rest;
    private final String base;
    private final String apiKey;
    private final ObjectMapper mapper = new ObjectMapper();

    public MlClient(
            @Value("${app.ml-service-url}") String base,
            @Value("${app.ml-api-key:}") String apiKey) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(25000);
        f.setReadTimeout(120000);
        this.rest = new RestTemplate(f);
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public Map<String, Object> get(String path) { return call(path, HttpMethod.GET, null); }

    public Map<String, Object> postJson(String path, Object body) {
        HttpHeaders h = baseHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        return call(path, HttpMethod.POST, new HttpEntity<>(body, h));
    }

    public Map<String, Object> postFile(String path, String filename, byte[] bytes) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", new ByteArrayResource(bytes) { @Override public String getFilename() { return filename; } });
        HttpHeaders h = baseHeaders();
        h.setContentType(MediaType.MULTIPART_FORM_DATA);
        return call(path, HttpMethod.POST, new HttpEntity<>(parts, h));
    }

    private HttpHeaders baseHeaders() {
        HttpHeaders h = new HttpHeaders();
        if (!apiKey.isEmpty()) h.set("X-ML-API-Key", apiKey);
        return h;
    }

    private Map<String, Object> call(String path, HttpMethod method, HttpEntity<?> entity) {
        HttpEntity<?> req = entity != null ? entity : new HttpEntity<>(baseHeaders());
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                return rest.exchange(base + path, method, req, MAP).getBody();
            } catch (ResourceAccessException e) {
                if (attempt == 0) { pauseBriefly(); continue; }
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The ML service is temporarily unavailable or waking up. Please try again in a moment.");
            } catch (HttpStatusCodeException e) {
                int code = e.getStatusCode().value();
                if (attempt == 0 && (code == 502 || code == 503 || code == 504)) { pauseBriefly(); continue; }
                throw new ApiException(code == 503 ? HttpStatus.SERVICE_UNAVAILABLE : code >= 500 ? HttpStatus.BAD_GATEWAY : HttpStatus.BAD_REQUEST, detail(e));
            }
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The ML service is temporarily unavailable.");
    }

    private static void pauseBriefly() {
        try { Thread.sleep(2000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
    }

    private String detail(HttpStatusCodeException e) {
        try { JsonNode d = mapper.readTree(e.getResponseBodyAsString()).get("detail"); if (d != null) return d.isTextual() ? d.asText() : d.toString(); }
        catch (Exception ignored) { }
        return "The ML service rejected the request";
    }
}
