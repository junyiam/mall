package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
* 
* Created by jun.Y on 2026/12/28
*/
public record UpdateSpecGroupRequest(
        @NotNull Long groupId,
        @NotBlank String groupName,
        Integer sort
) implements Serializable {}
