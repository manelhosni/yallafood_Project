package com.yallafood.restaurantservice;

import java.time.LocalTime;
import java.time.ZoneId;

public final class RestaurantAvailability {

    private static final ZoneId TUNISIA_ZONE = ZoneId.of("Africa/Tunis");

    private RestaurantAvailability() {
    }

    public static boolean isOpen(LocalTime opening, LocalTime closing) {
        return isOpen(opening, closing, LocalTime.now(TUNISIA_ZONE));
    }

    static boolean isOpen(LocalTime opening, LocalTime closing, LocalTime currentTime) {
        if (opening == null || closing == null || opening.equals(closing)) {
            return false;
        }
        if (opening.isBefore(closing)) {
            return !currentTime.isBefore(opening) && currentTime.isBefore(closing);
        }
        return !currentTime.isBefore(opening) || currentTime.isBefore(closing);
    }
}
