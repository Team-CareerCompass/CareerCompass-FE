package com.careercompass.feature.feed.domain.model

import com.careercompass.core.model.posting.Posting
import com.careercompass.core.model.posting.PostingQuery
import com.careercompass.core.model.posting.PostingSort
import com.careercompass.core.model.posting.PostingType
import java.time.LocalDate

/**
 * 마감일 필터 — 기능 스펙 F2-3 「필터 조건 · 마감일」(마감 임박순 / 마감일 지정 범위).
 *
 * 마감이 지난 공고는 목록에서 기본 숨김이고 [IncludeExpired]·[Range] 로만 드러난다. 조회는 서버가 거른다
 * ([FeedQuery.toPostingQuery] 가 `dueFrom`·`dueTo`·`includeNoDueDate`·`includeExpired` 로 옮긴다). 서버에 닿지
 * 못해 오프라인 스냅샷을 볼 때만 같은 규칙을 클라이언트가 판정한다([FeedQuery.filterOffline]).
 *
 * enum 이 아니라 sealed 인 이유 — [Range] 만 값(시작·종료일)을 들고 있는데 프리셋과 배타적이다. 「프리셋
 * 하나 + 범위 필드」로 나눠 두면 둘이 어긋난 상태(7일 이내인데 범위도 걸림)가 타입에 남는다.
 */
public sealed interface FeedDeadlineFilter {
    /** 마감 지난 공고만 숨기고 나머지(마감일 없음 포함)는 모두 보인다. */
    public data object All : FeedDeadlineFilter

    /** 오늘부터 7일 이내 마감(당일 포함). 마감일 없는 공고는 제외. */
    public data object WithinWeek : FeedDeadlineFilter

    /** 오늘부터 30일 이내 마감(당일 포함). 마감일 없는 공고는 제외. */
    public data object WithinMonth : FeedDeadlineFilter

    /** 마감 지난 공고까지 모두 보인다. */
    public data object IncludeExpired : FeedDeadlineFilter

    /**
     * 직접 고른 마감일 범위 — 양 끝을 포함하고, 마감일 없는 공고는 제외한다.
     *
     * **한쪽만 골라도 된다** — [start] 만이면 그날부터, [end] 만이면 그날까지다. 두 끝을 모두 강제하면
     * 「11월부터 마감하는 공고」를 보려는 사람이 반대쪽 끝을 아무 날이나 찍게 되어 조건이 왜곡된다.
     * 둘 다 비면 거르는 것이 없으므로 [All] 과 구분되지 않는다 — 값 자체를 만들지 못하게 막는다.
     *
     * 오늘 기준 「마감 지난 공고 숨김」을 얹지 않는 이유 — 날짜를 직접 고른 조회에까지 그 규칙을 적용하면
     * 지난 범위를 고른 결과가 언제나 빈 목록이 되어 필터가 거짓말을 한다.
     */
    public data class Range(
        val start: LocalDate?,
        val end: LocalDate?,
    ) : FeedDeadlineFilter {
        init {
            require(start != null || end != null) { "range must have at least one of start/end" }
            require(start == null || end == null || !end.isBefore(start)) {
                "range end must not be before start"
            }
        }

        /** [date] 가 범위 안인가 — 열린 쪽 끝은 항상 통과다. */
        public fun contains(date: LocalDate): Boolean = (start == null || !date.isBefore(start)) && (end == null || !date.isAfter(end))
    }
}

/**
 * 피드 목록 조회 조건 — 기능 스펙 F2-3 필터·정렬을 한 값으로 묶는다.
 *
 * 모든 조건을 서버 파라미터([toPostingQuery])로 옮긴다. 클라이언트가 직접 거르는 자리는 오프라인 스냅샷
 * 하나뿐이고, 거기서도 [deadline]·[searchQuery] 만 본다([filterOffline]).
 *
 * `data class` 가 아닌 이유 — [searchQuery] 를 **앞뒤 공백을 지운 값으로 저장**해야 하는데 data class 는
 * 생성자 인자를 가공해 저장할 수 없다. 대신 [copy]·[equals]·[hashCode]·[toString] 을 직접 제공한다.
 *
 * @property minScore 적합도 하한. [ALLOWED_MIN_SCORES] 의 값만 허용한다 — null 은 「전체」.
 * @property searchQuery 검색어(앞뒤 공백 제거). 빈 문자열이면 검색하지 않는다. 서버는 제목과 파싱 키워드를
 *  대소문자 무시 부분 문자열로 뒤진다.
 */
