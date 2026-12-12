package com.example.clubactivitysignup.dto.activity;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * 统一分页出参：content / totalElements / totalPages / number / size。
 */
public record PageDto<T>(List<T> content, long totalElements, int totalPages, int number, int size) {

    public static <S, T> PageDto<T> of(Page<S> page, Function<S, T> mapper) {
        return new PageDto<>(
                page.getContent().stream().map(mapper).toList(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.getNumber(),
                page.getSize());
    }
}
