package com.arcteryx.console.controller;

import com.arcteryx.console.entity.PurchaseResult;
import com.arcteryx.console.service.PurchaseService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchases")
@CrossOrigin(origins = "http://localhost:5173")
public class PurchaseController {
    private final PurchaseService service;

    public PurchaseController(PurchaseService service) {
        this.service = service;
    }

    @GetMapping
    public List<PurchaseResult> list() {
        return service.findAll();
    }

    @PostMapping
    public PurchaseResult create(@RequestBody PurchaseResult result) {
        return service.create(result);
    }
}
