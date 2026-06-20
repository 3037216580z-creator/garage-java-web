package com.coursework.garage.model;

import java.time.LocalDateTime;

public class ParkingRecord {
    private long id;
    private String plateNumber;
    private String cardNumber;
    private String spaceCode;
    private String spaceType;
    private String entryGate;
    private String exitGate;
    private LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private long fee;
    private String status;

    public ParkingRecord() {
    }

    public ParkingRecord(long id, String plateNumber, String cardNumber, String spaceCode, String spaceType,
                         String entryGate, LocalDateTime entryTime) {
        this.id = id;
        this.plateNumber = plateNumber;
        this.cardNumber = cardNumber;
        this.spaceCode = spaceCode;
        this.spaceType = spaceType;
        this.entryGate = entryGate;
        this.entryTime = entryTime;
        this.fee = 0;
        this.status = "PARKING";
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    public String getSpaceCode() {
        return spaceCode;
    }

    public void setSpaceCode(String spaceCode) {
        this.spaceCode = spaceCode;
    }

    public String getSpaceType() {
        return spaceType;
    }

    public void setSpaceType(String spaceType) {
        this.spaceType = spaceType;
    }

    public String getEntryGate() {
        return entryGate;
    }

    public void setEntryGate(String entryGate) {
        this.entryGate = entryGate;
    }

    public String getExitGate() {
        return exitGate;
    }

    public void setExitGate(String exitGate) {
        this.exitGate = exitGate;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public void setEntryTime(LocalDateTime entryTime) {
        this.entryTime = entryTime;
    }

    public LocalDateTime getExitTime() {
        return exitTime;
    }

    public void setExitTime(LocalDateTime exitTime) {
        this.exitTime = exitTime;
    }

    public long getFee() {
        return fee;
    }

    public void setFee(long fee) {
        this.fee = fee;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
