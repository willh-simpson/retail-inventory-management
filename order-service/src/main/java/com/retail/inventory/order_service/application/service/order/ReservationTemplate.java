package com.retail.inventory.order_service.application.service.order;

import com.retail.inventory.order_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.order_service.api.dto.order.response.ReservationResponse;

public interface ReservationTemplate {
    ReservationResponse reserve(ReservationRequest req);
}
