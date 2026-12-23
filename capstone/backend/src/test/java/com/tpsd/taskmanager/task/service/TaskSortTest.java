package com.tpsd.taskmanager.task.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tpsd.taskmanager.common.error.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Sort;

class TaskSortTest {

    @Test
    void defaultsToCreatedAtDescending() {
        assertThat(TaskSort.parse(null)).isEqualTo(TaskSort.DEFAULT);
        assertThat(TaskSort.parse(" ")).isEqualTo(TaskSort.DEFAULT);
        assertThat(TaskSort.DEFAULT.getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void parsesDueDateAscendingWithNullsLast() {
        Sort.Order order = TaskSort.parse("dueDate,asc").getOrderFor("dueDate");

        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(order.getNullHandling()).isEqualTo(Sort.NullHandling.NULLS_LAST);
    }

    @Test
    void parsesCreatedAtDescendingCaseInsensitively() {
        Sort.Order order = TaskSort.parse("CREATEDAT,DESC").getOrderFor("createdAt");

        assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void directionIsOptionalAndDefaultsToAscending() {
        assertThat(TaskSort.parse("dueDate").getOrderFor("dueDate").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @ParameterizedTest
    @ValueSource(strings = {"title,asc", "dueDate,sideways", "dueDate,asc,extra", "password", ","})
    void rejectsUnknownFieldsAndDirections(String raw) {
        assertThatThrownBy(() -> TaskSort.parse(raw)).isInstanceOf(BadRequestException.class);
    }
}
