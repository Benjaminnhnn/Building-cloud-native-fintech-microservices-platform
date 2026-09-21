package com.fintech.account.domain.port.inbound;

import com.fintech.account.domain.model.AccountType;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class CreateAccountCommand {
    private UUID userId;
    private AccountType accountType;
    private String currency;
    private BigDecimal dailyTransactionLimit;
}
