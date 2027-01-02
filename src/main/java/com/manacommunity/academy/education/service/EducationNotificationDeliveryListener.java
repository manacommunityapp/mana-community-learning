package com.manacommunity.academy.education.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class EducationNotificationDeliveryListener {

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNotificationSaved(EducationNotificationDeliveryEvent event) {
        if (event == null) return;
        log.info("Education notification queued for user={} (institution={}, title={})",
                event.recipientUserId(), event.institutionId(), event.title());
    }
}
