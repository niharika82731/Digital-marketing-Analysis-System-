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
    private final ObjectMapper mapper = new ObjectMapper();

    public MlClient(@Value("${app.ml-service-url}") String base) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5000); f.setReadTimeout(120000);
        this.rest = new RestTemplate(f); this.base = base;
    }

    public Map<String, Object> get(String path) { return call(path, HttpMethod.GET, new HttpEntity<>(null)); }

    public Map<String, Object> postJson(String path, Object body) {
        HttpHeaders h = new HttpHeaders(); h.setContentType(MediaType.APPLICATION_JSON);
        return call(path, HttpMethod.POST, new HttpEntity<>(body, h));
    }

    public Map<String, Object> postFile(String path, String filename, byte[] bytes) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", new ByteArrayResource(bytes) { @Override public String getFilename() { return filename; } });
        HttpHeaders h = new HttpHeaders(); h.setContentType(MediaType.MULTIPART_FORM_DATA);
        return call(path, HttpMethod.POST, new HttpEntity<>(parts, h));
    }

    private Map<String, Object> call(String path, HttpMethod method, HttpEntity<?> entity) {
        try {
            return rest.exchange(base + path, method, entity, MAP).getBody();
        } catch (ResourceAccessException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The ML service is not reachable at " + base + ". Start it with: uvicorn app:app --port 8000");
        } catch (HttpStatusCodeException e) {
            int code = e.getStatusCode().value();
            throw new ApiException(code == 503 ? HttpStatus.SERVICE_UNAVAILABLE : code >= 500 ? HttpStatus.BAD_GATEWAY : HttpStatus.BAD_REQUEST, detail(e));
        }
    }

    private String detail(HttpStatusCodeException e) {
        try { JsonNode d = mapper.readTree(e.getResponseBodyAsString()).get("detail"); if (d != null) return d.isTextual() ? d.asText() : d.toString(); }
        catch (Exception ignored) { }
        return "The ML service rejected the request";
    }
}
