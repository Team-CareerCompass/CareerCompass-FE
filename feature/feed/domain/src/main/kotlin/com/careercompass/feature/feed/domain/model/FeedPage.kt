package com.careercompass.feature.feed.domain.model

import com.careercompass.core.model.posting.Posting

/**
 * 피드 한 페이지 — 서버가 조회 조건을 모두 적용해 돌려준 결과.
 *
 * 서버는 다음 페이지에 실을 항목이 있을 때만 [nextCursor] 를 준다. 그래서 [postings] 가 비면 [nextCursor] 도
 * 없다 — 빈 페이지가 곧 끝이다.
 */
public data class FeedPage(
    val postings: List<Posting>,
    val nextCursor: String?,
) {
    init {
        require(nextCursor == null || nextCursor.isNotBlank()) { "nextCursor must be null or non-blank" }
    }

    public val hasNext: Boolean get() = nextCursor != null
}
