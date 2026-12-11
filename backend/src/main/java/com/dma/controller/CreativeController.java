package com.dma.controller;

import com.dma.dto.Dtos.TextAdRequest;
import com.dma.entity.Enums.AdType;
import com.dma.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;

@RestController @RequestMapping("/api/creative")
public class CreativeController {
    private final CreativeService svc; private final AuthService auth;
    public CreativeController(CreativeService svc, AuthService auth) { this.svc = svc; this.auth = auth; }

    @PostMapping("/image") public Map<String, Object> image(Authentication a, @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long campaignId, @RequestParam(required = false) String title) { return svc.analyzeFile(auth.uid(a), file, AdType.IMAGE, campaignId, title); }
    @PostMapping("/video") public Map<String, Object> video(Authentication a, @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long campaignId, @RequestParam(required = false) String title) { return svc.analyzeFile(auth.uid(a), file, AdType.VIDEO, campaignId, title); }
    @PostMapping("/text") public Map<String, Object> text(Authentication a, @RequestBody TextAdRequest r) { return svc.analyzeText(auth.uid(a), r); }
    @GetMapping public List<Map<String, Object>> history(Authentication a) { return svc.history(auth.uid(a)); }
    @GetMapping("/{adId}") public Map<String, Object> get(Authentication a, @PathVariable long adId) { return svc.get(auth.uid(a), adId); }
}
