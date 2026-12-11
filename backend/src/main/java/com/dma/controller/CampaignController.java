package com.dma.controller;

import com.dma.dto.Dtos.CampaignRequest;
import com.dma.entity.Campaign;
import com.dma.entity.Enums.*;
import com.dma.service.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/campaigns")
public class CampaignController {
    private final CampaignService svc; private final AuthService auth;
    public CampaignController(CampaignService svc, AuthService auth) { this.svc = svc; this.auth = auth; }

    @GetMapping public List<Campaign> list(Authentication a, @RequestParam(required = false) String q,
            @RequestParam(required = false) Platform platform, @RequestParam(required = false) CampaignStatus status) { return svc.list(auth.uid(a), q, platform, status); }
    @GetMapping("/{id}") public Map<String, Object> detail(Authentication a, @PathVariable long id) { return svc.detail(auth.uid(a), id); }
    @PostMapping public Campaign create(Authentication a, @Valid @RequestBody CampaignRequest r) { return svc.create(auth.uid(a), r); }
    @PutMapping("/{id}") public Campaign update(Authentication a, @PathVariable long id, @Valid @RequestBody CampaignRequest r) { return svc.update(auth.uid(a), id, r); }
    @DeleteMapping("/{id}") public Map<String, String> delete(Authentication a, @PathVariable long id) { svc.delete(auth.uid(a), id); return Map.of("message", "Campaign deleted"); }
}
