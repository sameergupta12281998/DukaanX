package com.dukaanx.subscription.mapper;

import com.dukaanx.subscription.dto.SubscriptionPlanResponse;
import com.dukaanx.subscription.dto.SubscriptionResponse;
import com.dukaanx.subscription.entity.Subscription;
import com.dukaanx.subscription.entity.SubscriptionPlan;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDate;

@Mapper(componentModel = "spring", imports = LocalDate.class)
public interface SubscriptionMapper {

    SubscriptionPlanResponse toPlanResponse(SubscriptionPlan plan);

    @Mapping(target = "shopId", source = "shop.id")
    @Mapping(target = "active", expression = "java(subscription.getEndDate() != null && !LocalDate.now().isAfter(subscription.getEndDate()) && (\"ACTIVE\".equals(subscription.getStatus()) || \"TRIAL\".equals(subscription.getStatus())))")
    @Mapping(target = "expired", expression = "java(subscription.getEndDate() != null && LocalDate.now().isAfter(subscription.getEndDate()))")
    @Mapping(target = "daysRemaining", expression = "java(subscription.getEndDate() != null ? (int) java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), subscription.getEndDate()) : 0)")
    SubscriptionResponse toResponse(Subscription subscription);
}
