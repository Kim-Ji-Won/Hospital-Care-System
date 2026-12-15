package com.hospital.backend.encounter.common;

/**
 * 검색어 q를 LIKE 패턴으로 바꾼다. 빈 값은 null(전체 조회).
 * MySQL 문자열에서 역슬래시가 이스케이프 문자라서 LIKE의 ESCAPE 문자는 '!'를 쓴다.
 */
public final class SearchTerm {
    private SearchTerm() {}

    public static String normalize(String q) {
        if (q == null || q.isBlank()) return null;
        return q.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    public static String contains(String term) { return "%" + term + "%"; }

    public static String startsWith(String term) { return term + "%"; }
}
