package com.juny.mall.product.api.dto.response;


import java.io.Serializable;

/**
* 
* Created by jun.Y on 2026/12/28
*/
public record SpecGroupResponse(
        Long groupId,
        Long categoryId,
        String groupName,
        Integer sort
) implements Serializable {}
