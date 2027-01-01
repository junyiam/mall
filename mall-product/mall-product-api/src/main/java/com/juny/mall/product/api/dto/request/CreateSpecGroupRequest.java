package com.juny.mall.product.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 *
 * Created by jun.Y on 2026/12/28
 */
public record CreateSpecGroupRequest(
        @NotNull Long categoryId,
        @NotBlank String groupName,
        Integer sort
) implements Serializable {}