public class FeedQuery(
    public val types: Set<PostingType> = emptySet(),
    public val boardIds: Set<Long> = emptySet(),
    public val deadline: FeedDeadlineFilter = FeedDeadlineFilter.All,
    public val minScore: Int? = null,
    public val unreadOnly: Boolean = false,
    public val sort: PostingSort = PostingSort.CollectedDesc,
    searchQuery: String = "",
) {
    public val searchQuery: String = searchQuery.trim()

    init {
        require(minScore == null || minScore in ALLOWED_MIN_SCORES) {
            "minScore must be null or one of $ALLOWED_MIN_SCORES"
        }
    }

    public val hasSearchQuery: Boolean get() = searchQuery.isNotEmpty()

    /**
     * 아무 조건도 걸리지 않은 기본 조회(`FeedQuery()`)인가 — 오프라인 스냅샷([FeedSnapshot])은 이 조건의
     * 첫 페이지만 저장한다.
     */
    public val isDefault: Boolean get() = this == DEFAULT

    /**
     * 서버 `GET /postings` 쿼리로 옮긴다. 집합은 정렬해 실어 같은 조건이면 같은 요청이 되게 한다.
     *
     * 마감일 프리셋은 **절대 날짜로 풀어** 싣는다(`docs/spec/posting-query-contract.md`). 「오늘」의 정본을
     * 기기 시계 한 곳에 두려는 것이다 — 서버가 자기 시계로 「7일 이내」를 풀면 자정 근처에서 화면의 D-day 와
     * 하루 어긋난다.
     *
     * | [deadline] | `dueFrom` | `dueTo` | `includeNoDueDate` | `includeExpired` |
     * | --- | --- | --- | --- | --- |
     * | [FeedDeadlineFilter.All] | 오늘 | | true | |
     * | [FeedDeadlineFilter.WithinWeek] | 오늘 | 오늘+7 | false | |
     * | [FeedDeadlineFilter.WithinMonth] | 오늘 | 오늘+30 | false | |
     * | [FeedDeadlineFilter.IncludeExpired] | | | true | true |
     * | [FeedDeadlineFilter.Range] | 시작(있으면) | 종료(있으면) | false | |
     *
     * 범위가 하나라도 실리면 서버는 「오늘 이전 마감 숨김」을 얹지 않고 그 범위만 본다 — 그래서
     * [FeedDeadlineFilter.All] 은 `dueFrom`=오늘로 지난 공고를 숨기고, [FeedDeadlineFilter.Range] 는 지난
     * 날짜를 골라도 결과가 나온다.
     *
     * @param today 「오늘」 기준일. 호출자가 주입한 시계로 만든다.
     */
    public fun toPostingQuery(
        cursor: String?,
        today: LocalDate,
        limit: Int = PostingQuery.DEFAULT_LIMIT,
    ): PostingQuery {
        val due = deadline.toDueCondition(today)
        return PostingQuery(
            boardIds = boardIds.sorted(),
            types = types.sortedBy(PostingType::ordinal),
            minScore = minScore,
            unreadOnly = unreadOnly,
            searchQuery = searchQuery.takeIf { it.isNotEmpty() },
            dueFrom = due.from,
            dueTo = due.to,
            includeNoDueDate = due.includeNoDueDate,
            includeExpired = due.includeExpired,
            sort = sort,
            cursor = cursor,
            limit = limit,
        )
    }

    /**
     * 오프라인 스냅샷([FeedSnapshot])에 [deadline]·[searchQuery] 를 적용한다 — **서버에 닿지 못했을 때만** 쓴다.
     *
     * 온라인 조회는 서버가 거르므로 여기를 지나지 않는다(이슈 #159). 스냅샷은 기본 조회 첫 페이지의 사본이라
     * 지금 걸린 조건이 반영돼 있지 않고, 서버에 물을 수 없으니 그 조건을 적용할 곳이 클라이언트뿐이다.
     *
     * 마감일은 [toPostingQuery] 가 서버에 싣는 조건과 **같은 판정**이다(`DueCondition.matches`) — 프리셋을
     * 날짜로 푸는 규칙이 한 곳이라 온라인과 오프라인이 갈리지 않는다.
     *
     * 검색은 서버와 같지 않다. 서버는 제목과 파싱 키워드를 뒤지는데 목록 항목([Posting])에는 키워드가 없어
     * **제목만** 본다. 그래서 오프라인 결과는 서버 결과의 부분집합이다 — 걸려야 할 공고가 빠질 수는 있어도
     * 안 걸릴 공고가 끼지는 않는다.
     *
     * 유형·게시판·적합도·읽음은 여기서 다시 적용하지 않는다. 서버가 판단하는 몫이고, 클라이언트가 흉내 내기
     * 시작하면 온라인 결과와 어긋나는 두 번째 정본이 생긴다.
     *
     * @param today 「오늘」 기준일. 호출자가 주입한 시계로 만든다.
     */
    public fun filterOffline(
        postings: List<Posting>,
        today: LocalDate,
    ): List<Posting> {
        val due = deadline.toDueCondition(today)
        return postings.filter { due.matches(it.dueDate) && matchesSearch(it) }
    }

    private fun matchesSearch(posting: Posting): Boolean = searchQuery.isEmpty() || posting.title.contains(searchQuery, ignoreCase = true)

    public fun copy(
        types: Set<PostingType> = this.types,
        boardIds: Set<Long> = this.boardIds,
        deadline: FeedDeadlineFilter = this.deadline,
        minScore: Int? = this.minScore,
        unreadOnly: Boolean = this.unreadOnly,
        sort: PostingSort = this.sort,
        searchQuery: String = this.searchQuery,
    ): FeedQuery =
        FeedQuery(
            types = types,
            boardIds = boardIds,
            deadline = deadline,
            minScore = minScore,
            unreadOnly = unreadOnly,
            sort = sort,
            searchQuery = searchQuery,
        )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FeedQuery) return false
        return types == other.types &&
            boardIds == other.boardIds &&
            deadline == other.deadline &&
            minScore == other.minScore &&
            unreadOnly == other.unreadOnly &&
            sort == other.sort &&
            searchQuery == other.searchQuery
    }

    override fun hashCode(): Int {
        var result = types.hashCode()
        result = 31 * result + boardIds.hashCode()
        result = 31 * result + deadline.hashCode()
        result = 31 * result + (minScore ?: 0)
        result = 31 * result + unreadOnly.hashCode()
        result = 31 * result + sort.hashCode()
        result = 31 * result + searchQuery.hashCode()
        return result
    }

    override fun toString(): String =
        "FeedQuery(types=$types, boardIds=$boardIds, deadline=$deadline, minScore=$minScore, " +
            "unreadOnly=$unreadOnly, sort=$sort, searchQuery='$searchQuery')"

    public companion object {
        /**
         * 「적합도 하한」 필터의 선택지 — **F3-2 의 레이블 경계 그대로**(이슈 #200).
         *
         * 기능 스펙 F2-3 은 60·70·80 을 적었지만 **70 은 레이블 경계가 아니다.** F3-2 는 80↑「매우 적합」·
         * 60~79「적합」·40~59「보통」·39↓「낮음」으로 가르므로, 「70점 이상」으로 거르면 「적합」 구간이
         * 한가운데서 잘린 목록이 나온다 — 카드에는 여전히 「적합」이라고 적히고, 왜 어떤 「적합」은 빠졌는지
         * 화면이 설명할 말을 갖지 못한다. 사용자가 **고른 값**과 화면이 **부르는 이름**이 같은 경계를 쓰게
         * 하려고 70 을 뺀다. 이미 #141 에서 4축 충족 경계를 F3-2 의 60 으로 모은 것과 같은 판정이다.
         *
         * **명세 F2-3 에서 벗어나는 선택이다.** 이탈의 근거와 명세 쪽 수정 요청은
         * `docs/spec/suitability-score-boundary.md` 에 적었다.
         *
         * 40(「보통」 경계)을 넣지 않은 이유 — 「39점 이하만 빼는」 필터라 걸어도 거의 아무것도 걸러지지
         * 않는다. 없는 선택지를 늘리는 대신 스펙이 준 개수(3개: 전체·60·80)를 지킨다.
         *
         * 이 집합이 줄었으므로 **저장된 옛 조건에 70 이 남아 있을 수 있다.** 되읽는 자리
         * (presentation 의 `FeedInputDraft.restoredMinScore`)가 이 집합으로 거르고, 통과 못 한 값은
         * 「전체」로 접는다 — 여기 `require` 가 살아난 프로세스를 죽이지 않게.
         */
        public val ALLOWED_MIN_SCORES: Set<Int> = setOf(60, 80)

        private val DEFAULT: FeedQuery by lazy { FeedQuery() }
    }
}

