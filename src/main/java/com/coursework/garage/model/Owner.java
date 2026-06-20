package com.coursework.garage.model;

public class Owner {
    private long id;
    private String name;
    private String phone;
    private String plateNumber;
    private String carColor;
    private String dedicatedSpaceCode;
    private String cardNumber;

    public Owner() {
    }

    public Owner(long id, String name, String phone, String plateNumber, String carColor,
                 String dedicatedSpaceCode, String cardNumber) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.plateNumber = plateNumber;
        this.carColor = carColor;
        this.dedicatedSpaceCode = dedicatedSpaceCode;
        this.cardNumber = cardNumber;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public String getCarColor() {
        return carColor;
    }

    public void setCarColor(String carColor) {
        this.carColor = carColor;
    }

    public String getDedicatedSpaceCode() {
        return dedicatedSpaceCode;
    }

    public void setDedicatedSpaceCode(String dedicatedSpaceCode) {
        this.dedicatedSpaceCode = dedicatedSpaceCode;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }
}
