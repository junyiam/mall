package com.juny.mall.order.provider.application.assembler;


import com.juny.mall.order.api.dto.request.CreateOrderRequest;
import com.juny.mall.order.provider.application.command.CreateOrderCommand;
import com.juny.mall.order.provider.application.command.ListOrderCommand;
import org.mapstruct.Mapper;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
@Mapper(componentModel = "spring")
public interface OrderApiConverter {

    CreateOrderCommand toCommand(CreateOrderRequest request);

    ListOrderCommand toCommand(ListOrderCommand request);

    CreateOrderCommand.OrderLine toOrderLine(CreateOrderRequest.OrderLineInput input);
}
