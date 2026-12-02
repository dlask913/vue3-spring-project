import assert from 'node:assert/strict';
import test from 'node:test';
import { createPinia } from 'pinia';
import { useMfaStore } from '../src/stores/mfa.js';

test('같은 앱에서는 MFA 대기 토큰을 공유하고 새 앱에서는 복원하지 않는다', () => {
  const pinia = createPinia();
  const store = useMfaStore(pinia);
  store.start('pending-token');
  assert.equal(useMfaStore(pinia).mfaToken, 'pending-token');
  assert.equal(useMfaStore(createPinia()).mfaToken, null);
});

test('인증 완료 시 대기 토큰을 비우고 잘못된 응답으로는 대기 상태를 만들지 않는다', () => {
  const store = useMfaStore(createPinia());
  store.start('pending-token');
  store.clear();
  assert.equal(store.mfaToken, null);
  for (const token of [null, undefined, '', ' ']) {
    assert.throws(() => store.start(token));
    assert.equal(store.mfaToken, null);
  }
});
