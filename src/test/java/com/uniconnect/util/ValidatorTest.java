package com.uniconnect.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.uniconnect.exception.ValidationException;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class ValidatorTest {
    @Test
    void validEmailIsAccepted() {
        assertEquals("a@uni.edu", Validator.email("a@uni.edu"));
    }

    @Test
    void invalidEmailIsRejected() {
        assertThrows(ValidationException.class, () -> Validator.email("not-an-email"));
    }

    @Test
    void shortPasswordIsRejected() {
        assertThrows(ValidationException.class, () -> Validator.password("abc1"));
    }

    @Test
    void passwordNeedsALetterAndADigit() {
        assertThrows(ValidationException.class, () -> Validator.password("onlyletters"));
        assertThrows(ValidationException.class, () -> Validator.password("12345678"));
        assertEquals("Passw0rd!", Validator.password("Passw0rd!"));
    }

    @Test
    void endTimeMustBeAfterStartTime() {
        assertThrows(ValidationException.class, () -> Validator.timeRange(LocalTime.of(11, 0), LocalTime.of(10, 0)));
    }

    @Test
    void varargsRequireAllRejectsABlankValue() {
        assertThrows(ValidationException.class, () -> Validator.requireAll("name", "Ayesha", "email", " "));
        Validator.requireAll("name", "Ayesha", "email", "a@uni.edu");
    }

    @Test
    void validationErrorCarriesTheFieldName() {
        ValidationException e = assertThrows(ValidationException.class, () -> Validator.email(""));
        assertEquals(true, e.getFieldErrors().containsKey("email"));
    }
}
