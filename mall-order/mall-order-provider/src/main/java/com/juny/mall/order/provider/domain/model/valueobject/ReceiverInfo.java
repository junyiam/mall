package com.juny.mall.order.provider.domain.model.valueobject;


/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record ReceiverInfo(
        String name,
        String phone,
        String province,
        String city,
        String district,
        String detail
) {
    public ReceiverInfo {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name required");
        if (phone == null || phone.isBlank()) throw new IllegalArgumentException("phone required");
        if (detail == null || detail.isBlank()) throw new IllegalArgumentException("detail required");
    }
}
