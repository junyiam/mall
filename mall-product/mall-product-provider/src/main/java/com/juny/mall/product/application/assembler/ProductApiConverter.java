package com.juny.mall.product.application.assembler;


import com.juny.mall.product.api.dto.request.CreateProductRequest;
import com.juny.mall.product.api.dto.request.ListProductRequest;
import com.juny.mall.product.api.dto.request.UpdateProductRequest;
import com.juny.mall.product.application.command.CreateProductCommand;
import com.juny.mall.product.application.command.ListProductCommand;
import com.juny.mall.product.application.command.UpdateProductCommand;
import org.mapstruct.Mapper;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Mapper(componentModel = "spring")
public interface ProductApiConverter {
    CreateProductCommand toCreateCommand(CreateProductRequest request);

    UpdateProductCommand toUpdateCommand(UpdateProductRequest request);

    ListProductCommand toListCommand(ListProductRequest request);
}
