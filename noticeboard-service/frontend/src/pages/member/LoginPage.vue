<template>
  <q-page class="wrap wrap--form section">
    <h1 class="title-lg q-mb-lg">로그인</h1>
    <q-form class="stack" greedy @submit="onLogin">
      <q-input
        v-model="login.email"
        outlined
        type="email"
        autocomplete="email"
        label="이메일"
        lazy-rules
        :rules="[required('이메일을 입력해주세요.')]"
      />
      <q-input
        v-model="login.password"
        outlined
        type="password"
        autocomplete="current-password"
        label="비밀번호"
        lazy-rules
        :rules="[required('비밀번호를 입력해주세요.')]"
      />
      <div ref="captchaContainer" class="flex flex-center" />
      <q-btn
        class="btn-lg"
        type="submit"
        unelevated
        color="primary"
        label="로그인"
        :loading="loading"
      />
      <q-btn
        flat
        color="dark"
        label="아직 회원이 아니신가요? 회원가입"
        :to="{ name: 'RegisterForm' }"
      />
    </q-form>
  </q-page>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useCookies } from 'vue3-cookies'
import { loginMember } from 'src/api/users'
import { required } from 'src/utils/rules'
import { useStorageStore, useToastStore } from 'stores/app'

const toast = useToastStore()
const router = useRouter()
const { cookies } = useCookies()
const storage = useStorageStore()
const login = ref({ email: '', password: '' })
const loading = ref(false)

const siteKey = import.meta.env.VITE_CAPTCHA_SITE_KEY
const captchaToken = ref(null)
const captchaContainer = ref(null)
let widgetId = null // 캡차 인스턴스 ID 저장
let captchaTimer = null

const renderCaptcha = () => {
  if (window.grecaptcha?.render) {
    widgetId = window.grecaptcha.render(captchaContainer.value, {
      sitekey: siteKey,
      callback: token => {
        captchaToken.value = token
      },
      'expired-callback': () => {
        captchaToken.value = null
      },
    })
  } else {
    // 스크립트 로딩 대기
    captchaTimer = setTimeout(renderCaptcha, 100)
  }
}

onMounted(renderCaptcha)

// SPA 환경에서 메모리 누수 및 중복 렌더링 방지
onBeforeUnmount(() => {
  clearTimeout(captchaTimer)
  if (widgetId !== null && window.grecaptcha) {
    window.grecaptcha.reset(widgetId)
  }
})

const onLogin = async () => {
  loading.value = true
  try {
    const { data } = await loginMember({
      ...login.value,
      captchaToken: captchaToken.value,
    })
    cookies.set('userId', data.memberId) // 쿠키에 userId 저장
    cookies.set('token', data.accessToken) // 쿠키에 토큰 저장
    storage.login(data.memberId, data.accessToken) // store 에 userId / 토큰 저장

    toast.setToast('로그인 완료')
    router.push('/')
  } catch (error) {
    console.error(error)
    // 캡차 토큰은 한 번만 쓸 수 있으므로 실패하면 다시 받는다
    if (widgetId !== null) {
      window.grecaptcha.reset(widgetId)
      captchaToken.value = null
    }
  } finally {
    loading.value = false
  }
}
</script>
