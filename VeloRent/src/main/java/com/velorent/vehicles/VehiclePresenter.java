package com.velorent.vehicles;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/** Vehicle screen operations, separated from JavaFX rendering and MySQL details. */
public final class VehiclePresenter {
    public List<Vehicle> vehicles() throws SQLException { return VehicleRepository.findAll(); }
    public String signature() throws SQLException { return VehicleRepository.signature(); }
    public void add(Vehicle vehicle) throws SQLException { VehicleRepository.insert(vehicle); }
    public void update(Vehicle vehicle) throws SQLException { VehicleRepository.update(vehicle); }
    public void delete(int id) throws SQLException { VehicleRepository.delete(id); }
    public String storeImage(File image) throws IOException { return VehicleRepository.storeFile(image, "images"); }
    public String storeVideo(File video) throws IOException { return VideoViewer.store(video); }
}
