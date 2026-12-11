package com.careercompass.feature.feed.domain.usecase

import com.careercompass.core.domain.repository.PostingRepository
import com.careercompass.feature.feed.domain.model.FeedPage
import com.careercompass.feature.feed.domain.model.FeedQuery
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * 피드 한 페이지를 조회한다 — 조건은 전부 서버가 거른다([FeedQuery.toPostingQuery]).
 *
 * 검색어·마감일도 서버 파라미터로 나가므로(이슈 #159) 받은 페이지를 클라이언트가 다시 거르지 않는다. 여기서
 * 하는 일은 「오늘」을 주입된 [Clock] 으로 정해 마감일 프리셋을 절대 날짜로 풀게 하는 것 하나다.
 */
public class GetFeedPageUseCase
    @Inject
    constructor(
        private val postingRepository: PostingRepository,
        private val clock: Clock,
    ) {
        public suspend operator fun invoke(
            query: FeedQuery,
            cursor: String? = null,
        ): Result<FeedPage> {
            val page =
                postingRepository
                    .getPostings(query.toPostingQuery(cursor = cursor, today = LocalDate.now(clock)))
                    .getOrElse { return Result.failure(it) }
            return Result.success(FeedPage(postings = page.items, nextCursor = page.nextCursor))
        }
    }
