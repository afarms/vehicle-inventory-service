package com.vehicleinventory.vehicle.core.valueobject;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.*;

class PriceTest {
    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "1.234", "100000000000000000.00"})
    void rejectsNonPositiveOrUnrepresentablePrices(String input) {
        //arrange
        var amount = new BigDecimal(input);

        //act
        var error = catchThrowable(() -> new Price(amount));

        // assert
        assertThat(error).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void preservesCentsWithoutRounding() {
        //arrange
        var amount = new BigDecimal("123.450");
        var minimumAmount = new BigDecimal("0.01");

        //act
        var price = new Price(amount);
        var minimumPrice = new Price(minimumAmount);

        // assert
        assertThat(price.value()).isEqualTo(new BigDecimal("123.45"));
        assertThat(minimumPrice.value()).isEqualTo(new BigDecimal("0.01"));
    }
}
