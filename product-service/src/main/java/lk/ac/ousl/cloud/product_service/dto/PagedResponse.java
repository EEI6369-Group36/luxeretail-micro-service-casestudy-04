package lk.ac.ousl.cloud.product_service.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Stable JSON shape for paged lists (instead of serialising Spring's Page directly). */
public record PagedResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PagedResponse<T> from(Page<T> page) {
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
