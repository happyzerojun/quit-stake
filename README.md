# 금연 보증금 (quit-stake) MVP v0.2

보증금을 걸고 금연하고, 심판(친구)이 확인한 날만큼 캐릭터가 자란다.
**돈은 서비스가 맡지 않는다.** 금액과 "실패하면 보낼 곳"을 기록만 하고, 실패하면 본인이 직접 보낸 뒤 심판이 "보낸 것 확인"을 누른다. (유사수신·전자금융 규제를 피하려는 구조. 법률 확인은 별도로 필요하다.)

## 실행 (맥·윈도우 공통, 설치는 JDK 17 이상만)
```bash
./gradlew bootRun            # 맥
gradlew.bat bootRun          # 윈도우
```
브라우저에서 http://localhost:8080 을 연다. 데이터는 `./data/` 의 H2 파일 DB에 남는다(별도 DB 설치 없음).

저사양(윈도우 8GB) 실행:
```bash
./gradlew bootJar
java -Xmx256m -XX:+UseSerialGC -jar build/libs/quit-stake-0.2.0.jar
```
측정값: 위 옵션으로 띄운 뒤 페이지를 몇 번 연 상태에서 프로세스 메모리(RSS) 약 310MB.

## v0.2에서 바뀐 것
- 스키마를 Flyway(`src/main/resources/db/migration`)로 관리. v0.1에서 만든 `./data` 폴더가 있으면 지우고 실행한다(테스트 데이터만 있음).
- JSON API `/api/v1` (스펙은 PRD 9장). 오류는 `{code, message}`.
- 화분 SVG(6단계, 실패 시 시듦), "돈은 누구에게 가나요" 그림.
- 검증 이벤트 기록과 지표 화면 `/admin/metrics` (환경 변수 `ADMIN_KEY` 필요).
- 프리미엄 "가짜 문": 결제 없이 관심만 기록. 실제 결제는 사업자등록 후.
- 동시성: 기록·판정 시 낙관적 락 강제 증가, 재시작 중복은 `previous_id` UNIQUE.
- CI는 GitHub Actions(PR #1)를 쓴다.

지표 화면까지 쓰려면:
```bash
ADMIN_KEY=원하는키 ./gradlew bootRun              # 맥
set ADMIN_KEY=원하는키 && gradlew.bat bootRun     # 윈도우
```

## 테스트
```bash
./gradlew test
```

## 규칙 (기본값, 바꾸기 쉬운 곳 표시)
| 규칙 | 기본값 | 바꾸는 곳 |
|---|---|---|
| 흡연 확인 방법 | 친구 심판(BUDDY). 본인 신고만(SELF)도 선택 가능 | `VerificationMethod` enum에 값 추가 |
| 기록 가능한 날 | 오늘, 어제(깜빡한 경우) | `ChallengeService.checkIn` |
| 실패 조건 | 본인이 "피웠어요" 또는 심판이 "피웠음" | `ChallengeService.checkIn/judge` |
| 재시작 | 심판이 정산 확인 후에만. 성장 점수 3점 깎고 이어감(캐릭터는 죽지 않고 시듦) | `Challenge.RELAPSE_PENALTY_POINTS` |
| 성장 단계 | 0 씨앗 → 1 새싹 → 3 떡잎 → 7 묘목 → 14 나무 → 30 숲 | `GrowthStage` |
| 기간·보증금 범위 | 7~90일, 1,000~100,000원 | `CreateForm` |
| 아낀 담뱃값 | 하루 4,500원 가정 | `ChallengeView.savedMoney` |

## 권한 구조
로그인 없이 링크가 곧 권한이다. `/c/{ownerToken}` = 본인, `/b/{buddyToken}` = 심판. 토큰은 256비트 난수.
- 약점: 링크가 새면 권한도 샌다. 5명 수동 검증 단계에서는 감수하고, 사용자가 늘면 카카오 로그인으로 바꾼다.

## 설계 메모 (트랜잭션·동시성·인덱스·병목)
- 트랜잭션: 기록 저장과 "피웠어요 → 실패 처리"가 한 트랜잭션. 중간에 예외가 나면 둘 다 롤백.
- 동시성: 같은 날 따닥 두 번 → `(challenge_id, check_date)` 유니크 제약이 1건만 남긴다(테스트로 확인). 본인·심판이 동시에 도전 상태를 바꾸면 `@Version` 낙관적 락으로 한쪽을 거절.
- 인덱스: 토큰 2개에 유니크 인덱스, 일별 기록 조회는 유니크 제약의 앞 컬럼(challenge_id)을 탄다.
- 병목: 성장 점수를 매번 기록에서 계산한다. 도전당 최대 90건이라 무시 가능. 사용자가 수만 명이 되면 점수를 컬럼으로 저장하고, H2를 PostgreSQL/MySQL로 바꾼다.
- 완주 처리는 스케줄러 없이 화면을 열 때 지연 처리(서버 상주 작업 0개 → 저사양에 유리).

## 다음 단계 후보
1. 5명 카톡방 수동 검증(코드보다 먼저) — 실제로 돈을 거는지, 14일 버티는지, 실패자가 송금하는지.
2. 배포(무료 티어) 후 링크 공유.
3. 확인 방법 추가: 코티닌 검사 키트 사진 업로드.
