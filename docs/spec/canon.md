# 어느 문서를 믿을 것인가

이 저장소의 구현 근거는 코드 밖에 있다. 기획·디자인 산출물은 코드 저장소에 두지 않고 팀 문서 폴더와 Figma 에 있다.
그런데 **이 프로젝트는 주제가 한 번 갈아엎어졌다** — 2026-03 의 「CamBridge — 선후배 커리어 브릿지」가 폐기되고
2026-05 부터 지금의 「CareerCompass — 공고 수집·적합도 분석·자소서 생성」이 됐다. 팀 구성은 그대로인데 역할 분담이
다시 나뉘었고, 문서는 폴더에 시간순으로 쌓여 있을 뿐이라 **날짜만 보고는 무엇이 살아 있는지 알 수 없다.**

실제로 2026-09-04 에 3월 제안서를 정본으로 읽고 팀 분담을 잘못 판단해, 있지도 않은 담당자 앞으로 저장소를 하나 만들었다.
이 문서는 그 판단을 다시 하지 않기 위한 것이다.

## 정본과 우선순위

**API_SPEC > 기능 스펙 명세서 > Figma 시안.**

| 순위 | 문서 | 날짜 | 무엇의 정본인가 | 왜 이 순위인가 |
| --- | --- | --- | --- | --- |
| 1 | `API_SPEC_v0.1.md` ([BE 저장소 `docs/`](https://github.com/Team-CareerCompass/CareerCompass-BE)) | 2026-05-18 | 엔드포인트·요청/응답 스키마·에러 코드 | 서버가 실제로 주는 값이다. 여기 없는 필드는 **화면이 만들어 낼 수 없다** |
| 2 | 상세 기능 스펙 및 요구사항 명세서 (`교수님_제출용/01_…`) | 2026-05-18 | 기능 F1~F4 의 규칙·상한·판정 기준 | 제출된 요구사항이라 「무엇을 만들기로 했는가」의 근거다 |
| 3 | Figma 디자인 ([파일](https://www.figma.com/design/osiio5ZAcJreMsKUqjY2QW)) | 2026-05 | 화면 50종·디자인 시스템·토큰 | 시안은 그리는 동안 바뀐다. 값이 어긋나면 위 둘을 따르고 시안 쪽을 고친다 |

부수 정본 — 주제 제안서(`ed9811a9-…`, 2026-05-18) 4쪽이 **팀원 역할**의 정본이고, 발표자료 슬라이드 12 가 같은 값을 말한다.
`PROJECT_INDEX.md` 가 Figma 페이지 00~13 의 지도다.

**폐기본** — 파일명에 `CamBridge` 가 있으면 폐기다(2026-03-06 제안서). 문서 폴더의 `_폐기_구주제_CamBridge/` 로 격리해 뒀다.
지우지는 않았다. 이력이다.

## 정본끼리 어긋난 곳

정본으로 정한 문서들 사이에도 서로 다른 값을 말하는 곳이 있다. 발견한 것과 판정은 아래와 같다.
**여기 없는 불일치를 새로 발견하면 이슈로 등록하고 이 표에 줄을 더한다.**

| 어긋난 것 | 어디 | 판정 | 이슈 |
| --- | --- | --- | --- |
| 경험 카드 유형 개수 — 명세서는 「6가지」라 쓰고 다섯을 나열 | F1-3 ↔ API_SPEC §3 | **5종이 맞다.** 「6가지」는 오기 — 같은 문장이 다섯을 열거하고, 「유형별 입력 필드」 표도 다섯 행이며, API_SPEC §3 의 `type` 도 다섯 값(`project`·`award`·`intern`·`activity`·`cert`)이고 Figma 05 도 5타입이다. 넷 중 셋이 5를 말하고 6은 자기 문장 안에서 반박된다 | [#199](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/199) |
| 적합도 필터 옵션(60·70·80)과 레이블 경계(60·80) | F2-3 ↔ F3-2 | 필터에서 고른 값과 카드 레이블이 같은 경계를 쓰게 맞춘다 — 판정과 근거는 이슈와 그 PR 에 | [#200](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/200) |
| 지원서 버전 보관·재생성 규칙이 API 에 없음 | F4-3 ↔ API_SPEC §6 | 다섯 가지를 정했다 — 아래 「지원서 규칙」 | [#201](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/201) |
| For You 추천의 `reason` 타입 — 톱 픽은 배열, 강점·보완은 문자열 | API_SPEC §7 안에서 | **스키마를 그대로 받고 도메인에서 하나로 모은다**(`ForYouRecommendation.reasons`). DTO 를 한 타입으로 합치면 둘 중 한쪽 응답이 통째로 파싱 실패로 떨어지고, 화면이 두 모양을 각각 알면 카드 한 장을 그리는 코드가 자리마다 갈라진다. **서버 쪽에 배열 통일을 요청했다** — 이유가 하나뿐인 추천은 원소 하나짜리 배열이면 된다 | [#190](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/190) · [BE #55](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/55) |
| 알림 유형 개수 — 명세서는 셋(신규 공고·마감 임박·수집 오류), API_SPEC 설정은 넷(`weeklyReport` 추가) | F2-4 ↔ API_SPEC §8 | **넷이다.** 설정 스키마에 키가 있으면 서버가 그 알림을 보낸다는 뜻이고, 명세서 표는 「발송 조건」만 적어 조건이 정해지지 않은 주간 리포트가 빠진 것으로 본다. 주간 리포트의 발송 조건은 미정 | [#202](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/202) |
| 알림 목록·설정 화면 시안이 Figma 에 없음 | API_SPEC §8 ↔ Figma | 화면 명세를 글로 먼저 확정하고([`notification-screens.md`](notification-screens.md)) 그대로 옮겨 [13 Notification](https://www.figma.com/design/osiio5ZAcJreMsKUqjY2QW/?node-id=164-3) 페이지에 7장을 그렸다(2026-09-05). 03·05 의 옛 알림 화면은 폐기다 | [#202](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/202) |

## 지원서 규칙 (F4-3 의 빈 곳, #201 판정)

명세서 F4-3 은 「재생성 시 이전 버전 보관, 되돌리기 가능(최대 3버전)」이라고만 쓰고 API_SPEC §6 에는 버전을 읽는 엔드포인트가
없다. 정하지 않으면 에디터를 만드는 사람이 그 자리에서 임의로 정하게 되고, 서버가 다르게 만들면 둘 중 하나를 뜯는다.

| 물음 | 판정 | 근거 |
| --- | --- | --- |
| 공고 하나에 지원서가 몇 개인가 | **진행 중인 것은 하나.** 같은 공고로 「초안 작성」을 다시 누르면 쓰던 것을 연다. `saved` 된 뒤 다시 누르면 새로 만든다 | 미저장 초안이 여러 개 쌓이면 어느 것을 이어 쓰는지 사용자가 알 수 없다. 서버는 `POST /applications` 에서 진행 중인 것이 있으면 새로 만들지 말고 기존 id 를 돌려줘야 한다 |
| 버전 3개를 누가 보관하는가 | **서버.** 항목별 버전 목록 조회와 복원 엔드포인트가 필요하다 | 앱이 들고 있으면 기기를 바꿀 때 사라진다. 재생성 결과는 서버가 만든 값이고, 30초 임시 저장이 이미 서버로 가므로 둘을 다른 저장소에 나누면 어긋난다 |
| 되돌린 뒤 다시 앞으로 갈 수 있는가 | **되돌리기도 새 버전을 쌓는다**(스택이 아니라 최대 3개 링 버퍼에 append). 별도의 「앞으로 가기」를 두지 않는다 | undo/redo 두 축을 만들면 3개 상한과 충돌한다. append 면 되돌린 뒤에도 직전 값이 목록에 남아 같은 손짓으로 돌아간다 |
| 재생성 중 그 항목을 편집하면 무엇이 이기는가 | **사용자 편집이 이긴다.** 응답이 늦게 오면 본문에 넣지 않고 버전으로만 쌓은 뒤 「새 버전이 왔어요 · 보기」를 준다 | 사용자가 쓴 글을 덮으면 복구 수단이 없다. 게시판 수정 시트에서 서버 값과 초안의 우선순위를 정할 때와 같은 방향이다([#156](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/156)) |
| 임시 저장과 최종 저장이 서버에서 무엇이 다른가 | **`status` 로만 갈린다.** 임시 저장은 `PATCH /applications/{id}/items/{itemId}` 를 편집 화면이 foreground일 때 **30초 주기로 변경된 항목에만** 부르고, 최종 저장만 `POST /applications/{id}/save` 로 `status: saved` + 이력 생성. 임시 저장 전용 엔드포인트를 새로 만들지 않는다 | 계약에 이미 항목 편집 PATCH 가 있다. #187의 30초 간격을 지키며 연속 입력 때문에 저장이 무한히 밀리지 않도록 주기를 입력마다 초기화하지 않는다. 저장본을 다시 편집하면 `ready` 로 돌아가고 다시 save 해야 이력에 반영된다 |

서버 쪽에 필요한 것 — 항목별 버전 목록(`GET /applications/{id}/items/{itemId}/versions`, 최대 3)과 복원
(`POST …/versions/{versionId}/restore`), 그리고 `POST /applications` 의 「진행 중이면 기존 것을 돌려준다」 규칙.
BE 저장소에 전했다 — 「진행 중이면 기존 것을 돌려준다」 규칙은 [BE #57](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/57), 항목별 버전 목록·복원은 이미 [BE #38](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/38) 에 있다.

## 서버 계약에 없어서 화면이 못 하는 것

문서 불일치가 아니라 **계약에 아예 없는** 것들이다. 여기 있는 항목은 「구현하지 않은 것」이 아니라 「구현할 수 없는 것」이다.

| 없는 것 | 막히는 기능 | 이슈 |
| --- | --- | --- |
| 공고 파싱 실패를 나타내는 필드 | 「점수 산출 불가」의 두 사유(프로필 미입력 / 파싱 실패)를 화면이 가를 수 없다 | [#200](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/200) |
| 직무·학교 목록 엔드포인트 | 온보딩의 두 피커가 로컬 상수로 돈다 | — |
| 과거 지원서 응답의 파일 이름·형식 | 목록의 형식 배지(F1-4). `PastApplication` 은 id · label · items · createdAt 뿐이라 화면이 만들어 낼 수 없다 — 라벨에서 확장자를 읽는 우회는 「2024 카카오.pdf 지원서」 같은 값에서 엉뚱한 형식을 읽는다([#121](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/121) 이 이미 밟은 함정이다) | [#180](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/180) · [BE #60](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/60) |
| 과거 지원서 라벨 수정 엔드포인트 | 목록에서 라벨 고치기(F1-4). §4 는 업로드 요청 필드로만 라벨을 받는다 | [#180](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/180) · [BE #60](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/60) |
| 지원 이력 응답의 공고 제목·기관 | 지원 이력 목록(F4-4)이 「어느 공고에 낸 것인가」를 못 쓴다. §6 의 지원서 스키마는 `id`·`status`·`items` 뿐이고, `postingId` 로 공고를 한 건씩 다시 읽는 우회는 목록 한 페이지에 20번의 왕복을 만든다 | [#188](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/188) |
| 지원서 단건 조회(`GET /applications/{id}`) | 스트림이 끊긴 뒤 지금 상태를 다시 읽는 길. 지금은 `POST /applications` 가 「진행 중이면 기존 것을 돌려준다」는 규칙에 기대 복구한다 — 그 규칙이 서버에 들어가지 않으면 재시도가 초안을 하나 더 만든다 | [#182](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/182) · [BE #37](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/37) |
| For You 추천 응답의 공고 요약 | 추천 카드가 `postingId` 만 받아 제목·기관·마감을 못 그린다. 건마다 §5 의 공고 상세를 다시 읽는 우회는 한 화면(최대 11건)에 11번의 왕복을 만든다 | [#191](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/191) |
| `GET /notifications` 의 응답 스키마 | 알림 목록 화면 | [#195](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/195) |

## 쓰기 응답의 형태 (#355 판정)

API_SPEC v0.1 §2·§3·§4 의 쓰기 엔드포인트에는 응답 예시가 없어, 앱이 기대는 형태가 한동안 계약의 빈 곳이었다. 서버 구현([BE #51](https://github.com/Team-CareerCompass/CareerCompass-BE/pull/51))의 컨트롤러 반환 타입과 2026-12-11 실서버 호출로 확정했다. 앱의 가정과 같아 코드는 바꾸지 않았다.

| 엔드포인트 | 서버 응답의 `data` | 앱이 읽는 방식 |
| --- | --- | --- |
| `PATCH /users/me` | `GET /users/me` 와 같은 전체 프로필 | `requireData()` 로 읽어 SESSION 캐시를 갈아 끼운다 |
| `PUT /users/me/job-interests` · `PUT /users/me/tags` | 전체 프로필 | `requireOk()` 로 `ok` 만 본다. 본문은 쓰지 않는다 |
| `POST /boards` · `PATCH /boards/{id}` | 게시판 전체 객체 | `requireData()` |
| `POST /boards/{id}/retry` | 게시판 전체 객체 | `requireOk()` |
| `POST /experiences` · `PATCH /experiences/{id}` | 경험 카드 전체 객체 | `requireData()` |
| `PATCH /past-applications/{appId}/items/{itemId}` | 항목 전체 객체 | `requireData()` |
| 삭제(`DELETE` 전부) | 없음(`{"ok":true}`) | `requireOk()` |

확인한 범위는 이렇다. `PATCH /users/me` 는 실서버에서 전체 객체가 오는 것을 직접 봤다. 나머지는 서버 컨트롤러의 반환 타입으로 확인했고, 실서버 왕복은 [#265](https://github.com/Team-CareerCompass/CareerCompass-FE/issues/265) 의 QA 라운드가 본다.

서버가 `data` 없이 `{"ok":true}` 만 주는 쓰기를 새로 만들면 `requireData()` 자리에서 `EMPTY_DATA` 가 나 저장은 됐는데 앱이 실패로 보고한다. 쓰기 엔드포인트를 늘릴 때는 이 표에 행을 더하고 앱이 읽는 방식을 맞춘다.

## refresh 재사용과 logout 범위 (#79 판정)

API_SPEC 에 없던 정책을 서버 구현과 2026-12-11 실서버 호출로 확정했다. 앱의 `TokenReissuer` 가 이 정책에 맞춰 일시 실패를 대기자와 공유한다.

| 물음 | 서버의 답 |
| --- | --- |
| refresh 는 회전하는가 | `POST /auth/refresh` 마다 회전한다 |
| 소비된 refresh 를 다시 쓰면 | 유예 30초 안이면 200 으로 새 쌍을 준다. 유예 밖이면 401 `AUTH_INVALID` 이고 그 기기 세션 전체(최신 refresh 포함)가 폐기된다 |
| logout 은 무엇을 무효화하는가 | 본문의 `refreshToken` 또는 `deviceId` 가 가리키는 그 기기의 refresh. 두 번 보내도 200 이고, 둘 다 없으면 400 `INVALID_INPUT` |
| 액세스 토큰은 언제 죽는가 | 로그아웃이나 세션 폐기 뒤에도 만료(1800초)까지 통한다 |

## 공고 조회의 검색어·마감일 (#159 판정)

`GET /postings` 가 검색어(`q`)와 마감일 범위(`dueFrom`·`dueTo`)를 받게 되어, 앱은 조건을 서버에 싣고 클라이언트 필터 우회를 걷어냈다. 클라이언트 필터는 오프라인 스냅샷을 보여 줄 때만 남는다. 파라미터의 이름·형식·경계·검색 대상은 [`posting-query-contract.md`](posting-query-contract.md) 가 정본이다.

## 지원서 스트림의 계약 (§6 의 빈 곳, #182 판정)

API_SPEC §6 은 `GET /applications/{id}/stream` 에 이벤트를 **하나만** 적어 두었다 — `event: item_done`.
그런데 같은 절의 지원서 상태에는 `partial_failed` 가 있다. 「일부가 실패했다」가 성립하려면 어느 항목이 실패했는지
항목 쪽에서 알 수 있어야 하는데, 그것을 말해 주는 이벤트도 항목 상태 값도 스펙에 없다. 정하지 않으면 에디터를
만드는 사람이 그 자리에서 임의로 정하고, 서버가 다르게 만들면 둘 중 하나를 뜯는다.

| 물음 | 판정 | 근거 |
| --- | --- | --- |
| 항목 실패를 어떻게 아는가 | **`event: item_failed`(`{"itemId", "code"}`)를 서버에 요구한다.** 오기 전까지 앱은 「`loading` 도 `done` 도 아닌 항목 상태는 실패」로 읽는다 | 이것이 없으면 화면은 실패한 항목을 「아직 쓰는 중」과 구분할 수 없어 영원히 스피너를 돌린다. 관대하게 읽는 쪽(모르는 값 = 완료)은 빈 답을 완성으로 보여 주므로 반대로 기운다 |
| 스트림이 끝난 것을 어떻게 아는가 | **연결이 닫히는 것으로 본다.** 종료 이벤트를 새로 요구하지 않는다 | 닫힘은 어차피 다뤄야 한다(끊김과 정상 종료가 같은 신호다). 종료 이벤트를 두면 「이벤트는 왔는데 연결이 안 닫힌 경우」가 새로 생기고, 그때 무엇이 이기는지 또 정해야 한다. 닫힌 뒤 아직 `loading` 인 항목은 실패로 굳힌다(`ApplicationDraft.settled`) |
| 상태가 도중에 바뀌면 | **`event: status`(`{"status"}`)를 서버에 요구한다.** 없으면 닫힘 시점에 앱이 계산한다 | 서버가 `partial_failed` 로 갈린 것을 스트림 도중에 알려 주면 화면이 그 자리에서 안내를 바꿀 수 있다. 없어도 닫힘 계산이 같은 값에 도달하므로 **차단 조건은 아니다** |
| 모르는 이벤트·읽을 수 없는 본문이 오면 | **그 덩어리만 버리고 스트림을 이어 간다** | 예외로 끊으면 이미 받은 항목까지 버려진다 — 사용자에게는 다 쓴 자소서가 통째로 사라지는 일이다. 버려서 잃는 것은 답 하나이고, 그 항목은 닫힘 때 실패로 굳어 재생성 버튼이 뜬다 |
| 끊긴 뒤 어떻게 이어 받는가 | **재연결하지 않는다. `POST /applications` 로 지금 상태를 다시 받는다** | 서버가 만들어 둔 초안은 하나이고, 「진행 중이면 기존 id 를 돌려준다」가 이미 정해져 있다(위 「지원서 규칙」). SSE 재연결(`Last-Event-ID`)을 쓰면 그 규칙과 두 벌이 된다 — 그래서 `okhttp-sse` 도 쓰지 않는다 |
| 얼마나 기다리는가 | 한 항목 2분 · 스트림 전체 5분(`LongRunningOperation.ApplicationStream`) | 항목마다 LLM 을 부르므로 일반 API 의 30초로는 서버가 아직 쓰는 중에 우리가 먼저 끊는다(#134 와 같은 실패). 전체 상한을 문항 수 × 최악으로 잡지 않은 것은, 사용자가 진행 표시 앞에서 기다릴 수 있는 시간이 먼저 끝나기 때문이다 — 끊어도 받은 항목은 남는다 |

서버 쪽에 필요한 것 — `event: item_failed` 와 `event: status`, 그리고 항목 응답의 실패 상태 값.
BE 저장소에 전했다 — 항목 status 값 집합과 `item_failed` 페이로드는 [BE #59](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/59).

## 지원서 문항 확정의 계약 (F4-1 의 빈 곳, #183 판정)

F4-1 은 초안을 만들기 전에 **인식된 문항을 사용자에게 확인받고**, 고치고 더할 수 있게 하고, 인식 결과가 없으면
직접 쓰게 정했다. 그런데 API_SPEC §6 의 `POST /applications` 요청은 `postingId` 와 `tone` 둘뿐이다 —
사용자가 손본 결과를 실을 자리가 없다.

| 물음 | 판정 | 근거 |
| --- | --- | --- |
| 문항은 어디서 오는가 | **§5 의 공고 상세**(`parsed.formQuestions`)다. 새 엔드포인트를 요구하지 않는다 | 이미 파싱 결과에 `order`·`question`·`maxChars` 가 있고 화면이 그것을 그리고 있다(공고 상세의 「지원서 항목」). §6 을 부르기 **전에** 보여 줄 수 있어야 「확인받고 시작한다」가 성립한다 |
| 손본 문항을 어떻게 보내는가 | **`POST /applications` 요청에 `items` 를 더해 달라고 요구한다**(`[{order, question, maxChars}]`). 오기 전까지 앱은 그 필드를 실어 보내되, **사용자가 실제로 손봤을 때만** 보낸다 | 보낼 자리가 없으면 화면이 받은 입력이 서버에 닿지 못해 F4-1 의 절반(수정·추가·직접 입력)이 성립하지 않는다. 항상 보내지 않는 이유는 반대쪽 위험이다 — 계약에 없는 필드를 모든 요청에 실으면 그 필드를 모르는 서버가 요청 전체를 거절할 여지가 생긴다. 손보지 않은 요청은 지금 계약과 한 글자도 다르지 않게 나간다 |
| 파싱이 안 끝났거나 실패한 공고는 | **인식 결과가 없는 것과 같이 다룬다.** 직접 쓰는 자리를 연다 | 「파싱을 기다려 주세요」로 막으면 그 공고는 영영 초안을 못 만들고, 사용자가 할 수 있는 일이 없다. F4-1 이 「인식된 항목이 없으면 직접 입력」을 이미 정해 두었다 |
| 글자 수 제한을 못 찾은 문항은 | **null 로 두고 화면이 「제한 없음」이라 쓴다.** 400 이나 600 을 채워 넣지 않는다 | F4-2 는 그때 서버가 400~600자로 만든다고 정했다. 앱이 값을 채우면 「공고가 정한 500자」와 「우리가 정한 500자」가 화면에서 구분되지 않아, 사용자가 공고에 없는 제한을 공고의 것으로 읽는다. 무엇으로 쓰이는지는 목록 아래 안내가 말한다 |
| 같은 공고로 두 번 시작하면 | **서버가 진행 중인 초안의 id 를 돌려준다**(위 「지원서 규칙」). 앱은 새로 만들지, 이어 열지 묻지 않는다 | 묻는 화면을 두면 그 판단이 앱과 서버 두 곳에 생기고, 서버가 기존 id 를 돌려주는 순간 앱이 물어본 것이 무의미해진다. **이 규칙이 서버에 들어가지 않으면 재시도가 초안을 하나 더 만든다** — 그것이 이 판정의 전제다 |

서버 쪽에 필요한 것 — `POST /applications` 의 `items` 필드와, 「진행 중이면 기존 것을 돌려준다」 규칙.
BE 저장소에 전했다 — `items` 요청 필드는 [BE #58](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/58), 「진행 중이면 기존 것을 돌려준다」 규칙은 [BE #57](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/57).

## 지원서 텍스트 등록의 계약 (F1-4 의 빈 곳, #181 판정)

F1-4 는 과거 지원서를 「파일 업로드」와 「직접 입력」 둘로 받게 정했는데, API_SPEC v0.1 §4 에는
`POST /past-applications/upload`(multipart) 만 있고 텍스트 본문을 받는 자리가 없다.

| 물음 | 판정 | 근거 |
| --- | --- | --- |
| 텍스트용 엔드포인트를 새로 요구할 것인가 | **아니다. 텍스트를 TXT 파일로 만들어 같은 엔드포인트로 보낸다** (`pastApplicationTextUpload`) | 서버가 업로드 뒤에 하는 일(텍스트 추출 → AI 항목 분류 → 저장)이 두 경로에서 완전히 같고, `txt` 는 §4 가 이미 받는 형식이라 추출 단계마저 같다. 입구를 둘로 만들면 서버는 같은 파이프라인을 두 번 열어야 하고, 두 입구는 언젠가 갈린다 — 한쪽만 상한이 바뀌거나 한쪽만 분류기가 업데이트되는 식이다. **서버 저장소에 요구할 것이 없다는 것이 이 선택의 값이다** |
| 파일명은 무엇으로 하는가 | 라벨에서 만들고 경로 구분자만 걷어 낸다 | 서버는 이름을 저장 키로 쓰지 않지만, multipart 의 `filename` 이 경로처럼 보이면 중간 프록시가 다르게 다룰 수 있다 |
| 여러 항목이 한 본문에 섞이면 | 그대로 보낸다 | 항목을 나누는 것은 서버의 일이다(F1-4 「하나의 지원서 파일에 여러 항목이 혼재할 수 있으므로 항목을 분리하여 저장」). 파일 업로드도 같은 길을 지난다 |

이 판정은 온보딩 Step 4 가 이미 쓰던 것을 명시적 계약으로 끌어올린 것이고, 온보딩과 마이 탭의 두 화면이
이제 같은 함수 하나를 지난다.

서버 구현의 선행 작업은 [BE #19](https://github.com/Team-CareerCompass/CareerCompass-BE/issues/19)다.
이 이슈가 직접 입력을 같은 저장소에 넣는 경로도 포함하므로 텍스트 전용 엔드포인트 이슈를 중복 생성하지 않는다.

마이 탭의 입력 복원은 온보딩(#133·#137)과 같은 규칙이다. 라벨·본문만 `SavedStateHandle` 에 저장하고
시트를 다시 열 때 복원한다. 진행 상태·오류·일회성 신호는 복원하지 않으며 취소·업로드 성공·세션 종료 시
초안을 지운다. Bundle 크기 제한 때문에 본문은 10만 자까지만 복원한다. 이를 넘긴 본문은 일부를 잘라
되살리지 않고 초안에서 제거한다. 이 제한은 서버 업로드 상한(10MB)과 별개다.

## 새 불일치를 발견하면

1. 이슈로 등록한다(`documentation`, 어긋난 두 곳을 **문서 이름과 절 번호로** 적는다).
2. 판정을 내리고 근거를 적는다 — 「어느 문서가 맞다」가 아니라 **「왜 그 쪽이 맞다고 볼 수 있는가」** 를 적는다.
3. 이 표에 줄을 더한다. 코드가 그 판정을 따른다면 그 자리 주석에서 이 문서를 가리킨다.
