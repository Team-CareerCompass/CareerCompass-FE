package com.careercompass.feature.feed.presentation

/** Stable identifiers for the listing categories rendered by the feed (spec F2-3 「공고 유형」). */
public enum class FeedListingCategory {
    All,
    Employment,
    Scholarship,
    Contest,
    ExternalActivity,
    Other,
}

/** A localized filter option displayed above the feed results. */
public data class FeedFilterUiModel(
    val category: FeedListingCategory,
    val label: String,
) {
    init {
        requireNonBlank("filter label", label)
    }
}

/** The currently selected, localized sort option. */
public data class FeedSortUiModel(
    val id: String,
    val label: String,
) {
    init {
        requireNonBlank("sort id", id)
        requireNonBlank("sort label", label)
    }
}

/**
 * 카드의 점수 자리에 무엇을 보일지 (기능 스펙 F2-3 「적합도 점수 표시 조건」·F3-1 「처리 시점」).
 *
 * 점수가 없는 이유를 둘로 가른다 — 프로필이 비어 산출을 못 하는 것과 아직 분석이 끝나지 않은 것은
 * 사용자가 할 일이 다르다. 하나로 뭉치면 프로필을 안 채운 사용자에게 목록이 영원히 「분석 중」이다.
 */
public sealed interface FeedSuitabilityState {
    /** 서버가 준 점수. */
    public data class Scored(
        val score: Int,
    ) : FeedSuitabilityState {
        init {
            require(score in 0..100) { "score must be between 0 and 100: $score" }
        }
    }

    /**
     * 아직 파싱·분석이 끝나지 않았다 — **그리고 파싱이 영구 실패한 공고도 여기로 온다.**
     *
     * 계약이 둘을 가르지 못해서다(이슈 #200): 목록 응답의 `score` 는 nullable 한 숫자일 뿐, 「왜 없는지」를
     * 실은 필드가 없다. 사용자가 할 수 있는 일도 같다(둘 다 기다리는 것 말고는 없다)는 점에서 지금의 한
     * 문구가 거짓말은 아니지만, 영구 실패한 공고에는 영원히 「분석 중」이라고 적힌다. 필요한 계약 변경은
     * `docs/spec/suitability-score-boundary.md` 에.
     */
    public data object Analyzing : FeedSuitabilityState

    /**
     * 프로필(희망 직무·관심 태그)이 비어 산출 자체가 불가능하다.
     *
     * [Analyzing] 과 갈라 두는 이유는 **사용자가 할 일이 다르기 때문**이다 — 여기서는 프로필을 채우면
     * 점수가 나오고, 저기서는 기다리는 것 말고 할 수 있는 일이 없다(이슈 #100).
     */
    public data object ProfileIncomplete : FeedSuitabilityState
}

/**
 * Display-only data for one listing card (기능 스펙 F2-3 「카드 정보」).
 *
 * @property collectedAtLabel 언제 모아 온 공고인지(「오늘 수집」·「수집 3일 전」). **비어 있을 수 없다** —
 *  [isNew] 의 초록 점이 색으로만 말하던 「오늘 들어온 것」을 이 문구가 대신 말하므로, 없으면 색각 이상·
 *  흑백 환경에서 수집 시점을 알 길이 사라진다.
 * @property isNew 오늘 수집분. 문구가 이미 같은 말을 하므로 점은 **훑어보기를 돕는 덧표시**일 뿐이다.
 * @property isRead 읽은 공고. 목록을 훑어 내려가며 「어디까지 봤더라」를 판단할 유일한 단서라, 필터를
 *  꺼도 남아 있어야 한다. 화면은 이 값을 문구(「읽음」)·형태(체크 표시)·접근성 상태로 함께 낸다.
 */
public data class FeedListingUiModel(
    val id: String,
    val title: String,
    val category: FeedListingCategory,
    val categoryLabel: String,
    val sourceLabel: String,
    val suitability: FeedSuitabilityState,
    val deadlineLabel: String,
    val isDeadlineUrgent: Boolean,
    val collectedAtLabel: String,
    val isNew: Boolean,
    val isRead: Boolean,
    val isBookmarked: Boolean,
) {
    init {
        requireNonBlank("id", id)
        requireNonBlank("title", title)
        requireNonBlank("categoryLabel", categoryLabel)
        requireNonBlank("sourceLabel", sourceLabel)
        requireNonBlank("deadlineLabel", deadlineLabel)
        requireNonBlank("collectedAtLabel", collectedAtLabel)
    }
}

