import { defineStore } from 'pinia';

// 2차 인증 대기 토큰은 URL이나 브라우저 저장소에 남기지 않는다.
export const useMfaStore = defineStore('mfa', {
  state: () => ({ mfaToken: null }),
  actions: {
    start(mfaToken) {
      if (typeof mfaToken !== 'string' || !mfaToken.trim()) {
        this.clear();
        throw new Error('2차 인증 대기 토큰이 없습니다.');
      }
      this.mfaToken = mfaToken;
    },
    clear() {
      this.mfaToken = null;
    },
  },
});
