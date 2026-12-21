package com.kleague.api.dto;

import java.util.List;

import org.springframework.data.domain.Page;

/** Spring의 Page를 그대로 JSON으로 내보내면 형식이 바뀔 수 있어서, 필요한 값만 담아요. */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