/**
 * 목록이 빈 **사유** — 사유마다 사용자가 할 수 있는 일이 다르다.
 *
 * 한 문장으로 뭉뚱그리면 온보딩을 막 마쳐 게시판이 0개인 사용자에게 「검색어나 필터를 바꿔 보세요」라고
 * 하게 된다. 바꿀 검색어도 필터도 없고, 정작 해야 할 게시판 등록으로 가는 길도 없는 막다른 화면이다.
 *
 * ### 여러 사유가 겹칠 때의 우선순위
 *
 * [OfflineSnapshot] > [NoBoards] > [MissingBoards] > [Search] > [Filter] >
 * [NotCollected] 중 하나만 고른다(사유 판정은 `FeedViewState.toEmptyReason`). 기준은 「그 조건을
 * 되돌리면 결과가 달라지는가」다.
 *
 * - **오프라인이 가장 앞이다.** 보고 있는 것이 저장해 둔 사본이라 「아직 수집 전」·「게시판 0개」처럼
 *   서버 상태를 단정할 근거가 없다. 게다가 조건을 되돌리는 행동은 곧 재조회라, 오프라인에서 권하면
 *   실패 화면으로 튄다 — 되돌릴 것을 권하지 않는 사유가 따로 있어야 한다.
 * - **게시판 0개가 그다음이다.** 모으는 곳이 없으면 검색어·필터를 어떻게 바꿔도 나올 공고가 없다.
 * - **사라진 게시판은 검색어보다도 앞이다([MissingBoards]).** 나머지 조건은 사용자가 화면에서 볼 수
 *   있다 — 검색어는 입력칸에 그대로 있고, 카테고리는 칩이 켜져 있고, 시트 조건은 배지가 개수를 센다.
 *   그런데 지워진 게시판을 가리키는 조건만은 **어디에도 보이지 않는다**. 게시판 목록에서 사라졌으니
 *   시트를 열어 하나씩 훑어도 없고(#155 가 시트 안에 태그를 붙이기 전까지는 끌 수조차 없었다), 배지의
 *   숫자 하나에만 섞여 있다. 화면이 한 번에 말할 수 있는 사유가 하나뿐이라면, **혼자서는 알아낼 수 없는
 *   것**에 써야 한다. 나머지는 사용자가 언제든 스스로 벗겨 볼 수 있는 겹이다.
 * - 게다가 이 조건은 사용자가 **건 적이 없다** — 걸어 둔 뒤에 게시판이 지워져 그렇게 된 것이다. 그 상태를
 *   [Filter] 로 뭉뚱그려 「걸어 둔 조건을 풀어 보세요」라고 하면, 멀쩡한 조건을 지우게 만든다.
 * - **검색어가 필터보다 앞이다.** 셋 다 근거다 — ① 검색칸은 화면 위에 그대로 보여 사용자가 무엇이
 *   걸렸는지 이미 알지만 필터는 시트 안에 접혀 있다, ② 검색어는 문구에 그대로 실어(「'백엔드' 검색
 *   결과가 없어요」) 구체적으로 말할 수 있다, ③ 검색어는 한 글자로 걸리고 필터는 시트를 열어 「적용」
 *   까지 눌러야 하므로 마지막에 바꾼 조건일 확률이 높다. 검색어를 지운 뒤에도 비어 있으면 그때
 *   [Filter] 가 나와 조건을 한 겹씩 벗겨 준다.
 */
public sealed interface FeedEmptyReason {
    /** 등록된 게시판이 하나도 없다 — 공고를 모을 곳 자체가 없다(기능 스펙 F2-1). */
    public data object NoBoards : FeedEmptyReason

    /**
     * 검색어로 걸러 남은 것이 없다.
     *
     * @property query 결과를 만든 그 검색어. 지금 입력칸의 글자가 아니라 조회에 실린 값이다 — 입력
     *  직후 300ms 동안은 둘이 다르고, 화면은 목록을 만든 조건을 말해야 한다.
     */
    public data class Search(
        val query: String,
    ) : FeedEmptyReason {
        init {
            requireNonBlank("query", query)
        }
    }

    /** 필터 시트 조건이나 카테고리 칩이 걸려 남은 것이 없다. */
    public data object Filter : FeedEmptyReason

