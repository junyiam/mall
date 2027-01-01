package com.juny.mall.product.api.dto.response;


import com.juny.mall.product.api.enums.SpecValueTypeEnum;

import java.io.Serializable;
import java.util.Set;

/**
* 
* Created by jun.Y on 2026/12/28
*/
public record SpecParamResponse(
        Long paramId,
        Long groupId,
        Long categoryId,
        String paramName,
        boolean isSpec,
        boolean isRequired,
        boolean isSearchable,
        SpecValueTypeEnum valueType,
        Set<String> options,
        Integer sort
) implements Serializable {}
