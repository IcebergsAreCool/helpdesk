package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.CustomerId;

public sealed interface CustomerEvent permits ContractChanged, ContactErased {
    CustomerId customer();
}