    /**
     * 조건이 가리키는 게시판이 등록 목록에 없다 — 걸어 둔 뒤에 지워진 게시판이다(이슈 #206).
     *
     * **목록을 받아 본 뒤에만 이 사유가 된다**(`FeedViewState.hasDeletedBoardFilter`). 게시판 조회는 피드와
     * 별개로 실패하는데, 못 받은 목록을 근거로 「지워졌어요」라고 하면 잠깐 연결이 끊긴 사용자에게 없는
     * 사실을 알리게 된다. 못 받았으면 아래 조건 사유로 내려간다.
     *
     * 행동은 **그 조건을 바로 빼고 다시 조회하는 것**이다([FeedUiEvent.MissingBoardsCleared]) — 시트를
     * 열어 주는 것이 아니다. 시트 안에 손잡이를 두는 것까지가 #155 였고, 그래서 열어 보기 전에는 원인을
     * 알 수 없다는 것이 이 사유가 생긴 이유다.
     *
     * @property count 목록에 없는 게시판 id 의 수. 이름은 알 길이 없다 — 조건이 들고 있는 것은 id 뿐이고
     *  그 게시판은 이미 목록에서 사라졌다.
     * @property isOnlyCondition 이것을 빼고 나면 조회를 좁히는 것이 하나도 남지 않는가. 거짓이면 검색어나
     *  다른 필터가 남아 **빼도 여전히 0개일 수 있다** — 문구가 「빼면 보여요」라고 약속하지 않게 가른다.
     */
    public data class MissingBoards(
        val count: Int,
        val isOnlyCondition: Boolean,
    ) : FeedEmptyReason {
        init {
            require(count > 0) { "count must be positive" }
        }
    }

    /**
     * 게시판은 있고 조건도 없는데 아직 모인 공고가 없다 — 첫 수집을 기다리는 중이다.
     *
     * @property collectNotice 언제쯤 들어오는지 알려 주는 수집 주기 한 줄(「등록한 게시판을 1일 1회
     *  확인하고 있어요」). 수집이 도는 게시판이 하나도 없어 그런 말을 할 근거가 없으면 null 이다.
     */
    public data class NotCollected(
        val collectNotice: String?,
    ) : FeedEmptyReason {
        init {
            require(collectNotice == null || collectNotice.isNotBlank()) {
                "collectNotice must be null or non-blank"
            }
        }
    }

    /**
     * 저장해 둔 오프라인 스냅샷(#86)을 보는 중인데 그 목록이 비었다.
     *
     * 스냅샷이 비었다는 사실과 오프라인이라는 사실을 섞지 않는다 — 오프라인이라는 것은 목록 위 배너가
     * 이미 말하고 있고, 여기서는 「저장해 둔 목록에 없다」는 것만 말한다.
     */
    public data object OfflineSnapshot : FeedEmptyReason
}

/**
 * 목록 끝에서 이어 읽기가 어디까지 왔는가 — 자동으로 굴러가는지, 사용자 손이 필요한지를 가른다.
 *
 * 자동 페이징은 [Ready] 일 때만 돈다. 나머지는 **자동으로는 더 가지 않는 자리**라, 화면이 목록 끝에
 * 무슨 일이 있었는지 밝힌다 — 조용히 멈추면 목록이 끝난 것처럼 보인다.
 */
public enum class FeedLoadMoreState {
    /** 자동 페이징이 살아 있다. 바닥에 닿으면 다음 페이지를 읽는다. */
    Ready,

    /** 다음 페이지를 읽는 중. */
    Loading,

    /** 다음 페이지가 실패했다 — 스크롤만으로 재시도가 돌면 무한 재시도가 되므로 「다시 시도」로만 이어 간다. */
    Failed,
}

/** Mutually exclusive loading states for the listing portion of the feed. */
public sealed interface FeedContentState {
    public data object Loading : FeedContentState

    public data class Empty(
        val reason: FeedEmptyReason,
    ) : FeedContentState

    public data class Loaded(
        val listings: List<FeedListingUiModel>,
    ) : FeedContentState {
        init {
            require(listings.isNotEmpty()) {
                "Use FeedContentState.Empty when there are no listings"
            }
            require(listings.map(FeedListingUiModel::id).distinct().size == listings.size) {
                "listing ids must be unique"
            }
        }
    }
}

/**
 * Complete, display-ready state for [FeedContent].
 *
 * [activeFilterCount] is the number of filter-sheet conditions (board, deadline, score, unread) that
 * differ from their defaults; the category chip row is not counted because it is visible on its own.
 *
 * [offlineNotice] is the localized banner shown while the feed displays a stored offline snapshot
 * ("오프라인 · 9월 3일 14:20 기준 목록"); `null` hides the banner.
 *
 * [isProfileNoticeVisible] 는 프로필이 비어 점수를 못 내는 항목이 목록에 있을 때만 참이다 — 목록 위에
 * 안내를 한 번 얹고, 카드마다 같은 말을 되풀이하지 않는다.
 */
