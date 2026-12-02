package com.vehicleinventory.vehicle.core.valueobject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Locale;
import static org.assertj.core.api.Assertions.*;

class LicensePlateTest {
    @ParameterizedTest
    @CsvSource({"abc-1234,ABC1234,ABC-1234", "abc1d23,ABC1D23,ABC1D23", " ab c-1234 ,ABC1234,ABC-1234"})
    void normalizesAndFormats(String input, String stored, String formatted) {
        //arrange
        // Inputs and expected values are supplied by @CsvSource.

        //act
        var plate = new LicensePlate(input);

        // assert
        assertThat(plate.value()).isEqualTo(stored);
        assertThat(plate.getFormatted()).isEqualTo(formatted);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ABC123", "1234567", "ABCD123", "ABC1DD3", "ABC12345"})
    void rejectsInvalidPlates(String input) {
        //arrange
        // Invalid input is supplied by the parameterized test.

        //act
        var error = catchThrowable(() -> new LicensePlate(input));

        // assert
        assertThat(error).isInstanceOfAny(IllegalArgumentException.class, NullPointerException.class);
    }

    @Test
    void normalizationDoesNotDependOnDefaultLocale() {
        //arrange
        var previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));

            //act
            var plate = new LicensePlate("abi1234");

            // assert
            assertThat(plate.value()).isEqualTo("ABI1234");
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void normalizedPlatesHaveValueEquality() {
        //arrange
        var expected = new LicensePlate("ABC1234");

        //act
        var actual = new LicensePlate("abc-1234");

        // assert
        assertThat(actual).isEqualTo(expected);
    }
}
