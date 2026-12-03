package com.arcteryx.console.controller;

import com.arcteryx.console.entity.IpResource;
import com.arcteryx.console.service.IpPoolService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ips")
@CrossOrigin(origins = "http://localhost:5173")
public class IpPoolController {
    private final IpPoolService service;

    public IpPoolController(IpPoolService service) {
        this.service = service;
    }

    @GetMapping
    public List<IpResource> list() {
        return service.findAll();
    }

    @PostMapping
    public ResponseEntity<IpResource> create(@RequestBody IpResource resource) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(resource));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/use")
    public ResponseEntity<IpResource> recordUse(@PathVariable Long id) {
        return ResponseEntity.ok(service.recordUse(id));
    }
}