public data class FeedUiState(
    val userName: String,
    val newListingCount: Int,
    val searchQuery: String,
    val filters: List<FeedFilterUiModel>,
    val selectedFilter: FeedListingCategory,
    val selectedSort: FeedSortUiModel,
    val totalListingCount: Int,
    val content: FeedContentState,
    val activeFilterCount: Int = 0,
    val offlineNotice: String? = null,
    val isProfileNoticeVisible: Boolean = false,
) {
    init {
        requireNonBlank("userName", userName)
        require(newListingCount >= 0) { "newListingCount must not be negative" }
        require(totalListingCount >= 0) { "totalListingCount must not be negative" }
        require(activeFilterCount >= 0) { "activeFilterCount must not be negative" }
        require(offlineNotice == null || offlineNotice.isNotBlank()) { "offlineNotice must be null or non-blank" }
        require(filters.map(FeedFilterUiModel::category).distinct().size == filters.size) {
            "filter categories must be unique"
        }
        require(filters.any { it.category == selectedFilter }) {
            "selectedFilter must be present in filters"
        }
    }
}

/** User intents emitted by the stateless feed UI. */
public sealed interface FeedUiEvent {
    public data class SearchQueryChanged(
        val query: String,
    ) : FeedUiEvent

    public data class FilterSelected(
        val category: FeedListingCategory,
    ) : FeedUiEvent

    /** The filter button in the header was pressed; the host opens the filter sheet. */
    public data object FilterRequested : FeedUiEvent

    /** 빈 목록의 「필터 초기화」 — 시트 조건과 카테고리 칩을 함께 되돌린다. 검색어·정렬은 건드리지 않는다. */
    public data object FilterResetSelected : FeedUiEvent

    /** 빈 목록의 「게시판 등록하기」 — 게시판이 0개라 모을 것이 없는 사용자의 유일한 길이다. */
    public data object BoardRegisterSelected : FeedUiEvent

    /**
     * 빈 목록의 「사라진 게시판 조건 빼기」 — 지워진 게시판 id 만 조건에서 털고 다시 조회한다
     * ([FeedEmptyReason.MissingBoards]).
     *
     * 시트를 여는 [FilterRequested] 와 갈라 두는 이유 — 시트를 열어 주면 사용자가 태그를 찾아 누르고
     * 「적용」까지 눌러야 하고, 그때까지 **왜 비었는지는 여전히 시트 안에만 있다**. 여기서 하는 일은
     * 시트의 `FeedFilterEvent.MissingBoardsCleared` 와 같은 규칙(`Set<Long>.missingFrom`)을 쓰되,
     * 초안이 아니라 조회 조건을 바로 고친다.
     *
     * 「필터 초기화」([FilterResetSelected])로 대신하지 않는 이유 — 그것은 멀쩡한 조건까지 전부 푼다.
     * 여기서 뺄 근거가 있는 것은 지워진 게시판 하나뿐이다.
     */
    public data object MissingBoardsCleared : FeedUiEvent

    /**
     * 목록 끝의 「다시 시도」 — 실패해 멈춰 선 이어 읽기([FeedLoadMoreState.Failed])를 사용자가 손으로 잇는다.
     *
     * 자동 페이징(`FeedContent` 의 `onLoadMore`)과 달리 **사용자 의도**라, 자동으로는 가지 않는 자리에서도
     * 통한다. 둘을 한 통로로 합치지 않는 이유가 그것이다 — 자동 트리거까지 여기로 흘리면 실패한 요청이
     * 스크롤 한 번에 되풀이된다.
     */
    public data object LoadMoreSelected : FeedUiEvent

    public data object SortMenuRequested : FeedUiEvent

    public data class ListingSelected(
        val listingId: String,
    ) : FeedUiEvent

    public data class BookmarkToggled(
        val listingId: String,
    ) : FeedUiEvent

    public data object NotificationsSelected : FeedUiEvent

    /** 프로필 입력 안내를 눌렀다 — 앱 셸이 마이 탭으로 보낸다. */
    public data object CompleteProfileSelected : FeedUiEvent
}

private fun requireNonBlank(
    fieldName: String,
    value: String,
) {
    require(value.isNotBlank()) {
        "$fieldName must not be blank"
    }
}
