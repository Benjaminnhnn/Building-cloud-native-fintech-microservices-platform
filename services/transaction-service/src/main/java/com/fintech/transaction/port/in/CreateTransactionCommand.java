package com.fintech.transaction.port.in;

import com.fintech.transaction.domain.model.TransactionType;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class CreateTransactionCommand {
    private UUID sourceAccountId;
    private UUID destinationAccountId;
    private BigDecimal amount;
    private String currency;
    private TransactionType type;
    private String description;
    private String idempotencyKey;
}
