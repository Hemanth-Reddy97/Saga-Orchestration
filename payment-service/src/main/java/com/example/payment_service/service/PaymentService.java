package com.example.payment_service.service;


import java.util.List;

import com.example.ws.core.dto.Payment;

public interface PaymentService {
    List<Payment> findAll();

    Payment process(Payment payment);
}
