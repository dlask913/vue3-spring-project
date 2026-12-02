import { useRouter } from 'vue-router';
import { useMfaStore } from 'stores/mfa';
import { Notify } from 'quasar';

export function useMfaChallenge() {
  const router = useRouter();
  const mfaStore = useMfaStore();

  const handleMfaError = error => {
    if (error.response?.data?.errorCode !== 'MFA_TOKEN_INVALID') return false;
    mfaStore.clear();
    Notify.create({ type: 'negative', message: '인증 시간이 만료되었거나 이미 완료되었습니다. 다시 로그인해주세요.' });
    router.replace('/login');
    return true;
  };

  return { mfaStore, handleMfaError };
}
