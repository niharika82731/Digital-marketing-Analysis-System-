package com.dma.controller;

import com.dma.dto.Dtos.PredictionRequest;
import com.dma.entity.Prediction;
import com.dma.service.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/predictions")
public class PredictionController {
    private final PredictionService svc; private final AuthService auth;
    public PredictionController(PredictionService svc, AuthService auth) { this.svc = svc; this.auth = auth; }

    @GetMapping("/model-info") public Map<String, Object> info() { return svc.modelInfo(); }
    @GetMapping("/health") public Map<String, Object> health() { return svc.health(); }
    @PostMapping public Map<String, Object> predict(Authentication a, @Valid @RequestBody PredictionRequest r) { return svc.predict(auth.uid(a), r); }
    @GetMapping public List<Prediction> history(Authentication a) { return svc.history(auth.uid(a)); }
}
