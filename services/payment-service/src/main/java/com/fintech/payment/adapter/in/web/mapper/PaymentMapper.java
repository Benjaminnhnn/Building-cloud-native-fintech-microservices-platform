package com.fintech.payment.adapter.in.web.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.payment.adapter.in.web.dto.PaymentResponse;
import com.fintech.payment.adapter.in.web.dto.ProcessPaymentRequest;
import com.fintech.payment.domain.model.Payment;
import com.fintech.payment.domain.port.in.ProcessPaymentCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Map;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "metadata", source = "metadata", qualifiedByName = "mapToString")
    ProcessPaymentCommand toCommand(ProcessPaymentRequest request);

    PaymentResponse toResponse(Payment payment);

    @Named("mapToString")
    default String mapToString(Map<String, Object> metadata) {
        if (metadata == null) return null;
        try {
            return new ObjectMapper().writeValueAsString(metadata);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
