package com.example.carrental.service;

import com.example.carrental.dto.VehicleListResponse;
import com.example.carrental.exception.ApiException;
import com.example.carrental.model.Vehicle;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class VehicleService {

    private final List<Vehicle> vehicles = new ArrayList<>();
    private int nextId = 1;

    private static final Set<String> TYPES =
            Set.of("Hatchback", "Sedan", "SUV", "Van", "Bike");

    private static final Set<String> FIELDS = Set.of(
            "model", "brand", "type", "rentPerDay",
            "seats", "available", "registrationNumber"
    );

    public synchronized Vehicle create(Map<String, Object> body) {
        Vehicle vehicle = buildVehicle(body, null, true);
        checkDuplicate(vehicle.getRegistrationNumber(), null);
        vehicle.setId(nextId++);
        vehicles.add(vehicle);
        return vehicle;
    }

    public synchronized Vehicle getById(String id) {
        return findById(id);
    }

    public synchronized Vehicle update(String id, Map<String, Object> body) {
        Vehicle existing = findById(id);
        Vehicle updated = buildVehicle(body, existing.getId(), true);
        checkDuplicate(updated.getRegistrationNumber(), existing.getId());

        int index = vehicles.indexOf(existing);
        vehicles.set(index, updated);
        return updated;
    }

    public synchronized Vehicle patch(String id, Map<String, Object> body) {
        Vehicle existing = findById(id);

        if (body == null || body.keySet().stream().noneMatch(FIELDS::contains)) {
            throw new ApiException(400, "PATCH requires at least one recognised field");
        }

        Map<String, Object> merged = new HashMap<>();
        merged.put("model", existing.getModel());
        merged.put("brand", existing.getBrand());
        merged.put("type", existing.getType());
        merged.put("rentPerDay", existing.getRentPerDay());
        merged.put("seats", existing.getSeats());
        merged.put("available", existing.getAvailable());
        merged.put("registrationNumber", existing.getRegistrationNumber());

        for (String field : FIELDS) {
            if (body.containsKey(field)) {
                merged.put(field, body.get(field));
            }
        }

        Vehicle updated = buildVehicle(merged, existing.getId(), true);
        checkDuplicate(updated.getRegistrationNumber(), existing.getId());

        int index = vehicles.indexOf(existing);
        vehicles.set(index, updated);
        return updated;
    }

    public synchronized void delete(String id) {
        Vehicle existing = findById(id);
        vehicles.remove(existing);
    }

    public synchronized VehicleListResponse getAll(Map<String, String> params) {

        int page = parsePositiveInteger(params.getOrDefault("page", "1"), "page");
        int limit = parsePositiveInteger(params.getOrDefault("limit", "10"), "limit");

        if (limit > 50) {
            throw new ApiException(400, "limit cannot exceed 50");
        }

        String search = params.getOrDefault("search", "").trim();
        String type = params.get("type");
        String availableParam = params.get("available");

        if (type != null && !TYPES.contains(type)) {
            throw new ApiException(400, "Invalid type");
        }

        Boolean available = null;
        if (availableParam != null) {
            if (!availableParam.equals("true") && !availableParam.equals("false")) {
                throw new ApiException(400, "available must be true or false");
            }
            available = Boolean.parseBoolean(availableParam);
        }

        Double minRent = parseOptionalDouble(params.get("minRentPerDay"), "minRentPerDay");
        Double maxRent = parseOptionalDouble(params.get("maxRentPerDay"), "maxRentPerDay");

        String sort = params.get("sort");
        String order = params.getOrDefault("order", "asc");

        if (sort != null &&
                !Set.of("model", "rentPerDay", "seats").contains(sort)) {
            throw new ApiException(400, "Invalid sort field");
        }

        if (!order.equals("asc") && !order.equals("desc")) {
            throw new ApiException(400, "Invalid sort order");
        }

        List<Vehicle> result = new ArrayList<>(vehicles);

        // Filters
        if (type != null) {
            result.removeIf(v -> !v.getType().equals(type));
        }

        if (available != null) {
            final Boolean availabilityFilter = available;
            result.removeIf(v -> !v.getAvailable().equals(availabilityFilter));
        }

        if (minRent != null) {
            result.removeIf(v -> v.getRentPerDay() < minRent);
        }

        if (maxRent != null) {
            result.removeIf(v -> v.getRentPerDay() > maxRent);
        }

        // Search
        if (!search.isEmpty()) {
            String term = search.toLowerCase(Locale.ROOT);
            result.removeIf(v ->
                    !v.getModel().toLowerCase(Locale.ROOT).contains(term) &&
                    !v.getBrand().toLowerCase(Locale.ROOT).contains(term)
            );
        }

        // Sorting
        if (sort != null) {
            Comparator<Vehicle> comparator = switch (sort) {
                case "model" -> Comparator.comparing(
                        Vehicle::getModel, String.CASE_INSENSITIVE_ORDER);
                case "rentPerDay" -> Comparator.comparing(Vehicle::getRentPerDay);
                case "seats" -> Comparator.comparing(Vehicle::getSeats);
                default -> throw new ApiException(400, "Invalid sort field");
            };

            if (order.equals("desc")) {
                comparator = comparator.reversed();
            }

            result.sort(comparator);
        }

        int total = result.size();
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / limit);

        long startLong = (long) (page - 1) * limit;
        List<Vehicle> pageData;

        if (startLong >= total) {
            pageData = List.of();
        } else {
            int start = (int) startLong;
            int end = Math.min(start + limit, total);
            pageData = new ArrayList<>(result.subList(start, end));
        }

        return new VehicleListResponse(pageData, page, limit, total, totalPages);
    }

    private Vehicle findById(String id) {
        try {
            int numericId = Integer.parseInt(id);
            return vehicles.stream()
                    .filter(v -> v.getId().equals(numericId))
                    .findFirst()
                    .orElseThrow(() -> new ApiException(404, "Record not found"));
        } catch (NumberFormatException ex) {
            throw new ApiException(404, "Record not found");
        }
    }

    private Vehicle buildVehicle(Map<String, Object> body, Integer id, boolean required) {
        if (body == null) {
            throw new ApiException(400, "Request body is required");
        }

        String model = getString(body, "model", required);
        String brand = getString(body, "brand", required);
        String type = getString(body, "type", required);
        Double rent = getNumber(body, "rentPerDay", required);
        Integer seats = getInteger(body, "seats", required);
        Boolean available = getBoolean(body, "available", required);
        String registration = getString(body, "registrationNumber", required);

        if (!TYPES.contains(type)) {
            throw new ApiException(400, "Invalid vehicle type");
        }

        if (rent <= 0 || rent > 50000) {
            throw new ApiException(400, "rentPerDay must be greater than 0 and at most 50000");
        }

        if (seats < 1 || seats > 60) {
            throw new ApiException(400, "seats must be between 1 and 60");
        }

        if (model.length() < 3 || model.length() > 60) {
            throw new ApiException(400, "model must contain 3 to 60 characters");
        }

        if (brand.length() < 2 || brand.length() > 40) {
            throw new ApiException(400, "brand must contain 2 to 40 characters");
        }

        if (registration.length() < 4 || registration.length() > 20) {
            throw new ApiException(400, "registrationNumber must contain 4 to 20 characters");
        }

        return new Vehicle(id, model, brand, type, rent, seats, available, registration);
    }

    private String getString(Map<String, Object> body, String field, boolean required) {
        Object value = body.get(field);
        if (!(value instanceof String)) {
            throw new ApiException(400, field + " must be a string");
        }

        String result = ((String) value).trim();

        if (result.isEmpty()) {
            throw new ApiException(400, field + " cannot be blank");
        }

        return result;
    }

    private Double getNumber(Map<String, Object> body, String field, boolean required) {
        Object value = body.get(field);

        if (!(value instanceof Number)) {
            throw new ApiException(400, field + " must be a number");
        }

        double number = ((Number) value).doubleValue();

        if (!Double.isFinite(number)) {
            throw new ApiException(400, field + " must be a valid number");
        }

        return number;
    }

    private Integer getInteger(Map<String, Object> body, String field, boolean required) {
        Object value = body.get(field);

        if (!(value instanceof Number)) {
            throw new ApiException(400, field + " must be an integer");
        }

        double number = ((Number) value).doubleValue();

        if (!Double.isFinite(number) || number != Math.floor(number)
                || number < Integer.MIN_VALUE || number > Integer.MAX_VALUE) {
            throw new ApiException(400, field + " must be a whole number");
        }

        return (int) number;
    }

    private Boolean getBoolean(Map<String, Object> body, String field, boolean required) {
        Object value = body.get(field);

        if (!(value instanceof Boolean)) {
            throw new ApiException(400, field + " must be a boolean");
        }

        return (Boolean) value;
    }

    private void checkDuplicate(String registration, Integer currentId) {
        boolean duplicate = vehicles.stream().anyMatch(v ->
                v.getRegistrationNumber().equalsIgnoreCase(registration)
                && !Objects.equals(v.getId(), currentId));

        if (duplicate) {
            throw new ApiException(409, "registrationNumber already exists");
        }
    }

    private int parsePositiveInteger(String value, String field) {
        try {
            if (value == null || !value.matches("[0-9]+")) {
                throw new NumberFormatException();
            }

            int number = Integer.parseInt(value);

            if (number <= 0) {
                throw new NumberFormatException();
            }

            return number;
        } catch (NumberFormatException ex) {
            throw new ApiException(400, field + " must be a positive integer");
        }
    }

    private Double parseOptionalDouble(String value, String field) {
        if (value == null) {
            return null;
        }

        try {
            double number = Double.parseDouble(value);

            if (!Double.isFinite(number)) {
                throw new NumberFormatException();
            }

            return number;
        } catch (NumberFormatException ex) {
            throw new ApiException(400, field + " must be a number");
        }
    }
}
