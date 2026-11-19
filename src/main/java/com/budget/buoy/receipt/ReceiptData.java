package com.budget.buoy.receipt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ReceiptData(
    @NotBlank String merchant,
    @NotNull Double total,
    String date
) {}