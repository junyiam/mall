package com.juny.mall.bff.admin.assembler;


import com.juny.mall.bff.admin.dto.request.AdminCreateProductRequest;
import com.juny.mall.bff.admin.dto.request.AdminListProductRequest;
import com.juny.mall.bff.admin.dto.request.AdminSkuRequest;
import com.juny.mall.bff.admin.dto.request.AdminUpdateProductRequest;
import com.juny.mall.product.api.dto.comm.SkuDTO;
import com.juny.mall.product.api.dto.request.CreateProductRequest;
import com.juny.mall.product.api.dto.request.ListProductRequest;
import com.juny.mall.product.api.dto.request.UpdateProductRequest;
import org.mapstruct.Mapper;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
@Mapper(componentModel = "spring")
public interface AdminProductRequestAssembler {

    CreateProductRequest toCreateCommand(AdminCreateProductRequest request);

    UpdateProductRequest toUpdateCommand(AdminUpdateProductRequest request);

    ListProductRequest toListCommand(AdminListProductRequest request);

    SkuDTO toSkuDTO(AdminSkuRequest sku);
}
