package com.campus.labreservation.factory;

import com.campus.labreservation.model.MeetingRoomResource;
import com.campus.labreservation.model.Resource;

import java.util.Map;

/**
 * Concrete Factory Method implementation for creating {@link MeetingRoomResource} instances.
 */
public class MeetingRoomFactory extends ResourceFactory {

    @Override
    public Resource createResource(Map<String, String> params) {
        MeetingRoomResource room = new MeetingRoomResource();
        populateCommonFields(room, params);
        room.setResourceType(Resource.TYPE_MEETING_ROOM);
        room.setRoomNumber(getTrimmed(params, "roomNumber"));
        room.setSeatingCapacity(parseIntOrNull(params, "seatingCapacity"));
        room.setAvailableFacilities(getTrimmed(params, "availableFacilities"));
        return room;
    }
}
