package com.fintech.account.domain.port.inbound;

import com.fintech.account.domain.model.OperationType;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class UpdateBalanceCommand {
    private UUID accountId;
    private BigDecimal amount;
    private OperationType operationType;
    private String referenceId;
    private String referenceType;
}
