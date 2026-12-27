# 경매마켓

상품을 등록하고 입찰하는 **경매 서비스**와, 이를 운영하는 **관리자 시스템**으로 이루어진 웹 애플리케이션입니다.<br>
Vue 3와 Spring Boot로 만들었고, 개발하면서 만난 문제와 기술 선택의 이유를 이슈로 기록하고 있습니다.

| 상품 목록 | 상품 상세 · 입찰 | 채팅 |
| --- | --- | --- |
| ![상품 목록](noticeboard-service/frontend/docs/screenshots/product-list.png) | ![상품 상세와 입찰](noticeboard-service/frontend/docs/screenshots/product-details.png) | ![채팅](noticeboard-service/frontend/docs/screenshots/chat.png) |

예시 데이터로 캡처한 화면입니다. [서비스 전체 화면 보기](noticeboard-service/frontend/README.md#화면)

<br>

## 주요 기능

| 서비스 (`noticeboard-service`) | 관리자 (`noticeboard-admin`) |
| --- | --- |
| 상품 등록, 카테고리별 조회, 입찰 | 이메일 · Google OTP 2차 인증 |
| 경매 마감 시 낙찰자에게 메일 발송 | 권한별 접근 제어, 감사 로그 |
| 게시글, 댓글, 답글, 좋아요 | 공지사항, 상품 카테고리 관리 |
| 회원 간 채팅 | 재고 엑셀 일괄 등록, PDF 다운로드 |
| 회원가입 (reCAPTCHA, 카카오 주소 검색) | 접속자 수 · 접근 로그 통계, 브라우저 푸시 알림 |

<br>

## 대표 문제 해결

### 1. 동시에 입찰하면 현재가와 가격 검증이 어긋나는 문제

- **문제**: 서버 2대에 Artillery로 동시 입찰을 보내자, 저장 시각이 같은 입찰 중 최고가가 아닌 가격이 현재가로 조회됐습니다. 정렬 기준을 가격으로 바꿔 조회는 바로잡았지만, 여러 입찰이 같은 최고가를 기준으로 함께 검증을 통과할 수 있는 문제가 남아 있었습니다.
- **해결**: 상품 행을 `SELECT ... FOR UPDATE`로 잠그고, 최고가 조회 → 가격 검증 → 저장을 한 트랜잭션에서 처리했습니다.
- **결과**: 같은 가격은 한 건만, 다른 가격은 오르는 순서로만 저장되는 것을 PostgreSQL 동시성 테스트로 확인했습니다. 다른 상품의 입찰은 기다리지 않습니다.
- 관련 이슈: [#37](https://github.com/dlask913/vue3-spring-project/issues/37), [#38](https://github.com/dlask913/vue3-spring-project/issues/38), [#107](https://github.com/dlask913/vue3-spring-project/issues/107)

### 2. 메시지 100만 건에서 채팅방 목록 조회가 느린 문제

- **문제**: 채팅방마다 최근 메시지를 찾을 때 전체 테이블을 읽고 정렬했습니다.
- **해결**: 실행 계획을 비교한 뒤 `(room_id, created_at DESC)` 복합 인덱스를 추가했습니다.
- **결과**: 초당 10건, 60초 부하 테스트로 비교했습니다. (MySQL을 쓰던 시점의 측정값)

| 응답 시간 | 인덱스 없음 | 인덱스 적용 |
| --- | ---: | ---: |
| p95 | 460ms | **7ms** |
| p99 | 553ms | **9.5ms** |
| 최대 | 1,220ms | **20ms** |

- 관련 이슈: [#25](https://github.com/dlask913/vue3-spring-project/issues/25), [#26](https://github.com/dlask913/vue3-spring-project/issues/26)

### 3. 2차 인증이 비밀번호를 확인한 계정과 연결되지 않은 문제

- **문제**: 2차 인증이 클라이언트가 보낸 이메일과 사용자 이름을 그대로 믿어, 비밀번호를 확인한 계정과 로그인되는 계정이 같다는 보장이 없었습니다.
- **해결**: 비밀번호 확인에 성공하면 회원 ID에 연결된 5분짜리 `mfaToken`을 발급하고, 2차 인증 대상을 이 토큰으로만 정하게 했습니다.
- **결과**: 1차 인증, 2차 인증, 로그인 토큰 발급이 모두 같은 계정으로 이어집니다.
- 관련 이슈: [#61](https://github.com/dlask913/vue3-spring-project/issues/61), [#65](https://github.com/dlask913/vue3-spring-project/issues/65), [#105](https://github.com/dlask913/vue3-spring-project/issues/105)

### 4. 서버를 2대로 늘리자 로그인이 풀리는 문제

- **문제**: 서버마다 JWT 서명 키를 새로 만들어, 한 서버가 발급한 토큰을 다른 서버가 검증하지 못했습니다.
- **해결**: 서명 키를 외부 설정으로 분리해 모든 서버가 같은 키를 쓰게 했습니다.
- **결과**: Nginx가 어느 서버로 요청을 보내도 인증이 유지되고, 서버를 재시작해도 기존 토큰을 쓸 수 있습니다.
- 관련 이슈: [#30](https://github.com/dlask913/vue3-spring-project/issues/30), [#32](https://github.com/dlask913/vue3-spring-project/issues/32)

<br>

## 구조

```mermaid
flowchart LR
  user([사용자]) --> nginx[Nginx<br/>정적 파일 · 로드밸런싱]
  nginx --> app1[서비스 백엔드 1]
  nginx --> app2[서비스 백엔드 2]
  admin([관리자]) --> adminFe[관리자 프론트엔드]
  adminFe --> adminBe[관리자 백엔드]
  app1 --> db[(PostgreSQL)]
  app2 --> db
  adminBe --> db
```

```text
database/               공용 DB 초기 스키마
noticeboard-service/    경매 서비스 (backend, frontend, nginx, Docker Compose)
noticeboard-admin/      관리자 시스템 (backend, frontend, deploy)
```

<br>

## 기술 스택

| 영역 | 기술 |
| --- | --- |
| 프론트엔드 | Vue 3, Quasar CLI (Vite), Pinia, Vue Router, Axios |
| 백엔드 | Java 17, Spring Boot 3, Spring Security, MyBatis, JWT, WebSocket (STOMP), Swagger |
| 데이터베이스 | PostgreSQL 17 |
| 인프라 · 배포 | Docker Compose, Nginx, Jenkins (서비스) / GitHub Actions, AWS S3 · CloudFront (관리자) |
| 모니터링 · 알림 | Actuator, Prometheus, Grafana, Slack, FCM |
| 테스트 | JUnit, Testcontainers, Artillery |

<br>

## 실행 방법

로컬 환경 변수는 프로젝트마다 `.env.local`에서 따로 관리합니다.

```text
noticeboard-admin/
  .env.local          # 관리자 실제 값: Git 제외
  .env.local.example  # 관리자 변수 목록: Git 공유
  backend/
noticeboard-service/
  .env.local          # 서비스 실제 값: Git 제외
  .env.local.example  # 서비스 변수 목록: Git 공유
  backend/
```

경매 서비스를 로컬에서 실행하는 순서입니다. JDK 17, Node.js 20, Docker가 필요하며, 명령은 PowerShell 기준입니다.

1. 저장소 루트에서 설정 파일을 만들고 값을 채웁니다.

   ```powershell
   Copy-Item noticeboard-service/.env.local.example noticeboard-service/.env.local
   ```

2. DB를 실행합니다. 처음 실행할 때 [초기 스키마](database/init-postgresql.sql)가 적용됩니다.

   ```powershell
   docker compose --env-file noticeboard-service/.env.local -f noticeboard-service/docker-compose.yml up -d postgres
   ```

3. 백엔드를 실행합니다.

   ```powershell
   cd noticeboard-service/backend
   .\gradlew.bat bootRun
   ```

4. 새 터미널의 저장소 루트에서 프론트엔드를 실행하고 `http://localhost:5173`으로 접속합니다.

   ```powershell
   cd noticeboard-service/frontend
   npm install
   npm run dev
   ```

<br>

## 개발 기록

기능 구현, 오류 해결, 기술 선택 과정을 이슈로 정리했습니다. 제목을 누르면 목록이 펼쳐집니다.

<details>
<summary><b>기능 구현</b> (6)</summary>

- 상품 Category 생성 ([#7](https://github.com/dlask913/vue3-spring-project/issues/7))
- 단방향 메시지 주고받기 기능 구현 ([#22](https://github.com/dlask913/vue3-spring-project/issues/22))
- 단방향 메시지 주고받기 → 채팅방 전환 ([#23](https://github.com/dlask913/vue3-spring-project/issues/23))
- bulk 입력을 위한 엑셀 업로드 기능 구현 ([#69](https://github.com/dlask913/vue3-spring-project/issues/69))
- 사용자 편의를 위한 PDF 다운로드 기능 구현 ([#70](https://github.com/dlask913/vue3-spring-project/issues/70))
- FCM 을 활용한 브라우저 푸시 알림 - 전체 공지 ([#80](https://github.com/dlask913/vue3-spring-project/issues/80))

</details>

<details>
<summary><b>오류 해결</b> (21)</summary>

- category 타입 오류로 인한 DefaultHandlerException 발생 ([#11](https://github.com/dlask913/vue3-spring-project/issues/11))
- 서버와 클라이언트 간 타입 오류로 인한 AxiosError 발생 ([#15](https://github.com/dlask913/vue3-spring-project/issues/15))
- Kakao Map API 요청 오류 수정 ([#16](https://github.com/dlask913/vue3-spring-project/issues/16))
- Pagination UI 페이지 숫자 제한 ([#17](https://github.com/dlask913/vue3-spring-project/issues/17))
- Vue3 props 명시적 선언 ([#20](https://github.com/dlask913/vue3-spring-project/issues/20))
- 게시글 조회 시 선택적 인증 처리 ([#21](https://github.com/dlask913/vue3-spring-project/issues/21))
- 도커 컨테이너 데이터 유지를 위한 볼륨 마운트 ([#27](https://github.com/dlask913/vue3-spring-project/issues/27))
- MyBatis 필드 미존재로 인한 자동 생성 키 매핑 실패 ([#29](https://github.com/dlask913/vue3-spring-project/issues/29))
- 컨테이너 이중화로 인한 InvalidSignatureException 발생 - secret key ([#32](https://github.com/dlask913/vue3-spring-project/issues/32))
- 컨테이너 배포 상황에서 CORS 설정 ([#42](https://github.com/dlask913/vue3-spring-project/issues/42))
- Docker Nginx 컨테이너 볼륨 마운트 오류 ([#46](https://github.com/dlask913/vue3-spring-project/issues/46))
- spring 컨테이너 비정상 종료 - 리디렉션 문제 ([#47](https://github.com/dlask913/vue3-spring-project/issues/47))
- Quasar CLI pinia 등록 실패 - 설정 문제 ([#55](https://github.com/dlask913/vue3-spring-project/issues/55))
- 확장성을 고려하여 Image → File 로 테이블 변경 ([#57](https://github.com/dlask913/vue3-spring-project/issues/57))
- Quasar CLI Axios 내 router 설정 에러 ([#60](https://github.com/dlask913/vue3-spring-project/issues/60))
- 인터페이스 의존성 주입 실패 - `@Qualifier` ([#62](https://github.com/dlask913/vue3-spring-project/issues/62))
- vueRouterMode 에 따른 경로 덧붙이는 문제 해결 - hash or history ([#73](https://github.com/dlask913/vue3-spring-project/issues/73))
- `@Transactional` 으로 인한 데이터 오류 ([#79](https://github.com/dlask913/vue3-spring-project/issues/79))
- Spring Security /logout redirect 문제 ([#84](https://github.com/dlask913/vue3-spring-project/issues/84))
- 평문 데이터 복호화 예외 발생 ([#78](https://github.com/dlask913/vue3-spring-project/issues/78))
- 정적 리소스 로딩 실패 문제 - MIME 타입 설정 ([#89](https://github.com/dlask913/vue3-spring-project/issues/89))

</details>

<details>
<summary><b>기술 선택</b> (26)</summary>

- DTO 객체 타입 - record or class ([#4](https://github.com/dlask913/vue3-spring-project/issues/4))
- MyBatis PK 반환 방식 - selectkey or useGeneratedKeys ([#5](https://github.com/dlask913/vue3-spring-project/issues/5))
- EnumType 직렬화/역직렬화 - Jackson 애노테이션과 TypeHandler ([#6](https://github.com/dlask913/vue3-spring-project/issues/6))
- 관리자 페이지 분리 ([#8](https://github.com/dlask913/vue3-spring-project/issues/8))
- 프로젝트 간 공통으로 겹치는 부분 관리 방식 ([#9](https://github.com/dlask913/vue3-spring-project/issues/9))
- 상품 입찰 결과 조회 쿼리 개선 - INDEX or 서브쿼리 or ROW_NUMBER() ([#12](https://github.com/dlask913/vue3-spring-project/issues/12))
- 테스트 환경에서의 Security 필터 비활성화 ([#18](https://github.com/dlask913/vue3-spring-project/issues/18))
- 클라이언트 예외 처리 방식 - `try~catch` or axios 인터셉터 ([#19](https://github.com/dlask913/vue3-spring-project/issues/19))
- INDEX 성능 전후 비교 - 옵티마이저 실행 계획을 통해 개선된 정도 확인 ([#25](https://github.com/dlask913/vue3-spring-project/issues/25))
- INDEX 성능 전후 비교 - Artillery 부하 테스트 ([#26](https://github.com/dlask913/vue3-spring-project/issues/26))
- Nginx 를 통한 컨테이너 이중화 ([#30](https://github.com/dlask913/vue3-spring-project/issues/30))
- 외부 라이브러리 jar 생성하여 메일 전송 ([#33](https://github.com/dlask913/vue3-spring-project/issues/33))
- 스프링 컨테이너 로그 백업을 위한 추가 컨테이너 구성 - 로그 백업 스크립트 ([#36](https://github.com/dlask913/vue3-spring-project/issues/36))
- 입찰 시, 정렬 기준 정책 부재로 인한 동시성 문제, 분산 환경에서 Artillery 를 통한 문제 상황 재현 ([#37](https://github.com/dlask913/vue3-spring-project/issues/37), [#38](https://github.com/dlask913/vue3-spring-project/issues/38))
- 소규모 프로젝트에서 인터페이스 유지 ([#44](https://github.com/dlask913/vue3-spring-project/issues/44))
- 테스트 환경에서의 H2 임베디드 모드 ([#45](https://github.com/dlask913/vue3-spring-project/issues/45))
- 로그 백업 컨테이너 → logback + Cron 으로 전환 ([#48](https://github.com/dlask913/vue3-spring-project/issues/48))
- prod 환경 변수 관리 - Jenkins Credentials ([#49](https://github.com/dlask913/vue3-spring-project/issues/49))
- Vite + CKEditor 적용 실패 ([#52](https://github.com/dlask913/vue3-spring-project/issues/52))
- Admin Frontend Quasar CLI 전환 ([#53](https://github.com/dlask913/vue3-spring-project/issues/53))
- 클라이언트 토큰 관리 방법 - LocalStorage 와 Cookie ([#56](https://github.com/dlask913/vue3-spring-project/issues/56))
- 서비스 접근 로그 기록 ([#59](https://github.com/dlask913/vue3-spring-project/issues/59))
- 구현체에 공통 기능 적용을 위한 default 메서드 활용 ([#63](https://github.com/dlask913/vue3-spring-project/issues/63))
- 서버 예외 처리 방식 ([#72](https://github.com/dlask913/vue3-spring-project/issues/72))
- 감사용 로그 기록 방식 - AOP + 이벤트리스너 활용 ([#74](https://github.com/dlask913/vue3-spring-project/issues/74))
- 도커 배포 시 설정 업데이트 안되는 오류(cache) - Docker Multistage ([#94](https://github.com/dlask913/vue3-spring-project/issues/94))

</details>

<details>
<summary><b>보안</b> (11)</summary>

- OpenSSL 적용 ([#31](https://github.com/dlask913/vue3-spring-project/issues/31))
- XSS 필터 적용 - Lucy or XssRequestWrapper 구현 ([#51](https://github.com/dlask913/vue3-spring-project/issues/51))
- JWT Refresh Token 발급 로직 추가 ([#54](https://github.com/dlask913/vue3-spring-project/issues/54))
- MFA 적용 - 이메일 인증 ([#61](https://github.com/dlask913/vue3-spring-project/issues/61))
- 계정 인증 보안 설정 - 비밀번호 암호화, 로그인 시도 횟수 제한, 동시 접속 ([#64](https://github.com/dlask913/vue3-spring-project/issues/64))
- MFA 적용 - Google OTP 인증 ([#65](https://github.com/dlask913/vue3-spring-project/issues/65))
- 저장된 민감 정보 관리를 위한 데이터 양방향 암호화 - AES Algorithm ([#75](https://github.com/dlask913/vue3-spring-project/issues/75))
- 토큰 검증 플로우 정리 - access token 및 refresh token ([#24](https://github.com/dlask913/vue3-spring-project/issues/24))
- 사용자 권한 별 접근 제어 - Spring CustomAccessDeniedHandler 와 Vue 라우터 가드 ([#71](https://github.com/dlask913/vue3-spring-project/issues/71))
- Nginx 보안 설정 - HTTPS, TLS, 보안 헤더, 타임아웃 ([#88](https://github.com/dlask913/vue3-spring-project/issues/88))
- Refresh Token 응답 방식 쿠키로 변경 ([#95](https://github.com/dlask913/vue3-spring-project/issues/95))

</details>

<details>
<summary><b>배포</b> (4)</summary>

- 서버, 클라이언트, DB 도커 컨테이너 배포 ([#28](https://github.com/dlask913/vue3-spring-project/issues/28))
- 컨테이너 자동 배포 - Jenkinsfile ([#34](https://github.com/dlask913/vue3-spring-project/issues/34))
- 컨테이너 배포 방식 전환 - to Docker Image 기반 배포 ([#43](https://github.com/dlask913/vue3-spring-project/issues/43))
- GitHub Actions 를 이용한 Quasar 프론트엔드 CI/CD 파이프라인 구성 ([#58](https://github.com/dlask913/vue3-spring-project/issues/58))

</details>

<details>
<summary><b>모니터링과 알림</b> (3)</summary>

- 서버 상태 모니터링하여 Slack 알림 ([#40](https://github.com/dlask913/vue3-spring-project/issues/40))
- 모니터링을 위한 actuator 와 prometheus 적용 with Slack ([#39](https://github.com/dlask913/vue3-spring-project/issues/39))
- 그라파나를 통한 지표 시각화 ([#67](https://github.com/dlask913/vue3-spring-project/issues/67))

</details>
