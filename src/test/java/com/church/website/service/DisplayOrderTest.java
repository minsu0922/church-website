package com.church.website.service;

import com.church.website.entity.Department;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DisplayOrderTest {

    private Department dept(long id, int order) {
        Department d = new Department();
        d.setId(id);
        d.setDisplayOrder(order);
        return d;
    }

    @Test
    void 순서값이_비어도_다시_매긴_뒤_한_칸_옮긴다() {
        // 중간 항목을 지워 0, 5, 9처럼 비었다
        List<Department> list = List.of(dept(1, 0), dept(2, 5), dept(3, 9));

        boolean moved = DisplayOrder.move(list, 3L, -1, Department::getId, Department::setDisplayOrder);

        assertThat(moved).isTrue();
        assertThat(list).extracting(Department::getDisplayOrder).containsExactly(0, 2, 1);
    }

    @Test
    void 맨_위에서_올리거나_맨_아래에서_내리면_옮기지_않는다() {
        List<Department> list = List.of(dept(1, 0), dept(2, 1));

        assertThat(DisplayOrder.move(list, 1L, -1, Department::getId, Department::setDisplayOrder)).isFalse();
        assertThat(DisplayOrder.move(list, 2L, 1, Department::getId, Department::setDisplayOrder)).isFalse();
        assertThat(DisplayOrder.move(list, 99L, 1, Department::getId, Department::setDisplayOrder)).isFalse();
    }
}
