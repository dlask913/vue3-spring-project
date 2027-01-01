## noticeboard-admin frontend

경매마켓 관리자 시스템의 프론트엔드

### 기술 스택

- Vue 3, Quasar CLI (Vite)
- Pinia, Vue Router, Axios
- Firebase Cloud Messaging, ApexCharts

### 실행

```sh
npm install
npm run dev      # http://localhost:9000
npm run build    # dist/spa/ 에 생성
npm run lint
```

- [관리자 백엔드](../backend/README.md)가 `http://localhost:8081`에서 실행 중이어야 합니다.

### 환경 변수

| 변수 | 용도 |
| --- | --- |
| `FILE_SERVER_URL` | 재고 엑셀 양식을 내려받을 서버 주소 |
| `VITE_FIREBASE_VAPID_KEY` | 푸시 알림용 웹 푸시 공개 키 |

`VITE_` 변수는 브라우저에 노출될 수 있으므로 비밀 키를 넣지 않습니다.

### 구조

```text
src/
  api/          토큰 갱신 처리
  boot/         axios, Firebase, 차트 설정
  components/   공통 부품
  composables/  2차 인증 공통 로직
  layouts/      공통 레이아웃
  pages/        화면 (auth, member, notice, product, statistics)
  router/       경로와 접근 권한
  stores/       로그인, 2차 인증, 알림 상태
```

### 테스트

```sh
npm test
```
