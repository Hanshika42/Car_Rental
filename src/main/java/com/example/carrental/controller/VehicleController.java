package com.example.carrental.controller;

import com.example.carrental.dto.VehicleListResponse;
import com.example.carrental.model.Vehicle;
import com.example.carrental.service.VehicleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @PostMapping
    public ResponseEntity<Vehicle> create(@RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.status(201).body(vehicleService.create(body));
    }

    @GetMapping
    public ResponseEntity<VehicleListResponse> getAll(
            @RequestParam Map<String, String> params) {
        return ResponseEntity.ok(vehicleService.getAll(params));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Vehicle> getById(@PathVariable String id) {
        return ResponseEntity.ok(vehicleService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Vehicle> update(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(vehicleService.update(id, body));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Vehicle> patch(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(vehicleService.patch(id, body));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        vehicleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
