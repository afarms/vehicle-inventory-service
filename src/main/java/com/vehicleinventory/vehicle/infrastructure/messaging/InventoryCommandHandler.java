package com.vehicleinventory.vehicle.infrastructure.messaging;

import com.vehicleinventory.vehicle.core.usecase.inputport.ProcessInventoryCommandInputPort;
import com.vehicleinventory.vehicle.infrastructure.persistence.adapter.InventoryMessageStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryCommandHandler {
    private final InventoryEnvelopeCodec codec;
    private final InventoryMessageStore store;
    private final ProcessInventoryCommandInputPort process;

    public InventoryCommandHandler(InventoryEnvelopeCodec codec, InventoryMessageStore store,
                                   ProcessInventoryCommandInputPort process) {
        this.codec = codec;
        this.store = store;
        this.process = process;
    }

    @Transactional
    public void handle(String body) {
        var command = codec.read(body);
        if (store.claim(command.messageId())) {
            process.execute(command).ifPresent(event -> store.saveResponse(command.messageId(), codec.write(command, event)));
        }
    }
}
