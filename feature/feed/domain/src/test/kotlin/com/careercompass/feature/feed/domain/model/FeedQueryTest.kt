package com.careercompass.feature.feed.domain.model

import com.careercompass.core.model.posting.Posting
import com.careercompass.core.model.posting.PostingQuery
import com.careercompass.core.model.posting.PostingSort
import com.careercompass.core.model.posting.PostingType
import com.careercompass.feature.feed.domain.TODAY
import com.careercompass.feature.feed.domain.posting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FeedQueryTest {
    /**
     * 선택지는 F3-2 레이블 경계 둘뿐이다(이슈 #200). 값을 [FeedQuery.ALLOWED_MIN_SCORES] 에서 읽어 오지 않고
     * **여기 그대로 적는다** — 두 곳이 같은 상수를 보면 상수가 틀려도 초록이라, 이 테스트가 무는 것이 없다.
     */
    @Test
    fun `minScore 는 null 또는 60·80 만 허용한다`() {
        assertEquals(setOf(60, 80), FeedQuery.ALLOWED_MIN_SCORES)
        listOf(null, 60, 80).forEach { FeedQuery(minScore = it) }
        listOf(0, 59, 65, 81, 100).forEach { score ->
            assertThrows(IllegalArgumentException::class.java) { FeedQuery(minScore = score) }
        }
    }

    /** 스펙 F2-3 이 적었던 70 은 이제 선택지가 아니다 — 만들려 하면 그 자리에서 거절된다. */
    @Test
    fun `없어진 선택지 70 은 조회 조건으로 만들 수 없다`() {
        assertThrows(IllegalArgumentException::class.java) { FeedQuery(minScore = 70) }
    }

    @Test
    fun `검색어는 앞뒤 공백을 지워 저장하고 같은 값으로 취급한다`() {
        val query = FeedQuery(searchQuery = "  카카오 인턴 ")

        assertEquals("카카오 인턴", query.searchQuery)
        assertTrue(query.hasSearchQuery)
        assertEquals(FeedQuery(searchQuery = "카카오 인턴"), query)
        assertEquals(FeedQuery(searchQuery = "카카오 인턴").hashCode(), query.hashCode())
        assertEquals("", query.copy(searchQuery = "   ").searchQuery)
        assertFalse(FeedQuery().hasSearchQuery)
    }

    @Test
    fun `기본 조회는 오늘부터의 마감일 하한만 싣는다`() {
        val postingQuery = FeedQuery().toPostingQuery(cursor = null, today = TODAY)

        assertEquals(PostingQuery(dueFrom = TODAY), postingQuery)
        assertEquals(emptyList<Long>(), postingQuery.boardIds)
        assertEquals(emptyList<PostingType>(), postingQuery.types)
        assertEquals(null, postingQuery.minScore)
        assertFalse(postingQuery.unreadOnly)
        assertEquals(null, postingQuery.searchQuery)
        assertTrue(postingQuery.includeNoDueDate)
        assertFalse(postingQuery.includeExpired)
        assertEquals(PostingSort.CollectedDesc, postingQuery.sort)
        assertEquals(PostingQuery.DEFAULT_LIMIT, postingQuery.limit)
    }

    @Test
    fun `모든 조건을 서버 쿼리로 옮기고 집합은 정렬해 싣는다`() {
        val query =
            FeedQuery(
                types = setOf(PostingType.Contest, PostingType.Recruit),
                boardIds = setOf(7L, 3L),
                deadline = FeedDeadlineFilter.WithinWeek,
                minScore = 80,
                unreadOnly = true,
                sort = PostingSort.ScoreDesc,
                searchQuery = " 카카오 ",
            )

        val postingQuery = query.toPostingQuery(cursor = "abc", today = TODAY, limit = 50)

        assertEquals(
            PostingQuery(
                boardIds = listOf(3L, 7L),
                types = listOf(PostingType.Recruit, PostingType.Contest),
                minScore = 80,
                unreadOnly = true,
                searchQuery = "카카오",
                dueFrom = TODAY,
                dueTo = TODAY.plusDays(7),
                includeNoDueDate = false,
                sort = PostingSort.ScoreDesc,
                cursor = "abc",
                limit = 50,
            ),
            postingQuery,
        )
    }

    /** 프리셋을 날짜로 푸는 표 — `docs/spec/posting-query-contract.md` 의 표와 한 줄씩 맞는다. */
    @Test
    fun `마감일 프리셋은 오늘 기준 절대 날짜로 풀어 싣는다`() {
        fun due(deadline: FeedDeadlineFilter) = FeedQuery(deadline = deadline).toPostingQuery(cursor = null, today = TODAY)

        assertEquals(PostingQuery(dueFrom = TODAY, includeNoDueDate = true), due(FeedDeadlineFilter.All))
        assertEquals(
            PostingQuery(dueFrom = TODAY, dueTo = TODAY.plusDays(7), includeNoDueDate = false),
            due(FeedDeadlineFilter.WithinWeek),
        )
        assertEquals(
            PostingQuery(dueFrom = TODAY, dueTo = TODAY.plusDays(30), includeNoDueDate = false),
            due(FeedDeadlineFilter.WithinMonth),
        )
        assertEquals(PostingQuery(includeExpired = true, includeNoDueDate = true), due(FeedDeadlineFilter.IncludeExpired))
    }

    @Test
    fun `직접 지정 범위는 고른 끝만 싣고 오늘을 얹지 않는다`() {
        fun due(range: FeedDeadlineFilter.Range) = FeedQuery(deadline = range).toPostingQuery(cursor = null, today = TODAY)

        assertEquals(
            PostingQuery(dueFrom = NOVEMBER_FIRST, dueTo = NOVEMBER_LAST, includeNoDueDate = false),
            due(FeedDeadlineFilter.Range(start = NOVEMBER_FIRST, end = NOVEMBER_LAST)),
        )
        assertEquals(
            PostingQuery(dueFrom = NOVEMBER_FIRST, includeNoDueDate = false),
            due(FeedDeadlineFilter.Range(start = NOVEMBER_FIRST, end = null)),
        )
        // 지난 범위를 골라도 includeExpired 를 켜지 않는다 — 범위가 실리면 서버가 오늘 기준 숨김을 얹지 않는다.
        val past = FeedDeadlineFilter.Range(start = null, end = TODAY.minusDays(1))
        assertEquals(PostingQuery(dueTo = TODAY.minusDays(1), includeNoDueDate = false), due(past))
    }

    @Test
    fun `오프라인 기본 필터는 마감 지난 공고만 숨기고 당일 마감·마감일 없음은 보인다`() {
        assertEquals(listOf(2L, 3L, 4L, 5L, 6L, 7L), offlineIds(FeedQuery()))
    }

    @Test
    fun `오프라인 IncludeExpired 는 마감 지난 공고까지 보인다`() {
        assertEquals(ALL.map(Posting::id), offlineIds(FeedQuery(deadline = FeedDeadlineFilter.IncludeExpired)))
    }

    @Test
    fun `오프라인 WithinWeek·WithinMonth 는 오늘부터 7·30일째까지 포함하고 마감일 없는 공고·지난 공고는 뺀다`() {
        assertEquals(listOf(2L, 3L), offlineIds(FeedQuery(deadline = FeedDeadlineFilter.WithinWeek)))
        assertEquals(listOf(2L, 3L, 4L, 5L), offlineIds(FeedQuery(deadline = FeedDeadlineFilter.WithinMonth)))
    }

    @Test
    fun `오프라인 Range 는 양 끝을 포함하고 오늘과 무관하며 한쪽만 골라도 된다`() {
        fun range(
            start: LocalDate?,
            end: LocalDate?,
        ) = offlineIds(FeedQuery(deadline = FeedDeadlineFilter.Range(start = start, end = end)))

        assertEquals(listOf(3L, 4L), range(TODAY.plusDays(7), TODAY.plusDays(8)))
        assertEquals(listOf(1L), range(TODAY.minusDays(3), TODAY.minusDays(1)))
        assertEquals(listOf(5L, 6L), range(TODAY.plusDays(30), null))
        assertEquals(listOf(1L, 2L), range(null, TODAY))
    }

    @Test
    fun `오프라인 검색은 제목에 대소문자 무시로 포함되는 공고만 남기고 마감일 필터와 함께 적용된다`() {
        val postings =
            listOf(
                posting(id = 10, title = "2026 KAKAO SW 인턴십", dueDate = TODAY.plusDays(3)),
                posting(id = 11, title = "kakao 스타일 공모전", dueDate = TODAY.plusDays(20)),
                posting(id = 12, title = "네이버 신입 채용", dueDate = TODAY.plusDays(3)),
            )

        assertEquals(listOf(10L, 11L), offlineIds(FeedQuery(searchQuery = " Kakao "), postings))
        assertEquals(listOf(10L), offlineIds(FeedQuery(searchQuery = "sw 인턴"), postings))
        assertEquals(emptyList<Long>(), offlineIds(FeedQuery(searchQuery = "라인"), postings))
        assertEquals(
            listOf(10L),
            offlineIds(FeedQuery(deadline = FeedDeadlineFilter.WithinWeek, searchQuery = "kakao"), postings),
        )
    }

    /** 유형·게시판·적합도·읽음은 서버 몫이라 스냅샷에 다시 걸지 않는다 — 걸면 온라인과 다른 두 번째 정본이 생긴다. */
    @Test
    fun `오프라인 필터는 서버 조건을 흉내 내지 않는다`() {
        val query = FeedQuery(types = setOf(PostingType.Scholarship), boardIds = setOf(99L), minScore = 80, unreadOnly = true)

        assertEquals(listOf(2L, 3L, 4L, 5L, 6L, 7L), offlineIds(query))
    }

    @Test
    fun `isDefault 는 아무 조건도 걸리지 않은 조회만 참이다`() {
        assertTrue(FeedQuery().isDefault)
        assertTrue(FeedQuery(searchQuery = "   ").isDefault)

        assertFalse(FeedQuery(types = setOf(PostingType.Recruit)).isDefault)
        assertFalse(FeedQuery(boardIds = setOf(1L)).isDefault)
        assertFalse(FeedQuery(deadline = FeedDeadlineFilter.WithinWeek).isDefault)
        assertFalse(FeedQuery(deadline = FeedDeadlineFilter.Range(start = NOVEMBER_FIRST, end = null)).isDefault)
        assertFalse(FeedQuery(minScore = 60).isDefault)
        assertFalse(FeedQuery(unreadOnly = true).isDefault)
        assertFalse(FeedQuery(sort = PostingSort.DueAsc).isDefault)
        assertFalse(FeedQuery(searchQuery = "카카오").isDefault)
        assertTrue(FeedQuery(searchQuery = "카카오").copy(searchQuery = "").isDefault)
    }

    @Test
    fun `범위는 한쪽만 골라도 되지만 둘 다 비거나 뒤집히면 만들 수 없다`() {
        FeedDeadlineFilter.Range(start = NOVEMBER_FIRST, end = null)
        FeedDeadlineFilter.Range(start = null, end = NOVEMBER_LAST)
        FeedDeadlineFilter.Range(start = NOVEMBER_FIRST, end = NOVEMBER_FIRST)

        assertThrows(IllegalArgumentException::class.java) {
            FeedDeadlineFilter.Range(start = null, end = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FeedDeadlineFilter.Range(start = NOVEMBER_LAST, end = NOVEMBER_FIRST)
        }
    }

    @Test
    fun `범위는 양 끝을 포함하고 열린 쪽은 언제나 통과한다`() {
        val november = FeedDeadlineFilter.Range(start = NOVEMBER_FIRST, end = NOVEMBER_LAST)

        assertTrue(november.contains(NOVEMBER_FIRST))
        assertTrue(november.contains(NOVEMBER_LAST))
        assertFalse(november.contains(NOVEMBER_FIRST.minusDays(1)))
        assertFalse(november.contains(NOVEMBER_LAST.plusDays(1)))

        val fromNovember = FeedDeadlineFilter.Range(start = NOVEMBER_FIRST, end = null)
        assertTrue(fromNovember.contains(NOVEMBER_LAST.plusYears(1)))
        assertFalse(fromNovember.contains(NOVEMBER_FIRST.minusDays(1)))

        val untilNovember = FeedDeadlineFilter.Range(start = null, end = NOVEMBER_LAST)
        assertTrue(untilNovember.contains(NOVEMBER_FIRST.minusYears(1)))
        assertFalse(untilNovember.contains(NOVEMBER_LAST.plusDays(1)))
    }

    @Test
    fun `copy 는 바꾼 필드만 반영한다`() {
        val base = FeedQuery(types = setOf(PostingType.Scholarship), minScore = 60)

        val copied = base.copy(unreadOnly = true)

        assertEquals(setOf(PostingType.Scholarship), copied.types)
        assertEquals(60, copied.minScore)
        assertTrue(copied.unreadOnly)
        assertFalse(copied == base)
    }
}

private fun offlineIds(
    query: FeedQuery,
    postings: List<Posting> = ALL,
): List<Long> = query.filterOffline(postings, TODAY).map(Posting::id)

private val ALL: List<Posting> =
    listOf(
        posting(id = 1, title = "어제 마감", dueDate = TODAY.minusDays(1)),
        posting(id = 2, title = "오늘 마감", dueDate = TODAY),
        posting(id = 3, title = "7일 뒤 마감", dueDate = TODAY.plusDays(7)),
        posting(id = 4, title = "8일 뒤 마감", dueDate = TODAY.plusDays(8)),
        posting(id = 5, title = "30일 뒤 마감", dueDate = TODAY.plusDays(30)),
        posting(id = 6, title = "31일 뒤 마감", dueDate = TODAY.plusDays(31)),
        posting(id = 7, title = "마감일 없음", dueDate = null),
    )

private val NOVEMBER_FIRST: LocalDate = LocalDate.of(2026, 11, 1)
private val NOVEMBER_LAST: LocalDate = LocalDate.of(2026, 11, 30)
