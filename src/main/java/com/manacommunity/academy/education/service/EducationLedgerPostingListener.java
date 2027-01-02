package com.manacommunity.academy.education.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class EducationLedgerPostingListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void post(EducationLedgerPostingEvent event) {
        if (event == null) return;
        log.info("Education ledger event queued: community={} institution={} debit={} credit={} amount={} ref={}:{}",
                event.communityId(), event.institutionId(), event.debitAccount(), event.creditAccount(),
                event.amount(), event.referenceType(), event.referenceId());
    }
}
