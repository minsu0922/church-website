package com.church.website.service;

import java.util.List;

/** 공개 화면이 그리는 메뉴 한 칸. 캐시에 담아 모든 요청이 같이 쓰므로 바꿀 수 없게 둔다. */
public record MenuItem(String name, String url, List<MenuItem> children) {

    public MenuItem {
        children = List.copyOf(children);
    }

    /**
     * 대메뉴 강조 여부. 주소가 같거나 하위 메뉴 주소가 같으면 강조한다.
     * 하위 메뉴가 없으면 첫 경로 조각만 비교해 /notice/list 메뉴를 /notice/detail/3 에서도 강조한다.
     */
    public boolean activeFor(String path) {
        if (path == null) return false;
        if (path.equals(url)) return true;
        if (!children.isEmpty()) return children.stream().anyMatch(c -> path.equals(c.url()));
        String seg = firstSegment(url);
        return !seg.isEmpty() && seg.equals(firstSegment(path));
    }

    private static String firstSegment(String u) {
        if (!u.startsWith("/")) return "";
        int end = u.indexOf('/', 1);
        return end < 0 ? u.substring(1) : u.substring(1, end);
    }
}
