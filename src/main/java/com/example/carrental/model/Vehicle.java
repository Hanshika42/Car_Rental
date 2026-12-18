package com.example.carrental.model;

public class Vehicle {

    private Integer id;
    private String model;
    private String brand;
    private String type;
    private Double rentPerDay;
    private Integer seats;
    private Boolean available;
    private String registrationNumber;

    public Vehicle() {
    }

    public Vehicle(Integer id, String model, String brand, String type,
                   Double rentPerDay, Integer seats, Boolean available,
                   String registrationNumber) {
        this.id = id;
        this.model = model;
        this.brand = brand;
        this.type = type;
        this.rentPerDay = rentPerDay;
        this.seats = seats;
        this.available = available;
        this.registrationNumber = registrationNumber;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Double getRentPerDay() { return rentPerDay; }
    public void setRentPerDay(Double rentPerDay) { this.rentPerDay = rentPerDay; }

    public Integer getSeats() { return seats; }
    public void setSeats(Integer seats) { this.seats = seats; }

    public Boolean getAvailable() { return available; }
    public void setAvailable(Boolean available) { this.available = available; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }
}
