package com.dma.controller;

import com.dma.service.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController @RequestMapping("/api/reports")
public class ReportController {
    private final ReportService svc; private final AuthService auth;
    public ReportController(ReportService svc, AuthService auth) { this.svc = svc; this.auth = auth; }

    @GetMapping("/campaign/{id}") public Map<String, Object> report(Authentication a, @PathVariable long id) { return svc.campaignReport(auth.uid(a), id); }

    @GetMapping("/campaign/{id}/csv")
    public ResponseEntity<byte[]> csv(Authentication a, @PathVariable long id) {
        byte[] body = svc.campaignCsv(auth.uid(a), id).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=campaign-" + id + "-report.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8)).body(body);
    }
}