/**
 * 마감일 프리셋을 날짜로 푼 조건 — 서버 쿼리와 오프라인 판정이 같은 값을 쓴다.
 *
 * 뜻은 서버의 마감일 조건(BE `PostingQueryService.appendDueConditions`)과 같다. 양 끝을 포함하고, 마감일 없는
 * 공고는 날짜와 무관하게 [includeNoDueDate] 로만 가른다.
 */
private data class DueCondition(
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val includeNoDueDate: Boolean,
    val includeExpired: Boolean = false,
) {
    fun matches(dueDate: LocalDate?): Boolean {
        if (dueDate == null) return includeNoDueDate
        return (from == null || !dueDate.isBefore(from)) && (to == null || !dueDate.isAfter(to))
    }
}

private fun FeedDeadlineFilter.toDueCondition(today: LocalDate): DueCondition =
    when (this) {
        FeedDeadlineFilter.All -> DueCondition(from = today, includeNoDueDate = true)
        FeedDeadlineFilter.WithinWeek -> DueCondition(from = today, to = today.plusDays(WEEK_DAYS), includeNoDueDate = false)
        FeedDeadlineFilter.WithinMonth -> DueCondition(from = today, to = today.plusDays(MONTH_DAYS), includeNoDueDate = false)
        FeedDeadlineFilter.IncludeExpired -> DueCondition(includeNoDueDate = true, includeExpired = true)
        is FeedDeadlineFilter.Range -> DueCondition(from = start, to = end, includeNoDueDate = false)
    }

private const val WEEK_DAYS = 7L
private const val MONTH_DAYS = 30L
