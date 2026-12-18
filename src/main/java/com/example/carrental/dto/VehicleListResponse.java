package com.example.carrental.dto;

import com.example.carrental.model.Vehicle;
import java.util.List;

public record VehicleListResponse(
        List<Vehicle> data,
        int page,
        int limit,
        int total,
        int totalPages
) {
}
