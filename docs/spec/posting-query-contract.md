# 공고 조회의 검색어·마감일 파라미터 (F2-3 · API_SPEC §5)

`GET /postings` 가 검색어와 마감일을 어떻게 받는지, 클라이언트가 조회 조건을 어떻게 옮겨 싣는지 적는다. 요구를 정한 것은 이슈 [#285](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/285), 클라이언트 반영은 [#159](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/159), 서버 쪽은 [BE #28](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/28) · [BE #56](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/56) 이다.

이 문서는 처음에 서버에 보내는 제안이었다. 서버가 그 제안대로 구현해 배포했으므로 지금은 **확정된 계약**을 적는다. 정본은 서버 코드(BE `PostingController.list` 와 `PostingQueryService.list` · `appendDueConditions`)이고, 아래 뜻은 그 코드를 읽어 옮긴 것이다.

## 확인한 범위

| 무엇 | 어떻게 확인했나 |
| --- | --- |
| 파라미터 이름·형식, 검색 대상 필드, 경계 포함 여부, 기본값, 시간대 | 서버 코드를 읽었다 |
| `q`·`dueFrom`·`dueTo` 를 실은 요청이 200 으로 온다 | 실서버 실측(2026-12-11) |
| 날짜 형식이 틀리면 400 `INVALID_INPUT`(`field` 가 그 파라미터 이름), 잘못된 `sort` 도 400 `INVALID_INPUT` | 실서버 실측(2026-12-11) |
| 필터가 실제 공고를 뜻대로 걸러 주는가 | **실서버로는 재지 못했다.** 테스트 계정에 공고가 없어 어느 조건이든 빈 목록이 온다. 서버 코드로만 확인했다 |

## 파라미터

| 이름 | 형식 | 예 | 뜻 |
| --- | --- | --- | --- |
| `q` | string | `q=인턴` | 검색어. 서버가 앞뒤 공백을 지우고, 비어 있으면 조건을 걸지 않는다 |
| `dueFrom` | date | `dueFrom=2026-09-06` | 마감일 하한. **그날을 포함한다**(`due_date >= dueFrom`) |
| `dueTo` | date | `dueTo=2026-09-13` | 마감일 상한. **그날을 포함한다**(`due_date <= dueTo`) |
| `includeNoDueDate` | boolean | `includeNoDueDate=false` | 마감일이 없는 공고를 결과에 넣는가. 생략하면 **true** |
| `includeExpired` | boolean | `includeExpired=true` | 오늘 이전에 마감한 공고를 결과에 넣는가. 생략하면 **false**. 범위가 실리면 보지 않는다(아래) |

날짜 형식은 ISO `yyyy-MM-dd` 다. 응답의 `dueDate` 와 같은 눈금이다. 형식이 틀리면 400 `INVALID_INPUT` 이 온다.

`dueFrom` 과 `dueTo` 는 **한쪽만 와도 된다.** 서버는 두 값의 순서를 검사하지 않는다. 뒤집힌 범위는 오류가 아니라 빈 목록이 되므로, 뒤집힌 값을 만들지 않는 것은 클라이언트 몫이다(`FeedDeadlineFilter.Range` 와 `PostingQuery` 가 생성 시점에 막는다).

`dueAfter`·`dueBefore` 는 `dueFrom`·`dueTo` 의 옛 이름(v0.2)이고 서버가 별칭으로 남겨 뒀다. 뜻은 같고(양 끝 포함), 새 이름과 함께 오면 새 이름이 이긴다. 클라이언트는 새 이름만 쓴다.

같은 엔드포인트가 받는 `bookmarkedOnly`(북마크한 공고만, 기본 false)는 피드 홈이 쓰지 않는다.

### 검색 대상은 제목과 파싱 키워드

`q` 는 **공고 제목**과 **파싱 키워드(`parsed.keywords`)** 를 대소문자 무시 부분 문자열로 뒤진다(`ILIKE '%q%'`). 형태소 분석이나 전문 검색 인덱스가 아니라서 「데이터」로 「빅데이터」가 걸린다. `%`·`_`·`\` 는 서버가 이스케이프해 글자 그대로 찾는다. 원문 본문(`rawContent`)은 뒤지지 않는다.

검색 입력창의 안내 문구(`feed_search_placeholder` = 공고 제목·키워드 검색)가 약속한 범위와 같다. 원문을 뺀 이유는 둘이다. 화면이 약속한 범위가 제목과 키워드까지이고, 원문은 수집한 본문 전체라 「지원」 같은 흔한 말 하나로 거의 모든 공고가 걸려 결과가 무너진다.

### 마감일 조건이 겹칠 때

서버의 판정 순서는 이렇다.

1. `dueFrom`·`dueTo` 가 **하나라도 오면 그 범위만 본다.** 「오늘 이전 마감 숨김」을 얹지 않고 `includeExpired` 도 보지 않는다. 날짜를 직접 고른 조회에 오늘 기준 숨김을 얹으면 지난 범위를 고른 결과가 언제나 빈 목록이 되기 때문이다.
2. 범위가 없으면 오늘 이전 마감을 숨긴다. `includeExpired=true` 로 끈다. 이때의 「오늘」은 서버가 **`Asia/Seoul`** 로 판정한다.
3. 마감일이 없는 공고는 위 날짜 조건과 따로 `includeNoDueDate` 로만 가른다. 날짜 비교는 마감일이 null 인 행을 조용히 빼므로, 이 값이 true 일 때 서버가 `due_date is null or (날짜 조건)` 으로 묶는다.

정렬이 `due_asc` 면 서버가 마감일 있는 공고만 돌려준다(`includeNoDueDate` 와 무관). `score_desc` 면 점수가 산출된 공고만 돌려준다. 정렬 축과 커서가 어긋나지 않게 하려는 서버 쪽 규칙이다.

## 클라이언트가 싣는 값

조회 조건은 `FeedQuery` 한 값에 모여 있고 `FeedQuery.toPostingQuery` 가 전부 서버 쿼리로 옮긴다. 마감일 프리셋은 절대 날짜로 풀어 싣는다.

| 프리셋 | 화면 문구 | `dueFrom` | `dueTo` | `includeNoDueDate` | `includeExpired` |
| --- | --- | --- | --- | --- | --- |
| `All` | 전체 | 오늘 | | true(생략) | |
| `WithinWeek` | 7일 이내 | 오늘 | 오늘+7 | false | |
| `WithinMonth` | 30일 이내 | 오늘 | 오늘+30 | false | |
| `IncludeExpired` | 마감 지난 공고 포함 | | | true(생략) | true |
| `Range` | 직접 지정 | 시작일(골랐으면) | 종료일(골랐으면) | false | |

서버 기본값과 같은 값은 싣지 않는다(`PostingRepositoryImpl`). 검색어는 앞뒤 공백을 지운 값이고, 비어 있으면 `q` 를 싣지 않는다.

### 「오늘」은 클라이언트가 정한다

프리셋의 날짜 계산은 클라이언트가 한다. 오늘을 기기 시계(`FeedClockModule` 의 `Clock`)에서 읽어 `dueFrom`·`dueTo` 를 절대 날짜로 만들어 보내고, 서버는 받은 범위만 적용한다. 카드의 D-day 와 「7일 이내」가 같은 시계로 재어진다.

그래서 기본 조회(`All`)도 `includeExpired` 에 기대지 않고 `dueFrom`=오늘을 싣는다. 서버가 자기 시계로 「오늘」을 판정하는 자리는 범위 없는 조회 하나뿐이고, 피드 홈에서 그 경로를 타는 것은 「마감 지난 공고 포함」(숨김을 끄므로 오늘이 쓰이지 않는다)과 「오늘 신규 공고」 개수 조회(`CountTodayNewPostingsUseCase`, 조건 없는 기본 쿼리)다.

## 서버 필터가 대체한 범위와 오프라인에 남은 범위

| 코드 | #159 에서 |
| --- | --- |
| `GetFeedPageUseCase` 가 받은 페이지를 다시 거르던 것 | 지웠다. 서버가 준 페이지를 그대로 넘긴다 |
| `FeedViewModel.fetchUntilNonEmpty`(빈 페이지 5장 추적)·`MAX_EMPTY_PAGE_FOLLOW_UPS` | 지웠다. 한 번의 조회는 요청 한 번이다 |
| `FeedLoadMoreState.Paused` 와 「더 찾아보기」 | 지웠다 |
| `FeedEmptyReason.MoreAvailable`(「여기까지는 찾지 못했어요」) | 지웠다 |
| `FeedQuery.filterClientSide` | `FeedQuery.filterOffline` 으로 이름을 바꿔 남겼다. 부르는 곳은 `FeedViewModel.showOfflineSnapshot` 하나다 |

### `MoreAvailable` 을 지운 이유

이 사유는 「목록은 비었는데 커서가 남았다」일 때만 나왔다. 서버는 다음 페이지에 실을 항목이 있을 때만 커서를 주므로(요청한 개수보다 한 건 더 읽어 넘칠 때만 `nextCursor` 를 만든다) 서버가 조건을 거르는 지금은 온라인에서 그 상태가 생기지 않는다. 오프라인 스냅샷에는 커서가 아예 없어서(`showOfflineSnapshot` 이 `nextCursor` 를 비운다) 오프라인에서도 생기지 않고, 오프라인의 빈 목록은 `OfflineSnapshot` 사유가 먼저 받는다. 어느 경로로도 닿지 않는 사유라 남기지 않았다.

서버가 계약을 어겨 빈 페이지에 커서를 실어 보내는 경우는 따로 막는다. `FeedViewModel` 이 목록을 늘리지 못한 페이지의 커서를 버려 끝으로 본다(`cursorIfGained`). 겹쳐 온 중복만 실린 페이지도 같다. 자동 이어 읽기가 같은 요청을 끝없이 되풀이하지 않게 하려는 것이다.

### 오프라인 스냅샷

오프라인 스냅샷(`FeedSnapshot`)은 기본 조건 첫 페이지 한 장의 사본이다(최대 20건, `FeedSnapshot.MAX_POSTINGS`). 서버에 못 닿는 상태에서는 걸려 있는 조건을 적용할 곳이 클라이언트뿐이라, `filterOffline` 이 마감일과 검색어를 스냅샷에 건다.

- **마감일**은 서버와 같은 판정이다. 판정에 필요한 값(`dueDate`)이 목록 항목에 있고, 프리셋을 날짜로 푸는 규칙(`toDueCondition`)을 서버 쿼리와 오프라인 판정이 함께 쓴다.
- **검색**은 서버와 같지 않다. 목록 항목(`Posting`)에 키워드가 없어 제목만 본다. 오프라인 결과는 서버 결과의 부분집합이다. 키워드로만 걸리는 공고가 빠질 수는 있어도 안 걸릴 공고가 끼지는 않는다.
- 유형·게시판·적합도·읽음은 스냅샷에 걸지 않는다. 서버가 판단하는 몫이고, 클라이언트가 흉내 내면 온라인과 어긋나는 두 번째 정본이 생긴다.

제안 단계의 이 문서는 오프라인에서 검색을 잠그자고 했다. 그렇게 하지 않았다. 오프라인에서 검색어를 바꾸는 것은 스냅샷을 거르는 조작이 아니라 **재조회 시도**다(`edge-states.md` 「오프라인에서 무엇이 되고 무엇이 막히나」). 성공하면 온라인 목록으로 돌아오는 길이라 잠그면 그 길이 하나 줄어든다. 재조회가 실패해 다시 스냅샷을 볼 때 제목만으로 거른 결과는 부분집합이라 틀린 공고를 보여 주지 않는다.

## 코드 지도

| 무엇 | 어디 |
| --- | --- |
| 서버 쿼리 값 | `core/model/.../posting/Posting.kt` 의 `PostingQuery` |
| Retrofit 파라미터 | `core/network/.../service/PostingApiService.kt` 의 `getPostings` |
| 요청 조립(기본값 생략·날짜 형식) | `core/data/.../repoimpl/posting/PostingRepositoryImpl.kt` |
| 조회 조건에서 서버 쿼리로, 프리셋을 날짜로 | `feature/feed/domain/.../model/FeedQuery.kt` 의 `toPostingQuery` · `toDueCondition` |
| 오프라인 스냅샷 필터 | 같은 파일의 `filterOffline`, 부르는 곳은 `FeedViewModel.showOfflineSnapshot` |
| 마감일 프리셋 | 같은 파일의 `FeedDeadlineFilter` |
| 목록을 늘리지 못한 페이지를 끝으로 보기 | `feature/feed/presentation/.../feed/FeedViewModel.kt` 의 `cursorIfGained` |
| 「오늘」의 시계 | `feature/feed/data/.../di/FeedClockModule.kt` |
| 응답 날짜 형식 | `core/data/.../mapper/WireTime.kt` |
