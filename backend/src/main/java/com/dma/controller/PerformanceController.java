package com.dma.controller;

import com.dma.dto.Dtos.PerformanceRequest;
import com.dma.entity.PerformanceRecord;
import com.dma.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.util.*;

@RestController @RequestMapping("/api/performance")
public class PerformanceController {
    private final PerformanceService svc; private final AuthService auth;
    public PerformanceController(PerformanceService svc, AuthService auth) { this.svc = svc; this.auth = auth; }

    @PostMapping public PerformanceRecord add(Authentication a, @Valid @RequestBody PerformanceRequest r) { return svc.add(auth.uid(a), r); }
    @DeleteMapping("/{id}") public Map<String, String> delete(Authentication a, @PathVariable long id) { svc.delete(auth.uid(a), id); return Map.of("message", "Record deleted"); }

    @GetMapping public List<Map<String, Object>> list(Authentication a, @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) { return svc.list(auth.uid(a), campaignId, from, to); }

    @GetMapping("/analytics") public Map<String, Object> analytics(Authentication a, @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) { return svc.analytics(auth.uid(a), campaignId, from, to); }

    @PostMapping("/import") public Map<String, Object> importCsv(Authentication a, @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long campaignId) { return svc.importCsv(auth.uid(a), file, campaignId); }
}
