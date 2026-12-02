package com.vehicleinventory.vehicle.infrastructure.web.dto;

import com.vehicleinventory.vehicle.core.gateway.PageResult;
import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(List<T> items, int page, int size, long totalElements, long totalPages) {
    public static <T, R> PageResponse<R> from(PageResult<T> result, Function<T, R> mapper) {
        return new PageResponse<>(result.items().stream().map(mapper).toList(),
                result.page(), result.size(), result.totalElements(),
                (result.totalElements() + result.size() - 1) / result.size());
    }
}
