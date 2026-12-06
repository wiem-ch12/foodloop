package com.foodloop.soap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FoodRequestValidationTest {
    private final FoodRequestValidation svc = new FoodRequestValidationImpl();
    private static final String NOW = "2026-12-10T10:00:00";
    private static final String LATER = "2026-12-10T18:00:00";

    @Test void validRequest() throws Exception {
        ValidationResult r = svc.validateRequest(new RequestInfo(1, 2, 10, 20, LATER, NOW, true));
        assertTrue(r.valid);
        assertEquals("OK", r.code);
        assertEquals(10, r.authorizedQuantity);
    }

    @Test void quantityExceedsStock() throws Exception {
        ValidationResult r = svc.validateRequest(new RequestInfo(1, 2, 30, 20, LATER, NOW, true));
        assertFalse(r.valid);
        assertEquals("QUANTITY_EXCEEDS_STOCK", r.code);
        assertEquals(20, r.authorizedQuantity);
    }

    @Test void expiredOffer() throws Exception {
        ValidationResult r = svc.validateRequest(new RequestInfo(1, 2, 5, 20, NOW, LATER, true));
        assertEquals("OFFER_EXPIRED", r.code);
    }

    @Test void associationNotVerified() throws Exception {
        assertEquals("ASSOCIATION_NOT_VERIFIED",
                svc.validateRequest(new RequestInfo(1, 2, 5, 20, LATER, NOW, false)).code);
    }

    @Test void negativeQuantity() throws Exception {
        assertEquals("INVALID_QUANTITY", svc.validateRequest(new RequestInfo(1, 2, 0, 20, LATER, NOW, true)).code);
    }

    @Test void malformedDateRaisesFault() {
        InvalidRequestException e = assertThrows(InvalidRequestException.class,
                () -> svc.validateRequest(new RequestInfo(1, 2, 5, 20, "oops", NOW, true)));
        assertEquals("INVALID_DATE", e.getFaultInfo().code);
    }

    @Test void urgencyLevels() throws Exception {
        assertEquals("CRITICAL", svc.evaluateUrgency("2026-12-10T11:00:00", NOW).level);
        assertEquals("HIGH", svc.evaluateUrgency("2026-12-10T14:00:00", NOW).level);
        assertEquals("NORMAL", svc.evaluateUrgency("2026-12-11T14:00:00", NOW).level);
        assertEquals("EXPIRED", svc.evaluateUrgency("2026-12-10T09:00:00", NOW).level);
    }
}
