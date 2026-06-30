package com.dukaanx.payment.mapper;

import com.dukaanx.payment.dto.PaymentResponse;
import com.dukaanx.payment.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "shopId", source = "shop.id")
    @Mapping(target = "planName", source = "plan.name")
    PaymentResponse toResponse(Payment payment);
}
