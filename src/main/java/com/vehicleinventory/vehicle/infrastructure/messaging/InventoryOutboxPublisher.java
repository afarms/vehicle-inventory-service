package com.vehicleinventory.vehicle.infrastructure.messaging;

import com.vehicleinventory.vehicle.infrastructure.persistence.adapter.InventoryMessageStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import software.amazon.awssdk.services.sqs.SqsClient;

@Component
@Profile("prod")
class InventoryOutboxPublisher {
    private static final Logger LOG = LoggerFactory.getLogger(InventoryOutboxPublisher.class);
    private final SqsClient sqs;
    private final InventoryMessageStore store;
    private final TransactionTemplate transactions;
    private final String queueUrl;

    InventoryOutboxPublisher(SqsClient sqs, InventoryMessageStore store, TransactionTemplate transactions,
                             @Value("${inventory.aws.orchestrator-queue-url}") String queueUrl) {
        this.sqs = sqs;
        this.store = store;
        this.transactions = transactions;
        this.queueUrl = queueUrl;
    }

    @Scheduled(fixedDelay = 1000)
    void publish() {
        try {
            for (int sent = 0; sent < 10; sent++) {
                if (!Boolean.TRUE.equals(transactions.execute(status -> publishNext()))) {
                    return;
                }
            }
        } catch (RuntimeException exception) {
            LOG.warn("Inventory outbox send failed and will be retried. error={}", exception.getClass().getSimpleName());
        }
    }

    private boolean publishNext() {
        var pending = store.lockNextResponse();
        if (pending.isEmpty()) {
            return false;
        }
        var response = pending.orElseThrow();
        sqs.sendMessage(request -> request.queueUrl(queueUrl).messageBody(response.body()));
        store.markPublished(response.messageId());
        return true;
    }
}
