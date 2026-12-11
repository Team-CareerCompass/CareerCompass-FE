package com.careercompass.feature.feed.domain.usecase

import com.careercompass.core.domain.error.CoreDataFailure
import com.careercompass.core.domain.testing.FakePostingRepository
import com.careercompass.core.model.paging.CursorPage
import com.careercompass.core.model.posting.PostingQuery
import com.careercompass.core.model.posting.PostingSort
import com.careercompass.core.model.posting.PostingType
import com.careercompass.feature.feed.domain.FIXED_CLOCK
import com.careercompass.feature.feed.domain.TODAY
import com.careercompass.feature.feed.domain.model.FeedDeadlineFilter
import com.careercompass.feature.feed.domain.model.FeedPage
import com.careercompass.feature.feed.domain.model.FeedQuery
import com.careercompass.feature.feed.domain.posting
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class GetFeedPageUseCaseTest {
    private fun useCase(repository: FakePostingRepository) = GetFeedPageUseCase(repository, FIXED_CLOCK)

    @Test
    fun `조건을 커서와 함께 서버 쿼리로 옮기고 오늘은 주입된 시계로 정한다`() =
        runTest {
            val repository = FakePostingRepository(onGetPostings = { Result.success(CursorPage(items = emptyList(), nextCursor = null)) })
            val query =
                FeedQuery(
                    types = setOf(PostingType.Scholarship),
                    boardIds = setOf(3L),
                    deadline = FeedDeadlineFilter.WithinWeek,
                    minScore = 80,
                    unreadOnly = true,
                    sort = PostingSort.DueAsc,
                    searchQuery = "인턴",
                )

            useCase(repository)(query, cursor = "abc").getOrThrow()

            assertEquals(
                PostingQuery(
                    boardIds = listOf(3L),
                    types = listOf(PostingType.Scholarship),
                    minScore = 80,
                    unreadOnly = true,
                    searchQuery = "인턴",
                    dueFrom = TODAY,
                    dueTo = TODAY.plusDays(7),
                    includeNoDueDate = false,
                    sort = PostingSort.DueAsc,
                    cursor = "abc",
                ),
                repository.queries.single(),
            )
        }

    /**
     * 서버가 준 페이지를 다시 거르지 않는다(이슈 #159). 조건에 안 맞아 보이는 항목이 와도 그대로 넘긴다 —
     * 무엇이 조건에 맞는지는 서버가 정본이고(검색은 키워드까지 뒤진다), 클라이언트가 제목만 보고 한 번 더
     * 거르면 서버가 찾아 준 공고를 지우게 된다.
     */
    @Test
    fun `서버가 돌려준 페이지를 클라이언트에서 다시 거르지 않는다`() =
        runTest {
            val keywordHit = posting(id = 1, title = "2026 하계 채용", dueDate = TODAY.plusDays(3))
            val expired = posting(id = 2, title = "어제 마감", dueDate = TODAY.minusDays(1))
            val repository =
                FakePostingRepository(
                    onGetPostings = { Result.success(CursorPage(items = listOf(keywordHit, expired), nextCursor = "next")) },
                )

            val page = useCase(repository)(FeedQuery(searchQuery = "스프링")).getOrThrow()

            assertEquals(FeedPage(postings = listOf(keywordHit, expired), nextCursor = "next"), page)
            assertTrue(page.hasNext)
        }

    @Test
    fun `조회가 실패하면 실패를 그대로 돌려준다`() =
        runTest {
            val repository =
                FakePostingRepository.strict().apply {
                    onGetPostings = { Result.failure(CoreDataFailure.NetworkUnavailable(UnknownHostException())) }
                }

            val outcome = useCase(repository)(FeedQuery())

            assertTrue(outcome.exceptionOrNull() is CoreDataFailure.NetworkUnavailable)
        }
}
