package com.yallafood.restaurantservice;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestaurantAvailabilityTests {

    @Test
    void checksAvailabilityWithinRegularOpeningHours() {
        assertTrue(RestaurantAvailability.isOpen(
                LocalTime.of(9, 0), LocalTime.of(22, 0), LocalTime.of(9, 0)));
        assertTrue(RestaurantAvailability.isOpen(
                LocalTime.of(9, 0), LocalTime.of(22, 0), LocalTime.of(21, 59)));
        assertFalse(RestaurantAvailability.isOpen(
                LocalTime.of(9, 0), LocalTime.of(22, 0), LocalTime.of(22, 0)));
    }

    @Test
    void checksAvailabilityAcrossMidnight() {
        assertTrue(RestaurantAvailability.isOpen(
                LocalTime.of(20, 0), LocalTime.of(2, 0), LocalTime.of(23, 0)));
        assertTrue(RestaurantAvailability.isOpen(
                LocalTime.of(20, 0), LocalTime.of(2, 0), LocalTime.of(1, 0)));
        assertFalse(RestaurantAvailability.isOpen(
                LocalTime.of(20, 0), LocalTime.of(2, 0), LocalTime.of(12, 0)));
    }

    @Test
    void treatsMissingOrEqualHoursAsClosed() {
        assertFalse(RestaurantAvailability.isOpen(null, LocalTime.of(22, 0), LocalTime.NOON));
        assertFalse(RestaurantAvailability.isOpen(
                LocalTime.of(9, 0), LocalTime.of(9, 0), LocalTime.NOON));
    }
}
