# 실서버 QA 라운드 2026-12-11

[`server-round-script.md`](server-round-script.md) 의 첫 바퀴다. 본체는
[#265](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/265).

이 라운드는 **끝까지 돌지 못했다.** 앱이 무는 요청을 앱이 보내는 모양 그대로 실서버에 보내 응답을 대조하는 것은
11개 절 전부 했다. 앱 화면은 두 번에 나눠 봤다. 처음에는 에뮬레이터의 구글 로그인이 계정 로그인 화면에서
멈춰 로그인 화면까지만 봤고, 같은 날 디버그 앱에 실서버 세션을 넣어 로그인된 상태를 만든 뒤 피드부터 원문
보기까지와 마이 탭, 오프라인 스냅샷을 봤다(아래 「로그인된 상태를 만든 방법」). 그 뒤 테스트 계정을 지우고 새
계정으로 다시 시작해 온보딩 네 단계와 게시판 등록을 봤다. 마지막으로 에뮬레이터에 구글 계정을 로그인해 두고
로그인 버튼에서 피드까지 가는 흐름을 봤다.

## 1. 환경

| 무엇 | 값 |
| --- | --- |
| 커밋 | `8a2c8f96e41607774ff0105147b6fdce4bce9257` |
| `versionName` | `1.0+8a2c8f9` (`-dirty` 없음) |
| `BASE_URL` | `https://52-78-77-205.sslip.io/api/v1/` (debug, `BASE_URL_DEV`) |
| 기기 | 에뮬레이터, API 36, 1080x2400 @420dpi, override 없음, 실효 411x914dp (`standard`) |
| 서버 | 2026-12-10 배포분([BE #69](https://github.com/Team-CareerCompass/CareerCompass-BE/pull/69)). 담당 조영탁 |
| 무대 | 서버 쪽에 따로 세워 달라고 한 무대는 없다. 계정 하나로 직접 만들 수 있는 상태만 돌았다 |
| 계약 | [`API_SPEC v0.3`](https://github.com/Team-CareerCompass/CareerCompass-BE/blob/main/docs/API_SPEC_v0.1.md) |

계약 대조는 앱의 요청 DTO(`core/network/.../dto/`)와 같은 본문을 HTTP 로 직접 보내고, 응답을 앱의 응답 DTO 가
요구하는 필수 필드·타입과 맞춰 보는 방식으로 했다. 계정은 테스트 계정 하나를 썼다.

## 2. 결과 요약

판정의 「계약」 열은 요청과 응답이 앱의 DTO 와 맞는가이고, 「화면」 열은 대본의 「보여야 하는 것」을 눈으로
봤는가다.

| 절 | 계약 | 화면 | 메모 |
| --- | --- | --- | --- |
| 1. 로그인 | 통과 | 통과(온보딩을 마친 계정) | `POST auth/social/google` 201. 응답 네 필드가 앱 DTO 와 맞는다. 첫 화면의 문구 다섯 개는 대본과 같다. 「Google 계정으로 로그인」을 누르면 계정 선택 창이 뜨고, 계속하면 201 뒤 피드로 간다. 재실행해도 세션이 남는다. 로그인 직후 인사말에 이름이 없던 것은 [#517](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/517) 로 고쳤다 |
| 2. Step 1 기본 정보 | 통과 | 통과 | `GET`·`PATCH users/me` 200. 학점 5.0 은 서버도 400 `INVALID_INPUT`(field `gpa`)으로 막는다 |
| 3. Step 2 직무·관심 분야 | 통과 | 통과 | `PUT job-interests`·`PUT tags` 200. 고른 순서가 `priority` 1·2·3 그대로 돌아온다. 직무 4개와 태그 6개는 422 `LIMIT_EXCEEDED`, 모르는 직무 코드는 400 |
| 4. Step 3 경험 | 통과 | 통과 | 다섯 유형 생성 201, 수정·삭제·유형 필터 200. 유형별 `data` 가 보낸 그대로 돌아온다 |
| 5. Step 4 과거 지원서 | 통과 | 통과 | TXT 업로드 201. **분류 결과가 업로드 응답에 실려 온다**(항목 3개). 분류 변경 200. 앱이 안 읽는 필드 셋([#502](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/502)) |
| 6. 게시판 등록 | 통과 | 통과 | 감지 0.5~0.9초, 미리보기 5건과 날짜가 온다. 등록 201(4.5초), 같은 주소 재등록은 409 `DUPLICATE_BOARD` |
| 7. 수집 대기 | 통과 | 실패([#510](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/510)) | 등록 직후 한 번 수집이 돌아 30초 안에 공고가 쌓였다. `lastCollectedAt` 이 채워진다. 켜고 끄기와 재시도 200 |
| 8. 피드 | 통과 | 통과 | 정렬 셋, 유형·게시판·점수·읽지 않음·마감 범위·검색어, 이어 읽기 모두 200 이고 값이 실제로 갈린다. 등급 어휘가 다르다([#500](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/500)) |
| 9. 공고 상세 | 통과 | 통과(초안 시작 제외) | 상세·읽음·북마크·초안 시작 200/201. 없는 공고는 404 `POSTING_NOT_FOUND`. 앱이 안 읽는 필드([#501](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/501)·[#504](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/504)) |
| 10. 적합도 | 통과 | 통과 | 분석이 끝난 공고에 점수·네 축·강점·약점이 온다. 가중치 40·30·20·10. 분석 전 공고는 `suitability` 가 null |
| 11. 원문 보기 | 통과 | 통과 | `rawContent` 와 `url` 이 온다 |

화면으로 본 것은 이렇다. 피드부터 오프라인까지는 온보딩을 마친 테스트 계정으로, 온보딩과 게시판 등록은 그
계정을 지우고 다시 로그인한 새 계정으로 봤다.

- 피드. 인사말과 「오늘 신규 공고 3건」, 카드 세 장(유형 칩, 게시판 이름, 적합도 50·33·52, D-35·마감 미정·D-2,
  「오늘 수집」)이 실서버 값으로 뜬다. 소수점 여섯 자리 시각이 「오늘 수집」과 상세의 「수집 32분 전」으로 읽힌다.
- 정렬. 「적합도 높은순」은 52·50·33 순서, 「마감 임박순」은 D-2·D-35 두 장만 남는다(마감 없는 공고는 빠진다).
- 필터. 유형 칩 「장학금」은 1개, 「마감일 7일 이내」는 D-2 한 장, 거기에 「읽지 않은 공고만 보기」를 더하면
  0개와 「필터에 맞는 공고가 없어요」가 뜬다. 방금 읽은 공고라 0개가 맞다. 시트의 출처 게시판에 등록한 게시판이 나온다.
- 검색. 영문 검색어로 제목에 그 말이 있는 한 장만 남는다. 한글 검색어는 에뮬레이터에 글자를 넣지 못해 못 봤다.
- 상세. 유형·게시판·제목·「수집 32분 전 · 마감 2026.12.13 (마감 임박)」, 점수 52와 등급 「보통」, 네 축의 이름·
  가중치·점수·충족 여부, 강점과 약점, 핵심 키워드, 지원 자격의 학년 줄이 뜬다. 전공 줄은 없다([#504](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/504)).
- 원문 보기. 제목, 「QA 게시판 · 2026.12.11 수집」, 본문, 「원본 링크 열기」가 뜬다.
- 마이. 이름·학교·학과·졸업 연도, 경험 카드 4, 과거 자소서 1, 프로필 완성도 100% 가 서버 값과 같다.
- 온보딩 Step 1. 「STEP 1 / 4」와 다섯 칸이 뜬다. 학교 시트에서 학교를 고르고, 학점 5.0 은 칸 아래 「0.0 ~ 4.5
  사이로 입력해 주세요」로 막힌다. 값을 고치면 「다음」으로 넘어간다.
- 온보딩 Step 2. 직무 15개가 뜨고 넷째를 누르면 「선택 3 / 3」에서 더 늘지 않는다. 태그 둘을 넣으면 칩으로 붙는다.
- 온보딩 Step 3. 유형 칩 다섯 개와 「경험 추가하기」가 뜨고, 자격증 하나를 넣으면 목록에 「기간 미입력 · 자격증」
  으로 붙는다.
- 온보딩 Step 4. 파일 선택기로 TXT 를 올리면 이름을 묻는 시트가 뜨고, 업로드 뒤 「업로드한 지원서 (1/10)」 아래
  「분류 완료 · 2개 항목」이 뜬다. 「완료」를 누르면 「프로필 완성!」 화면과 「공고 보러 가기」·「게시판 먼저
  등록하기」가 뜬다.
- 게시판 등록. 주소를 넣고 「구조 분석하기」를 누르면 「감지 성공 · 최근 게시글 5개」와 제목·날짜 미리보기가
  뜬다. 이름과 유형을 넣고 등록하면 피드가 「아직 모인 공고가 없어요」로 뜬다.
- 수집 대기. 서버가 30초쯤 뒤 공고 3건을 줬지만 피드를 당겨도 「0개 공고」 그대로였다. 앱을 다시 켜야 3건이
  뜬다([#510](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/510)).
- 초안 작성. 상세의 「지원서 초안 작성하기」가 지원서 작성 화면을 연다. 공고에 문항이 없어 「공고에서 항목을
  찾지 못했어요」와 「항목 추가」, 문체 선택, 「초안 작성 시작」이 뜬다. 초안 생성은 돌리지 않았다.
- 계정 삭제. `DELETE users/me` 가 200 이고 그 뒤 옛 토큰은 401 `AUTH_INVALID`, 같은 구글 계정으로 다시 로그인하면
  `isNewUser` 가 true 인 새 계정으로 시작한다. 앱에는 아직 삭제 경로가 없어 요청으로만 봤다([#399](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/399)).
- 오프라인. 비행기 모드에서 앱을 다시 켜면 「연결할 수 없어요」와 「다시 시도」·「오프라인 모드로 보기」가 뜨고,
  오프라인 모드는 「오프라인 · 12월 11일 17:21 기준 목록」 아래 마지막으로 본 세 장을 보여 준다. 연결을 되살려
  앱을 다시 켜면 실서버 목록으로 돌아온다.

끊김 경로는 요청으로 볼 수 있는 것만 봤다. `POST auth/refresh` 200 으로 새 토큰 쌍과 `expiresIn` 이 오고,
위조 토큰은 401 `AUTH_INVALID`, 토큰 없음은 401 `AUTH_REQUIRED` 다. 재사용과 logout 범위는
[`../spec/canon.md`](../spec/canon.md) 의 #79 판정 절에 같은 날 실측이 있다.

에러 코드 14종 중 이번에 실제로 받은 것은 여섯이다. `INVALID_INPUT`, `AUTH_REQUIRED`, `AUTH_INVALID`,
`POSTING_NOT_FOUND`, `DUPLICATE_BOARD`, `LIMIT_EXCEEDED`. 여섯 모두 [`../spec/error-copy.md`](../spec/error-copy.md)
의 상태 코드와 같았다. `RESOURCE_NOT_FOUND` 는 같은 날 #359 확인 때 받았다. 나머지 일곱은 유발하지 못했다.

## 3. 계약 드리프트

한 줄이 한 필드다. 앱이 깨지는 줄은 없다. 전부 서버가 더 주는 것을 앱이 안 읽거나, 어휘가 다른 자리다.

| 엔드포인트 | 필드 | 앱이 기대한 것 | 실제로 온 것 | 증상 | 판정 | 이슈 |
| --- | --- | --- | --- | --- | --- | --- |
| `GET postings` | `postings[].scoreLabel` | `very_suitable`·`suitable`·`neutral`·`low`(`SuitabilityLabel`) | `"normal"`(점수 50·52) | 모르는 값으로 접고 점수에서 다시 계산한다. 화면은 같다 | 계약 미정 | [#500](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/500) / [BE #71](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/71) |
| `GET postings/{id}` | `suitability.label` | 위와 같음 | `"normal"` | 위와 같음 | 계약 미정 | 위와 같음 |
| `GET postings` | `postings[].parseStatus` | 없음(`PostingDto`) | `"pending"`·`"done"` | 버려진다 | 앱 결함 | [#501](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/501) |
| `GET postings` | `postings[].scoreUnavailableReason` | 없음 | `"analyzing"` 또는 null | 버려진다. 앱이 사유를 추측한다 | 앱 결함 | [#501](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/501) |
| `GET postings/{id}` | `parseStatus`·`scoreUnavailableReason` | 없음(`PostingDetailDto`) | 위와 같은 값 | 위와 같음 | 앱 결함 | [#501](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/501) |
| `GET postings/{id}` | `score`·`scoreLabel` | 없음(상세는 `suitability` 로 읽는다) | 카드와 같은 값 | 버려진다. `suitability` 에 같은 값이 있어 잃는 것은 없다 | 계약대로(v0.3) | 없음 |
| `GET postings/{id}` | `canGenerateApplication` | 없음. 앱은 `type` 으로 판정한다(`supportsApplicationDraft`) | `true` | 버려진다. 서버와 앱의 판정이 갈릴 수 있다 | 앱 결함 | [#501](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/501) 에서 함께 본다 |
| `GET postings/{id}` | `parsed.qualifications.major` | 없음(`year`·`gpa` 뿐) | `"소방방재융합학과"` | 상세의 지원 자격에 전공이 안 나온다 | 앱 결함 | [#504](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/504) |
| `POST past-applications/upload` | `fileName` | 없음(`PastApplicationDto`) | `"qa.txt"` | 버려진다 | 앱 결함 | [#502](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/502) |
| `POST past-applications/upload` | `format` | 없음 | `"txt"` | 버려진다 | 앱 결함 | [#502](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/502) |
| `POST past-applications/upload` | `extractStatus` | 없음 | `"done"` | 버려진다. `failed` 를 가르지 못한다 | 앱 결함 | [#502](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/502) |
| `POST auth/social/google` | `user` | 없음(`SocialLoginDto` 는 토큰과 `isNewUser`·`expiresIn`) | `{id, email, name, onboardingDone}` | 버려진다. 앱은 `GET users/me` 로 다시 읽으므로 잃는 것은 없다 | 계약대로 | 없음 |

대본이 미리 적어 둔 네 자리는 이렇게 왔다.

- 날짜와 시각. `dueDate` 는 `2026-12-13`, `collectedAt` 과 `lastCollectedAt` 은 `2026-12-11T07:51:15.894163Z` 꼴이다.
  소수점 아래가 여섯 자리다. `WireTime.parseInstant` 는 `OffsetDateTime.parse` 라 이 꼴을 읽는다. 화면으로는
  읽고, 화면에서도 「오늘 수집」·「수집 32분 전」으로 보인다.
- 커서. 2건씩 끊어 읽으면 첫 쪽 [62, 61], 다음 쪽 [60, 59] 로 겹치지 않고 다음 커서도 달라진다. 끝에서는
  `nextCursor` 가 null 이다. 형식이 아닌 커서는 400 `INVALID_INPUT`(field `cursor`).
- 열거값. `type` 은 `recruit`·`scholarship`, 게시판 `status` 는 `active`, `detectStatus` 는 `success`,
  경험 유형 다섯은 앱 값 그대로다. 어긋난 것은 `scoreLabel` 하나다.
- 에러 코드. 위 2절에 적었다.

## 4. 확인하지 못한 것

| 무엇 | 왜 |
| --- | --- |
| 로그인 버튼에서 온보딩으로 가는 흐름 | 버튼으로 로그인한 계정이 온보딩을 마친 뒤라 피드로 갔다. 온보딩 전 계정의 화면은 세션을 넣어 들어가 봤다 |
| 내 게시판 화면의 재시도·삭제·수정 | 입구([#509](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/509))로 들어가 목록과 끄기·켜기를 봤다. 끄면 「일시중지」, 켜면 「수집 중」이 되고 `PATCH boards/{id}` 가 200 이다. 재시도는 수집이 실패한 게시판이 없어 못 봤고, 삭제와 수정은 누르지 않았다 |
| 온보딩 화면의 한글 입력, 직접 입력하기 | 에뮬레이터에 한글을 넣지 못해 영문 값으로 돌았다. 과거 지원서는 파일 업로드만 봤다 |
| 북마크가 화면에 반영되는가 | 상세에서 북마크를 눌렀지만 바뀐 상태를 화면 글자로 가려내지 못했다 |
| 한글 검색어 | 에뮬레이터에 한글을 입력하지 못했다 |
| 카카오 로그인 | 카카오 계정 로그인이 필요하다. 시도하지 않았다 |
| 실기기 | [#265](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/265) 는 실기기를 요구한다. 이번에는 에뮬레이터만 썼다 |
| 지문 등록(`POST auth/biometric/register`) | 기기에 지문이 없고 로그인 뒤 화면이다 |
| PDF·DOCX 업로드 | TXT 하나만 올렸다 |
| 감지 실패 4종, 응답이 늦는 감지 | 그런 게시판 주소를 고르지 않았다. 형식이 아닌 주소와 내부 주소가 400 으로 막히는 것만 봤다 |
| 게시판 20개 상한 | 계정에 게시판을 20개 만들지 않았다 |
| 주기가 다른 게시판을 섞은 안내 문구 | 게시판 하나만 등록했다 |
| 마감 배지 네 가지 중 「오늘 마감」·「마감」 | 수집된 공고의 마감일이 미래 둘과 없음뿐이었다 |
| 60점 이상·80점 이상 필터의 실효 | 최고 점수가 52점이라 `minScore=60` 은 빈 목록이었다. 빈 것이 맞는 답이지만 걸러진 것을 본 것은 아니다 |
| 검색어의 실효 | `q=장학` 에 걸리는 공고가 없었다 |
| `breakdown` 이 빈 응답, `parsed` 가 없는 채 끝난 공고, `rawContent` 가 빈 공고 | 그런 공고가 수집되지 않았다 |
| 지원서 항목(`formQuestions`)이 있는 공고 | 수집된 세 건 모두 빈 배열이었다. 학사공지 게시판이라 그렇다 |
| 초안 생성의 진행과 결과 | 지원서 작성 화면이 열리는 데까지 봤다. 「초안 작성 시작」은 누르지 않았다 |
| 503 점검 화면 | 서버가 점검 응답을 내는 창이 없었다 |
| 액세스 토큰 만료 뒤 앱의 자동 재발급 | 수명이 1800초인데 그만큼 기다리지 않았다 |
| 에러 코드 일곱(`PERMISSION_DENIED`·`PROFILE_INCOMPLETE`·`PARSING_FAILED`·`BOARD_BLOCKED`·`RATE_LIMITED`·`LLM_UNAVAILABLE`·`INTERNAL_ERROR`) | 유발하지 못했다 |
| 공개 증거 대장 기록 | 화면 라운드가 끝난 뒤 한 번에 남긴다 |

## 5. 대본에 없던 것

- **수집된 글이 목록에서 사라진다.** 건국대 학사공지를 등록하자 30초 안에 17건이 목록에 떴고, 몇 분 뒤 3건만
  남았다. 분석 중이던 14건을 서버가 공고가 아닌 글로 판정해 뺀 것이다(API_SPEC v0.3, BE #65. 목록·유사
  공고·적합도 대상에서 빠진다). 빠진 공고도 `GET postings/{id}` 로는 200 이 온다. 계약대로지만 앱 화면에서는
  방금 본 카드가 새로고침 뒤 없어지고, 그 카드로 시작한 초안과 읽음 기록은 남는다. 대본 7절에 이 줄을 더한다.
- **`isNewUser` 는 「온보딩을 마치지 않았다」도 포함한다.** 같은 계정으로 세 번째 로그인해도 온보딩 전이면
  true 였고, 온보딩을 마친 뒤에는 false 다(API_SPEC v0.3). 대본 0절의 「계정이 둘 있는가」는 서버가 처음 보는
  계정이 아니라 온보딩을 안 마친 계정이면 된다.
- **`onboardingDone` 은 Step 2 저장에서 true 가 된다.** 기본 정보와 직무·태그를 저장하자 true 가 됐고
  `completion` 은 75 였다. 경험과 과거 지원서를 더하니 100 이 됐다. Step 3·4 를 건너뛴 계정도 서버는 온보딩을
  마친 것으로 본다.
- **서버에 학교·직무 목록 엔드포인트가 있다.** `GET /meta/schools`·`GET /meta/job-categories`. 앱은 아직
  로컬 상수를 쓴다([#503](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/503)).
- **게시판을 등록한 뒤에는 내 게시판으로 갈 길이 없었다.** 등록 화면은 게시판이 0개일 때의 빈 화면과 온보딩
  완료 화면에서만 열렸다. 필터 시트의 「게시판 관리」 버튼으로 고쳤고 에뮬레이터에서 화면이 열리는 것까지 봤다([#509](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/509)).
- **빈 피드에서는 당겨서 새로고침이 되지 않았다.** 목록이 있을 때는 됐다. 고친 뒤 빈 검색 결과 화면에서 당기면 목록 요청이 다시 나가는 것을 봤다([#510](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/510)).
- **구글 로그인 창이 죽으면 앱이 「로그인하는 중이에요」에서 돌아오지 않는다.** 응답 없는 Play 서비스를 강제
  종료하자 앱은 20초 넘게 로딩에 머물렀고 두 버튼이 잠긴 채였다. 에뮬레이터에서 한 번 본 것이고 재현 조건을
  좁히지 못해 이슈로 내지 않았다. 다음 라운드에서 다시 본다.
- 대본 8절은 유형 필터의 파라미터를 `types[]` 로 적는다. 앱은 대괄호를 인코딩해 보내고(`types%5B%5D`) 서버는
  그것과 `types` 를 둘 다 받는다. 인코딩하지 않은 대괄호는 서버 앞단이 400 으로 막는다. 손으로 요청을 보내
  대조할 때 걸리는 자리다.

## 로그인된 상태를 만든 방법

구글 계정 로그인 화면을 거치지 않고 앱을 로그인된 상태로 만들었다. debug 빌드에서만 되는 방법이다.

1. 실서버의 `POST auth/social/google` 에 구글 ID 토큰을 보내 토큰 쌍을 받는다. 계약 대조에 쓴 것과 같은 길이다.
2. 앱을 끄고, 앱의 토큰 저장 파일(`files/datastore/Token.preferences_pb`, Preferences DataStore)에 `access_token`
   과 `refresh_token` 두 값을 써 넣는다. debug 빌드라 `run-as` 로 앱 저장소에 쓸 수 있다.
3. 앱을 켜면 스플래시가 저장된 세션을 읽어 피드로 들어간다.

이 길은 로그인 버튼에서 서버까지 가는 흐름을 건너뛴다. 그 흐름은 기기에 구글 계정을 로그인한 뒤 따로 봤다.
서버의 토큰 검증 설정이 바뀌면 1번이 막힐 수 있다. 그때는 앱의 버튼 흐름만 남는다.

## 다음 라운드를 열려면

1. 에뮬레이터나 실기기에 구글 계정을 로그인해 둔다. 맥 키보드로 칠 때는 AVD 의 `hw.keyboard` 를 `yes` 로 두고
   맥 입력 소스를 영문으로 바꾼다. 한글 입력 소스에서는 키가 에뮬레이터로 가지 않았다.
2. 서버 쪽에 [`server-round-script.md`](server-round-script.md) 의 「서버가 만들어 줘야 보이는 것」 표를 넘겨
   무대를 세운다. 이번에 못 본 줄 대부분이 그 표에 있다.
3. 채용 공고가 실제로 올라오는 게시판을 하나 더 등록한다. 지원서 항목과 60점 이상 공고를 보려면 필요하다.
