package com.fintech.user.adapter.inbound.rest.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangePasswordRequest {
    private String oldPassword;

    @Size(min = 8)
    private String newPassword;
}
