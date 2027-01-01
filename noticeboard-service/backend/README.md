## noticeboard-service backend

경매와 게시판 서비스의 Spring Boot API 서버

### 기술 스택

- Java 17, Spring Boot 3.2.5, Gradle
- MyBatis, PostgreSQL 17
- Spring Security, JWT

### 실행

환경 변수는 `noticeboard-service/.env.local`에서 읽습니다. 처음이라면 저장소 루트에서 [예시 파일](../.env.local.example)을 복사한 뒤 값을 채웁니다.

```powershell
Copy-Item noticeboard-service/.env.local.example noticeboard-service/.env.local
```

1. 저장소 루트에서 DB 실행

   ```powershell
   docker compose --env-file noticeboard-service/.env.local -f noticeboard-service/docker-compose.yml up -d postgres
   ```

2. 백엔드 실행 (`http://localhost:8080`)

   ```powershell
   cd noticeboard-service/backend
   .\gradlew.bat bootRun
   ```

DB 스키마는 [init-postgresql.sql](../../database/init-postgresql.sql)이며, DB를 처음 만들 때만 자동으로 적용됩니다.

### 환경 변수

| 변수 | 용도 |
| --- | --- |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | DB 계정 |
| `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DB` | DB 접속 정보 (기본값 `localhost`, `5432`, `noticeboard`) |
| `JWT_SECRET` | JWT 서명 키 |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | 메일 발송 계정 |
| `KAKAO_API_KEY` | 카카오 주소 검색 |
| `SLACK_WEBHOOK_URL` | Slack 알림 |
| `RECAPTCHA_SECRET_KEY` | reCAPTCHA 검증 |

### 구조

```text
src/main/java/com/example/noticeboardservice/
  batch/       예약 작업
  config/      보안, 웹소켓 등 설정과 필터
  controller/  API
  dto/         요청, 응답 객체
  exception/   예외와 공통 오류 처리
  mapper/      MyBatis 매퍼 인터페이스
  service/     비즈니스 로직
  utils/       JWT 등 공통 기능
src/main/resources/mapper/  SQL
```

### 테스트

```powershell
.\gradlew.bat test
```

- DB 테스트는 Testcontainers를 사용하므로 Docker가 필요합니다.
- `ProductBidServiceTest`는 `.env.local`에 설정한 PostgreSQL에 접속합니다.

### 프로필

| 프로필 | 용도 |
| --- | --- |
| `local` (기본) | 로컬 실행 |
| `dev` | Docker Compose 실행 |

### API 명세

요청, 응답 형식은 서버 실행 후 Swagger(`http://localhost:8080/swagger-ui.html`)에서 확인합니다.

<details>
<summary><b>회원</b></summary>

| 메서드 | 경로 | 기능 |
| --- | --- | --- |
| POST | `/member` | 회원 가입 |
| POST | `/login` | 로그인 |
| GET | `/member/{memberId}` | 회원 정보 조회 |
| PATCH | `/member/{memberId}` | 회원 정보 수정 |
| DELETE | `/member/{memberId}` | 회원 탈퇴 |
| GET | `/map` | 주소 검색 |

</details>

<details>
<summary><b>상품 · 입찰</b></summary>

| 메서드 | 경로 | 기능 |
| --- | --- | --- |
| GET | `/products` | 상품 목록 조회, 검색 |
| GET | `/products/{category}` | 카테고리별 상품 조회 |
| GET | `/products/member/{memberId}` | 회원이 등록한 상품 조회 |
| GET | `/product/{productId}` | 상품 상세 조회 |
| POST | `/product` | 상품 등록 |
| PUT | `/product/{productId}` | 상품 수정 |
| DELETE | `/productId/{productId}` | 상품 삭제 |
| POST | `/bid` | 입찰 |
| GET | `/categories` | 카테고리 목록 조회 |

</details>

<details>
<summary><b>게시판</b></summary>

| 메서드 | 경로 | 기능 |
| --- | --- | --- |
| GET | `/notices` | 게시글 검색, 페이지 조회 |
| GET | `/notices/all` | 게시글 전체 조회 |
| GET | `/notice/{noticeId}` | 게시글 상세 조회 |
| POST | `/notice` | 게시글 작성 |
| PUT | `/notice/{noticeId}` | 게시글 수정 |
| DELETE | `/notice/{noticeId}` | 게시글 삭제 |
| GET | `/member/notices` | 내 게시글 조회 |

</details>

<details>
<summary><b>댓글 · 답글 · 하트</b></summary>

| 메서드 | 경로 | 기능 |
| --- | --- | --- |
| GET | `/comment/{noticeId}` | 게시글의 댓글 조회 |
| POST | `/comment` | 댓글 작성 |
| PUT | `/comment/{commentId}` | 댓글 수정 |
| DELETE | `/comment/{commentId}` | 댓글 삭제 |
| GET | `/member/comments` | 내 댓글 조회 |
| GET | `/replies/{commentId}` | 댓글의 답글 조회 |
| POST | `/reply` | 답글 작성 |
| PUT | `/reply/{replyId}` | 답글 수정 |
| DELETE | `/reply/{replyId}` | 답글 삭제 |
| GET | `/heart` | 하트 조회 |
| POST | `/heart` | 하트 누르기 |
| DELETE | `/heart/{heartId}` | 하트 취소 |

</details>

<details>
<summary><b>메시지</b></summary>

| 메서드 | 경로 | 기능 |
| --- | --- | --- |
| GET | `/rooms/{memberId}` | 채팅방 목록 조회 |
| GET | `/room/{roomId}/messages` | 채팅방 메시지 조회 |
| POST | `/message` | 메시지 전송 |
| GET | `/message/{messageId}` | 메시지 상세 조회 |
| DELETE | `/message/{messageId}` | 메시지 삭제 |
| PATCH | `/message/{memberId}/{otherId}/read` | 메시지 읽음 처리 |
| GET | `/member/{memberId}/messages/received` | 받은 메시지 조회 |
| GET | `/member/{memberId}/messages/sent` | 보낸 메시지 조회 |

</details>
