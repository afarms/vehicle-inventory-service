package com.vehicleinventory.vehicle.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vehicleinventory.vehicle.core.usecase.inputport.InventoryCommand.Action;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class InventoryEnvelopeCodecTest {
    private static final String RELEASE = """
            {"schemaVersion":1,
             "messageId":"10000000-0000-4000-8000-000000000001",
             "sagaId":"20000000-0000-4000-8000-000000000002",
             "correlationId":"30000000-0000-4000-8000-000000000003",
             "commandType":"ReleaseReservation",
             "source":"ourcar-shop-orchestrator",
             "timestamp":"2026-12-09T15:00:00Z",
             "sagaVersion":9223372036854775807,
             "payload":{"orderId":"40000000-0000-4000-8000-000000000004",
                        "vehicleUnitId":"50000000-0000-4000-8000-000000000005",
                        "reason":"CUSTOMER_CANCELED","releaseSoldUnit":true}}
            """;
    private final InventoryEnvelopeCodec codec = new InventoryEnvelopeCodec(new ObjectMapper());

    @Test
    void acceptsTheMaximumSagaVersionAndPaidCancellation() {
        //arrange
        var body = RELEASE;

        //act
        var command = codec.read(body);

        //assert
        assertThat(command.action()).isEqualTo(Action.ReleaseReservation);
        assertThat(command.version()).isEqualTo(Long.MAX_VALUE);
        assertThat(command.releaseSoldUnit()).isTrue();
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            "schemaVersion":1, "schemaVersion":2
            9223372036854775807, 9223372036854775808
            CUSTOMER_CANCELED, PAYMENT_EXPIRED
            T15:00:00Z, T15:00:00-03:00
            ourcar-shop-orchestrator, other-service
            """)
    void rejectsInvalidVersionReasonTimestampAndSource(String original, String replacement) {
        //arrange
        var body = RELEASE.replace(original, replacement);

        //act
        var error = catchThrowable(() -> codec.read(body));

        //assert
        assertThat(error).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid inventory command envelope.");
    }
}
