## noticeboard-service frontend

Vue 3와 Quasar CLI(Vite) 기반 경매와 게시판을 제공하는 서비스의 프론트엔드

### 기술 스택

- Vue 3, Quasar CLI (Vite)
- Pinia, Vue Router, Axios
- STOMP, SockJS (채팅)

### 실행

```sh
npm install
npm run dev      # http://localhost:5173
npm run build    # dist/ 에 생성
npm run lint
```

- 백엔드 CORS에 등록된 5173 포트를 사용
- `quasar`, `@quasar/app-vite`는 배포 환경의 Node 버전(Docker 20, Jenkins 18)에 맞춰 고정

### 환경 변수

| 변수 | 용도 |
| --- | --- |
| `VITE_API_BASE_URL` | API, 이미지, 웹소켓 주소 |
| `VITE_CAPTCHA_SITE_KEY` | reCAPTCHA 사이트 키 |

`VITE_` 변수는 브라우저에 노출될 수 있으므로 비밀 키를 넣지 않습니다.

### 구조

```text
src/
  boot/        axios, 쿠키 설정
  layouts/     헤더, 하단 탭, 푸터
  pages/       화면 (product, notice, member)
  components/  공통 부품
  css/         테마 색상과 전역 스타일
  stores/      로그인 상태, 알림
  api/         백엔드 호출
```

### 화면

예시 데이터로 캡처한 화면입니다.

#### 상품

| 목록 | 상세 · 입찰 | 등록 |
| --- | --- | --- |
| ![상품 목록](docs/screenshots/product-list.png) | ![상품 상세](docs/screenshots/product-details.png) | ![상품 등록](docs/screenshots/product-form.png) |

#### 게시판

| 목록 | 상세 · 댓글 · 답글 |
| --- | --- |
| ![게시판 목록](docs/screenshots/notice-list.png) | ![게시글 상세](docs/screenshots/notice-details.png) |

| 작성 | 수정 |
| --- | --- |
| ![게시글 작성](docs/screenshots/notice-form.png) | ![게시글 수정](docs/screenshots/notice-edit.png) |

#### 회원

| 로그인 | 회원가입 | 주소 찾기 |
| --- | --- | --- |
| ![로그인](docs/screenshots/login.png) | ![회원가입](docs/screenshots/register.png) | ![주소 찾기](docs/screenshots/address-search.png) |

#### 마이페이지

| 내 정보 | 내 상품 | 내 게시글 |
| --- | --- | --- |
| ![내 정보](docs/screenshots/my-page-info.png) | ![내 상품](docs/screenshots/my-page-products.png) | ![내 게시글](docs/screenshots/my-page-posts.png) |

| 내 댓글 | 메시지 | 채팅 |
| --- | --- | --- |
| ![내 댓글](docs/screenshots/my-page-comments.png) | ![메시지](docs/screenshots/my-page-messages.png) | ![채팅](docs/screenshots/chat.png) |

#### 없는 페이지

<img src="docs/screenshots/not-found.png" alt="없는 페이지 안내" width="420">

#### 모바일

| 상품 목록 | 상품 상세 | 게시판 | 마이페이지 | 채팅 |
| --- | --- | --- | --- | --- |
| ![모바일 상품 목록](docs/screenshots/mobile-product-list.png) | ![모바일 상품 상세](docs/screenshots/mobile-product-details.png) | ![모바일 게시판](docs/screenshots/mobile-notice-list.png) | ![모바일 마이페이지](docs/screenshots/mobile-my-page.png) | ![모바일 채팅](docs/screenshots/mobile-chat.png) |
