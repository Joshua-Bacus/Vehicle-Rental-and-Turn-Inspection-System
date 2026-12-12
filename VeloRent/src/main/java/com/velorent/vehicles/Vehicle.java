package com.velorent.vehicles;

public record Vehicle(int id, String name, String plate, String type, String status,
               String imagePath, String modelPath, int seatCapacity) {
    public Vehicle(int id, String name, String plate, String type, String status,
                   String imagePath, String modelPath) {
        this(id, name, plate, type, status, imagePath, modelPath, 5);
    }
}
