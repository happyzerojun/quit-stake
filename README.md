<div align="center">
  <h1>🌱 금연 보증금 (quit-stake) MVP v0.2</h1>
  <p><a href="https://github.com/happyzerojun/quit-stake/actions/workflows/ci.yml"><img src="https://github.com/happyzerojun/quit-stake/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a></p>
  <p><strong>보증금을 걸고 금연하고, 심판(친구)이 확인한 날만큼 캐릭터가 자라는 웹 서비스</strong></p>
  <p>🧪 <b>테스트</b> 25개 &nbsp;·&nbsp; 💾 H2 파일 DB, 저사양 실행 시 RSS 약 330MB</p>
</div>

**돈은 서비스가 맡지 않아요.** 금액과 "실패하면 보낼 곳"을 기록만 하고, 실패하면 본인이 직접 보낸 뒤 심판이 "보낸 것 확인"을 눌러요(유사수신·전자금융 규제를 피하려는 구조. 법률 확인은 별도로 필요해요).

## 🎯 한눈에 보기

| 문제 | 해결 | 증거 (테스트) |
|---|---|---|
| 기록 버튼을 **따닥 두 번** 누르면 같은 날 기록이 두 개 | `(challenge_id, check_date)` 유니크 제약 | `동시에_두번_눌러도_기록은_하나만_남는다` |
| 본인과 심판이 **동시에** 도전 상태를 바꾼다 | `@Version` 낙관적 락으로 한쪽 거절 | – |
| "피웠어요" 기록과 실패 처리 중 **한쪽만 저장** | 기록 저장과 실패 처리를 한 트랜잭션으로 | `피웠다고_기록하면_실패하고_정산확인_전엔_재시작_불가` |
| 본인 신고만으로는 **믿을 수 없다** | 심판이 확인한 날만 성장 점수로 인정 | `심판이_확인해야_성장점수로_인정된다` |
| 완주 처리를 위해 **스케줄러를 상주**시키면 저사양에서 부담 | 화면을 열 때 지연 처리 (상주 작업 0개) | `기간이_지나고_대기가_없으면_완주처리된다` |

## 💻 Tech Stack

| 구분 | 기술 |
|---|---|
| **Backend** | ![Java 17](https://img.shields.io/badge/Java_17-007396?style=flat&logo=openjdk&logoColor=white) ![Spring Boot 3.4](https://img.shields.io/badge/Spring_Boot_3.4-6DB33F?style=flat&logo=springboot&logoColor=white) ![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=flat&logo=spring&logoColor=white) ![Gradle](https://img.shields.io/badge/Gradle-02303A?style=flat&logo=gradle&logoColor=white) |
| **Database** | ![H2](https://img.shields.io/badge/H2_파일_DB-09476B?style=flat&logo=h2database&logoColor=white) |
| **Frontend** | ![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=flat&logo=thymeleaf&logoColor=white) |
| **Test / CI** | ![JUnit5](https://img.shields.io/badge/JUnit5-25A162?style=flat&logo=junit5&logoColor=white) ![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat&logo=githubactions&logoColor=white) |

## ✨ 화면

**▶ 내레이션 시연 영상 (39초, 목소리·배경음 포함)**

https://github.com/user-attachments/assets/6290851a-21a3-48f5-b4ea-a4d58a0fc5ef

<sub>재생이 안 되면 [영상 파일](docs/demo/narrated.mp4)을 열어 주세요.</sub>

**GIF**

`./gradlew bootRun`으로 띄운 앱을 자동으로 조작해 녹화했어요. 도전 만들기 → 오늘 기록(심판 확인 대기) → 심판 링크에서 "안 피웠음" → 씨앗이 새싹으로 자라는 순서예요. 영상: [docs/demo/demo.mp4](docs/demo/demo.mp4)

<img src="docs/demo/demo.gif" width="360" alt="금연 보증금 시연"/>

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
측정값: 위 옵션으로 띄운 뒤 페이지를 몇 번 연 상태에서 프로세스 메모리(RSS) 약 330MB.

## v0.2에서 바뀐 것
- 스키마를 Flyway(`src/main/resources/db/migration`)로 관리. v0.1에서 만든 `./data` 폴더가 있으면 지우고 실행한다(테스트 데이터만 있음).
- JSON API `/api/v1` (스펙은 PRD 9장). 오류는 `{code, message}`.
- 화분 SVG(6단계, 실패 시 시듦), "돈은 누구에게 가나요" 그림.
- 검증 이벤트 기록과 지표 화면 `/admin/metrics` (환경 변수 `ADMIN_KEY` 필요).
- 프리미엄 "가짜 문": 결제 없이 관심만 기록. 실제 결제는 사업자등록 후.
- 동시성: 기록·판정 시 낙관적 락 강제 증가, 재시작 중복은 `previous_id` UNIQUE.
- CI는 GitHub Actions(`.github/workflows/ci.yml`)를 쓴다.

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
