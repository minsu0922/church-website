package com.church.website.service;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** 교역자·예배·부서·메뉴의 순서 올리기·내리기 공통 코드. */
final class DisplayOrder {

    private DisplayOrder() {
    }

    /**
     * 목록 순서를 0부터 다시 매긴 뒤 id 항목을 delta(-1 위, +1 아래)만큼 옮긴다.
     * 중간에 지운 항목 때문에 순서 값이 비거나 겹쳐도 다시 매기므로 바르게 옮겨진다.
     * 맨 끝이라 못 옮기면 false.
     */
    static <T> boolean move(List<T> list, Long id, int delta,
                            Function<T, Long> idOf, BiConsumer<T, Integer> setOrder) {
        int idx = -1;
        for (int i = 0; i < list.size(); i++) {
            setOrder.accept(list.get(i), i);
            if (idOf.apply(list.get(i)).equals(id)) idx = i;
        }
        int target = idx + delta;
        if (idx < 0 || target < 0 || target >= list.size()) return false;
        setOrder.accept(list.get(idx), target);
        setOrder.accept(list.get(target), idx);
        return true;
    }
}
