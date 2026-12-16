package com.warehouse.event;

public record OutboundApprovedEvent(Long orderId, String orderNo, Long approvedById) {}
