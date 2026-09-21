package com.fintech.transaction.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionTest {

    @Test
    void followsHappyPathStateTransitions() {
        Transaction transaction = Transaction.builder()
                .amount(BigDecimal.TEN)
                .type(TransactionType.TRANSFER)
                .referenceId("TXN-1")
                .build();

        transaction.markProcessing();
        transaction.complete();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(transaction.getCompletedAt()).isNotNull();
    }

    @Test
    void cannotReverseAnIncompleteTransaction() {
        Transaction transaction = Transaction.builder()
                .amount(BigDecimal.ONE)
                .type(TransactionType.TRANSFER)
                .referenceId("TXN-2")
                .build();

        assertThatThrownBy(transaction::reverse)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COMPLETED");
    }
}
