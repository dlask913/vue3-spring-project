## noticeboard-admin backend

경매마켓 관리자 시스템의 Spring Boot API 서버

### 기술 스택

- Java 17, Spring Boot 3.3.5, Gradle
- MyBatis, PostgreSQL 17
- Spring Security, JWT, 2차 인증(이메일, OTP)
- Firebase Cloud Messaging

### 실행

환경 변수는 `noticeboard-admin/.env.local`에서 읽습니다. 처음이라면 저장소 루트에서 [예시 파일](../.env.local.example)을 복사한 뒤 값을 채웁니다.

```powershell
Copy-Item noticeboard-admin/.env.local.example noticeboard-admin/.env.local
```

1. DB 실행: 경매 서비스와 같은 DB를 사용하므로 [서비스 백엔드의 실행 방법](../../noticeboard-service/backend/README.md#실행)을 따릅니다.

2. Firebase 서비스 계정 키를 `src/main/resources/firebase-service-account.json`에 저장 (Git 제외)

3. 백엔드 실행 (`http://localhost:8081`)

   ```powershell
   cd noticeboard-admin/backend
   .\gradlew.bat bootRun
   ```

### 환경 변수

| 변수 | 용도 |
| --- | --- |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | DB 계정 |
| `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DB` | DB 접속 정보 (예: `localhost`, `5432`, `noticeboard`) |
| `JWT_SECRET` | JWT 서명 키 |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | 인증 메일 발송 계정 |
| `JASYPT_ENCRYPTOR_PASSWORD` | `ENC(...)` 값을 쓸 때의 복호화 비밀번호 |

### 구조

```text
src/main/java/com/limnj/noticeboardadmin/
  audit/       감사 로그
  auth/        2차 인증
  category/    카테고리
  config/      보안 등 설정과 필터
  exception/   예외와 공통 오류 처리
  fcm/         푸시 알림
  file/        파일
  inventory/   재고
  jwt/         로그인 토큰
  member/      회원, 로그인
  notice/      공지
  statistics/  접속 통계
  util/        메일, PDF, 암호화 등 공통 기능
src/main/resources/mapper/  SQL
```

### 테스트

```powershell
.\gradlew.bat test
```

- DB 테스트는 PostgreSQL의 `testboard` DB를 사용하며, [init-postgresql.sql](../../database/init-postgresql.sql)로 미리 초기화해야 합니다.

### DB 직접 초기화

Docker 없이 설치한 PostgreSQL을 쓸 때는 빈 `noticeboard` DB를 만든 뒤 저장소 루트에서 실행합니다.

```powershell
$env:PGCLIENTENCODING = "UTF8"   # 한글 Windows의 인코딩 오류 방지
psql -h localhost -U <계정> -d noticeboard -v ON_ERROR_STOP=1 -f database/init-postgresql.sql
```

### API 명세

요청, 응답 형식은 서버 실행 후 Swagger(`http://localhost:8081/swagger-ui.html`)에서 확인합니다.

<details>
<summary><b>회원 및 인증</b></summary>

| 메서드 | 경로 | 기능 | 필요한 인증 | 허용 역할 |
| --- | --- | --- | --- | --- |
| POST | `/member` | Admin 계정 가입 | 없음 | 제한 없음 |
| POST | `/login` | 1차 로그인 후 mfaToken 반환 및 이메일 인증 코드 발송 | 아이디·비밀번호 | 제한 없음 |
| POST | `/email-verify` | MFA 계정의 이메일 코드 확인 후 로그인 토큰 발급 | mfaToken + 이메일 인증 코드 | 제한 없음 |
| POST | `/resend-code` | MFA 계정의 이메일로 인증 코드 재발송 | mfaToken | 제한 없음 |
| POST | `/qr-register` | 로그인한 본인 계정의 OTP 키 등록 및 QR 반환 | JWT | 로그인한 사용자 |
| POST | `/qr-verify` | MFA 계정의 OTP 확인 후 로그인 토큰 발급 | mfaToken + 인증 앱의 6자리 OTP | 제한 없음 |
| POST | `/refresh` | Access Token 재발급 요청 | `refreshToken` 쿠키 | 제한 없음 |
| POST | `/logout` | 쿠키의 Refresh Token 폐기, 회원 FCM 연결 해제, 쿠키 삭제 후 204 응답 | Refresh Token 쿠키로 대상 확인 | 역할 제한 없음 |

</details>

<details>
<summary><b>공지 및 카테고리</b></summary>

| 메서드 | 경로 | 기능 | 필요한 인증 | 허용 역할 |
| --- | --- | --- | --- | --- |
| GET | `/notices` | 공지 목록 조회 | JWT | USER, MANAGER, ADMIN |
| GET | `/notice/{noticeId}` | 공지 상세 조회 | JWT | USER, MANAGER, ADMIN |
| POST | `/notice` | 공지 작성 | JWT | USER, MANAGER, ADMIN |
| PUT | `/notice` | 공지 수정 | JWT | USER, MANAGER, ADMIN |
| DELETE | `/notice/{noticeId}` | 공지 삭제 | JWT | USER, MANAGER, ADMIN |
| GET | `/categories` | 카테고리 목록 조회 | JWT | USER, MANAGER, ADMIN |
| POST | `/category` | 이미지와 함께 카테고리 생성 | JWT | MANAGER, ADMIN |
| DELETE | `/category/{categoryId}` | 카테고리 삭제 | JWT | MANAGER, ADMIN |

</details>

<details>
<summary><b>재고</b></summary>

| 메서드 | 경로 | 기능 | 필요한 인증 | 허용 역할 |
| --- | --- | --- | --- | --- |
| GET | `/inventories` | 재고 목록 조회 | JWT | MANAGER, ADMIN |
| GET | `/inventories/{inventory-name}` | 이름으로 재고 검색 | JWT | MANAGER, ADMIN |
| POST | `/inventories/parser` | 업로드한 엑셀 파일을 재고 목록으로 변환 | JWT | MANAGER, ADMIN |
| POST | `/inventories/bulk` | 재고 목록 일괄 저장 | JWT | MANAGER, ADMIN |
| GET | `/inventories/pdf` | 재고 목록 PDF 다운로드 | JWT | MANAGER, ADMIN |

</details>

<details>
<summary><b>푸시 알림 및 통계</b></summary>

| 메서드 | 경로 | 기능 | 필요한 인증 | 허용 역할 |
| --- | --- | --- | --- | --- |
| POST | `/fcm/token` | 익명 기기 등록 (요청의 userId는 무시) | 없음 | 제한 없음 |
| POST | `/push/all` | 등록된 모든 기기에 푸시 발송 | JWT | ADMIN |
| POST | `/push/user` | 지정한 사용자의 기기에 푸시 발송 | JWT | ADMIN |
| GET | `/daily/logs/{from-date}/{to-date}` | 기간별 일일 로그 통계 조회 | JWT | ADMIN |

</details>
