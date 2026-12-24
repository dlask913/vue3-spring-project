import { defineConfig } from '#q-app/wrappers'

export default defineConfig(() => ({
  boot: ['axios', 'cookies'],

  css: [
    '~pretendard/dist/web/variable/pretendardvariable-dynamic-subset.css',
    'app.scss',
  ],

  build: {
    target: {
      browser: ['es2022', 'firefox115', 'chrome115', 'safari14'],
      node: 'node20',
    },
    vueRouterMode: 'history',
    // Dockerfile.nginx, deploy.sh가 dist를 바로 사용하므로 기본값(dist/spa) 대신 고정
    distDir: 'dist',
  },

  devServer: {
    port: 5173, // 백엔드 CORS 허용 목록에 등록된 포트
    open: false,
  },

  framework: {
    iconSet: 'svg-material-symbols-rounded',
    lang: 'ko-KR',
    plugins: ['Notify', 'Dialog'],
    config: {
      notify: { position: 'top', timeout: 3000 },
    },
  },

  animations: [],
}))
