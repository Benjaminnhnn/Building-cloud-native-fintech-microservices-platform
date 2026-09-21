package com.fintech.account.adapter.inbound.rest.mapper;

import com.fintech.account.adapter.inbound.rest.dto.AccountResponse;
import com.fintech.account.adapter.inbound.rest.dto.BalanceHistoryResponse;
import com.fintech.account.domain.model.Account;
import com.fintech.account.domain.model.BalanceHistory;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AccountMapper {
    AccountResponse toResponse(Account account);
    BalanceHistoryResponse toBalanceHistoryResponse(BalanceHistory balanceHistory);
}
