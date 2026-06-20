package com.coursework.garage.service;

import com.coursework.garage.model.Owner;
import com.coursework.garage.model.ParkingRecord;
import com.coursework.garage.model.ParkingSpace;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class GarageService {
    private final List<Owner> owners = new ArrayList<>();
    private final List<ParkingSpace> spaces = new ArrayList<>();
    private final List<ParkingRecord> records = new ArrayList<>();
    private final AtomicLong ownerId = new AtomicLong(1000);
    private final AtomicLong recordId = new AtomicLong(2000);

    public GarageService() {
        seedData();
    }

    public synchronized List<Owner> listOwners() {
        return new ArrayList<>(owners);
    }

    public synchronized Owner saveOwner(Owner owner) {
        validateRequired(owner.getName(), "车主姓名不能为空");
        validateRequired(owner.getPhone(), "联系方式不能为空");
        validateRequired(owner.getPlateNumber(), "车牌号码不能为空");
        validateRequired(owner.getCarColor(), "车辆颜色不能为空");
        owner.setPlateNumber(normalizePlate(owner.getPlateNumber()));
        if (owner.getCardNumber() == null || owner.getCardNumber().isBlank()) {
            owner.setCardNumber("CARD-" + owner.getPlateNumber().replaceAll("[^A-Z0-9]", ""));
        }

        Optional<Owner> existing = findOwner(owner.getPlateNumber());
        if (existing.isPresent()) {
            Owner target = existing.get();
            target.setName(owner.getName());
            target.setPhone(owner.getPhone());
            target.setCarColor(owner.getCarColor());
            target.setDedicatedSpaceCode(blankToNull(owner.getDedicatedSpaceCode()));
            target.setCardNumber(owner.getCardNumber());
            updateDedicatedSpaceRent(target);
            return target;
        }

        owner.setId(ownerId.incrementAndGet());
        owner.setDedicatedSpaceCode(blankToNull(owner.getDedicatedSpaceCode()));
        owners.add(owner);
        updateDedicatedSpaceRent(owner);
        return owner;
    }

    public synchronized List<ParkingSpace> listSpaces() {
        return new ArrayList<>(spaces);
    }

    public synchronized ParkingSpace saveSpace(ParkingSpace space) {
        validateRequired(space.getCode(), "车位编号不能为空");
        validateRequired(space.getType(), "车位类型不能为空");
        validateRequired(space.getArea(), "车位区域不能为空");
        space.setCode(space.getCode().trim().toUpperCase());
        if (!space.isDedicated() && !space.isTemporary()) {
            throw new IllegalArgumentException("车位类型只能是 DEDICATED 或 TEMPORARY");
        }

        Optional<ParkingSpace> existing = findSpace(space.getCode());
        if (existing.isPresent()) {
            ParkingSpace target = existing.get();
            target.setType(space.getType());
            target.setArea(space.getArea());
            target.setRentedByPlate(blankToNull(space.getRentedByPlate()));
            return target;
        }

        space.setOccupiedByPlate(blankToNull(space.getOccupiedByPlate()));
        space.setRentedByPlate(blankToNull(space.getRentedByPlate()));
        spaces.add(space);
        spaces.sort(Comparator.comparing(ParkingSpace::getCode));
        return space;
    }

    public synchronized ParkingRecord enter(String plateNumber, String gate, LocalDateTime entryTime) {
        String plate = normalizePlate(plateNumber);
        validateRequired(gate, "入口不能为空");
        if (activeRecord(plate).isPresent()) {
            throw new IllegalStateException("该车辆已在场内，不能重复入场");
        }

        Owner owner = findOwner(plate).orElse(null);
        ParkingSpace space;
        String cardNumber;
        if (owner != null && owner.getDedicatedSpaceCode() != null && !owner.getDedicatedSpaceCode().isBlank()) {
            space = findSpace(owner.getDedicatedSpaceCode())
                    .orElseThrow(() -> new IllegalStateException("绑定的专用车位不存在"));
            if (!space.isFree()) {
                throw new IllegalStateException("专用车位当前被占用，请联系管理员处理");
            }
            cardNumber = owner.getCardNumber();
        } else {
            space = spaces.stream()
                    .filter(ParkingSpace::isTemporary)
                    .filter(ParkingSpace::isFree)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("临时车位已满，系统不提供停车服务"));
            cardNumber = "TEMP-" + recordId.incrementAndGet();
        }

        space.setOccupiedByPlate(plate);
        ParkingRecord record = new ParkingRecord(recordId.incrementAndGet(), plate, cardNumber, space.getCode(),
                space.getType(), gate, entryTime == null ? LocalDateTime.now() : entryTime);
        records.add(0, record);
        return record;
    }

    public synchronized ParkingRecord exit(String plateNumber, String gate, LocalDateTime exitTime) {
        String plate = normalizePlate(plateNumber);
        validateRequired(gate, "出口不能为空");
        ParkingRecord record = activeRecord(plate)
                .orElseThrow(() -> new IllegalStateException("未找到该车辆的在场记录"));
        LocalDateTime actualExit = exitTime == null ? LocalDateTime.now() : exitTime;
        if (!actualExit.isAfter(record.getEntryTime())) {
            throw new IllegalArgumentException("出场时间必须晚于入场时间");
        }

        record.setExitGate(gate);
        record.setExitTime(actualExit);
        record.setFee(calculateFee(record.getEntryTime(), actualExit, record.getSpaceType()));
        record.setStatus("FINISHED");
        findSpace(record.getSpaceCode()).ifPresent(space -> space.setOccupiedByPlate(null));
        return record;
    }

    public synchronized List<ParkingRecord> listRecords() {
        return new ArrayList<>(records);
    }

    public synchronized Map<String, Object> statistics() {
        long total = spaces.size();
        long occupied = spaces.stream().filter(space -> !space.isFree()).count();
        long dedicatedTotal = spaces.stream().filter(ParkingSpace::isDedicated).count();
        long tempTotal = spaces.stream().filter(ParkingSpace::isTemporary).count();
        long dedicatedFree = spaces.stream().filter(ParkingSpace::isDedicated).filter(ParkingSpace::isFree).count();
        long tempFree = spaces.stream().filter(ParkingSpace::isTemporary).filter(ParkingSpace::isFree).count();
        long income = records.stream().mapToLong(ParkingRecord::getFee).sum();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSpaces", total);
        result.put("occupiedSpaces", occupied);
        result.put("freeSpaces", total - occupied);
        result.put("dedicatedTotal", dedicatedTotal);
        result.put("dedicatedFree", dedicatedFree);
        result.put("temporaryTotal", tempTotal);
        result.put("temporaryFree", tempFree);
        result.put("usageRate", total == 0 ? 0 : Math.round(occupied * 10000.0 / total) / 100.0);
        result.put("freeRate", total == 0 ? 0 : Math.round((total - occupied) * 10000.0 / total) / 100.0);
        result.put("totalIncome", income);
        result.put("activeCars", records.stream().filter(record -> "PARKING".equals(record.getStatus())).count());
        return result;
    }

    private long calculateFee(LocalDateTime entryTime, LocalDateTime exitTime, String spaceType) {
        if ("DEDICATED".equals(spaceType)) {
            return 0;
        }
        long minutes = Math.max(1, Duration.between(entryTime, exitTime).toMinutes());
        long hours = (long) Math.ceil(minutes / 60.0);
        return Math.min(50, hours * 3);
    }

    private Optional<Owner> findOwner(String plateNumber) {
        return owners.stream()
                .filter(owner -> normalizePlate(owner.getPlateNumber()).equals(normalizePlate(plateNumber)))
                .findFirst();
    }

    private Optional<ParkingSpace> findSpace(String code) {
        return spaces.stream()
                .filter(space -> space.getCode().equalsIgnoreCase(code))
                .findFirst();
    }

    private Optional<ParkingRecord> activeRecord(String plateNumber) {
        return records.stream()
                .filter(record -> normalizePlate(record.getPlateNumber()).equals(normalizePlate(plateNumber)))
                .filter(record -> "PARKING".equals(record.getStatus()))
                .findFirst();
    }

    private void updateDedicatedSpaceRent(Owner owner) {
        spaces.stream()
                .filter(ParkingSpace::isDedicated)
                .filter(space -> owner.getPlateNumber().equalsIgnoreCase(nullToBlank(space.getRentedByPlate())))
                .forEach(space -> space.setRentedByPlate(null));
        if (owner.getDedicatedSpaceCode() != null) {
            findSpace(owner.getDedicatedSpaceCode()).ifPresent(space -> {
                if (space.isDedicated()) {
                    space.setRentedByPlate(owner.getPlateNumber());
                }
            });
        }
    }

    private void seedData() {
        spaces.add(new ParkingSpace("A-001", "DEDICATED", "地下一层A区", "川A8K521", "川A8K521"));
        spaces.add(new ParkingSpace("A-002", "DEDICATED", "地下一层A区", "川B7P316", null));
        spaces.add(new ParkingSpace("A-003", "DEDICATED", "地下一层A区", null, null));
        spaces.add(new ParkingSpace("B-001", "TEMPORARY", "地下一层B区", null, "川A6M908"));
        spaces.add(new ParkingSpace("B-002", "TEMPORARY", "地下一层B区", null, null));
        spaces.add(new ParkingSpace("B-003", "TEMPORARY", "地下一层B区", null, null));
        spaces.add(new ParkingSpace("B-004", "TEMPORARY", "地下一层B区", null, null));
        spaces.add(new ParkingSpace("B-005", "TEMPORARY", "地下一层B区", null, null));

        owners.add(new Owner(ownerId.incrementAndGet(), "李明", "13800001111", "川A8K521", "白色", "A-001", "CARD-A8K521"));
        owners.add(new Owner(ownerId.incrementAndGet(), "王芳", "13900002222", "川B7P316", "黑色", "A-002", "CARD-B7P316"));
        owners.add(new Owner(ownerId.incrementAndGet(), "陈强", "13700003333", "川A6M908", "蓝色", null, "CARD-A6M908"));

        records.add(new ParkingRecord(recordId.incrementAndGet(), "川A8K521", "CARD-A8K521", "A-001",
                "DEDICATED", "左侧入口", LocalDateTime.now().minusHours(2)));
        records.add(new ParkingRecord(recordId.incrementAndGet(), "川A6M908", "TEMP-2002", "B-001",
                "TEMPORARY", "右侧入口", LocalDateTime.now().minusMinutes(80)));
        ParkingRecord finished = new ParkingRecord(recordId.incrementAndGet(), "川C2T718", "TEMP-1999", "B-002",
                "TEMPORARY", "左侧入口", LocalDateTime.now().minusHours(5));
        finished.setExitGate("左侧出口");
        finished.setExitTime(LocalDateTime.now().minusHours(1));
        finished.setFee(12);
        finished.setStatus("FINISHED");
        records.add(finished);
    }

    private static void validateRequired(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private static String normalizePlate(String plate) {
        validateRequired(plate, "车牌号码不能为空");
        return plate.trim().toUpperCase();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String nullToBlank(String value) {
        return value == null ? "" : value;
    }
}
