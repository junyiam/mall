package com.juny.mall.product.api.dto.request;

import com.juny.mall.product.api.enums.SpecValueTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;
import java.util.Set;

/**
 *
 * Created by jun.Y on 2026/12/28
 */
public record CreateSpecParamRequest(
        @NotNull Long groupId,
        @NotBlank String paramName,
        boolean isSpec,
        boolean isRequired,
        boolean isSearchable,
        @NotNull
        SpecValueTypeEnum valueType,
        Set<String> options,
        Integer sort
) implements Serializable {}
