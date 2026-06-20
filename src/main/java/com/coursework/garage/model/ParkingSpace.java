package com.coursework.garage.model;

public class ParkingSpace {
    private String code;
    private String type;
    private String area;
    private String rentedByPlate;
    private String occupiedByPlate;

    public ParkingSpace() {
    }

    public ParkingSpace(String code, String type, String area, String rentedByPlate, String occupiedByPlate) {
        this.code = code;
        this.type = type;
        this.area = area;
        this.rentedByPlate = rentedByPlate;
        this.occupiedByPlate = occupiedByPlate;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getRentedByPlate() {
        return rentedByPlate;
    }

    public void setRentedByPlate(String rentedByPlate) {
        this.rentedByPlate = rentedByPlate;
    }

    public String getOccupiedByPlate() {
        return occupiedByPlate;
    }

    public void setOccupiedByPlate(String occupiedByPlate) {
        this.occupiedByPlate = occupiedByPlate;
    }

    public boolean isTemporary() {
        return "TEMPORARY".equals(type);
    }

    public boolean isDedicated() {
        return "DEDICATED".equals(type);
    }

    public boolean isFree() {
        return occupiedByPlate == null || occupiedByPlate.isBlank();
    }
}
