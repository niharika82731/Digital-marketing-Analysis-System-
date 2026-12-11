package com.dma.controller;

import com.dma.dto.Dtos.*;
import com.dma.entity.GeneratedAdvertisement;
import com.dma.service.*;
import com.dma.util.AdTemplates;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/ads")
public class AdController {
    private final AdService svc; private final AuthService auth;
    public AdController(AdService svc, AuthService auth) { this.svc = svc; this.auth = auth; }

    @PostMapping("/generate") public AdTemplates.Content generate(@Valid @RequestBody GenerateRequest r) { return svc.generate(r); }
    @PostMapping("/generated") public GeneratedAdvertisement save(Authentication a, @Valid @RequestBody SaveGeneratedRequest r) { return svc.save(auth.uid(a), r); }
    @GetMapping("/generated") public List<GeneratedAdvertisement> list(Authentication a) { return svc.list(auth.uid(a)); }
    @DeleteMapping("/generated/{id}") public Map<String, String> delete(Authentication a, @PathVariable long id) { svc.delete(auth.uid(a), id); return Map.of("message", "Deleted"); }
}
