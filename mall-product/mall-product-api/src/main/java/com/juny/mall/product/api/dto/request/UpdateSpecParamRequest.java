package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.NotNull;

import java.io.Serializable;
import java.util.Set;

/**
 *
 * Created by jun.Y on 2026/12/28
 */
public record UpdateSpecParamRequest(
        @NotNull Long paramId,
        String paramName,
        Boolean isRequired,
        Boolean isSearchable,
        Set<String> options,
        Integer sort
) implements Serializable {}
