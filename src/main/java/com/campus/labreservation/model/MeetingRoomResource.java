package com.campus.labreservation.model;

/**
 * Concrete resource representing a specialized meeting or seminar room.
 */
public class MeetingRoomResource extends Resource {

    private String roomNumber;
    private Integer seatingCapacity;
    private String availableFacilities;

    public MeetingRoomResource() {
        setResourceType(TYPE_MEETING_ROOM);
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public Integer getSeatingCapacity() {
        return seatingCapacity;
    }

    public void setSeatingCapacity(Integer seatingCapacity) {
        this.seatingCapacity = seatingCapacity;
    }

    public String getAvailableFacilities() {
        return availableFacilities;
    }

    public void setAvailableFacilities(String availableFacilities) {
        this.availableFacilities = availableFacilities;
    }

    @Override
    public Integer getEffectiveCapacity() {
        Integer base = getCapacity();
        if (base != null && seatingCapacity != null) {
            return Math.max(base, seatingCapacity);
        }
        return seatingCapacity != null ? seatingCapacity : base;
    }

    @Override
    public String getSpecificSummary() {
        StringBuilder sb = new StringBuilder();
        if (roomNumber != null && !roomNumber.trim().isEmpty()) {
            sb.append("Room ").append(roomNumber.trim());
        }
        if (seatingCapacity != null) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("Seats: ").append(seatingCapacity);
        }
        if (availableFacilities != null && !availableFacilities.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(availableFacilities.trim());
        }
        return sb.toString();
    }

    @Override
    public String getSpecsSearchText() {
        StringBuilder sb = new StringBuilder();
        if (roomNumber != null) sb.append(roomNumber).append(' ');
        if (availableFacilities != null) sb.append(availableFacilities).append(' ');
        if (seatingCapacity != null) sb.append(seatingCapacity).append(" seats ");
        return sb.toString().trim();
    }
}
