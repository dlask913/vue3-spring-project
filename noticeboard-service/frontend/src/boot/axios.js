import { defineBoot } from '#q-app/wrappers'
import axios from 'axios'
import { useToastStore, useStorageStore } from 'stores/app'

// Axios 인스턴스 생성
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10000, // 요청 타임아웃 설정
  withCredentials: true, // 쿠키를 포함한 요청 허용
})

export default defineBoot(({ router, store }) => {
  const storage = useStorageStore(store)
  const toast = useToastStore(store)

  // 인증 처리를 위한 요청 인터셉터
  api.interceptors.request.use(config => {
    if (config.needsAuth && storage.getToken) {
      config.headers.Authorization = `Bearer ${storage.getToken}`
    }
    return config
  })

  // 예외 처리를 위한 응답 인터셉터
  api.interceptors.response.use(
    response => response,
    error => {
      if (error.response) {
        const { status, data } = error.response
        // 오류 본문은 { message } 또는 문자열이며, 비어 있을 수도 있다
        const message =
          data?.message ||
          (typeof data === 'string' && data) ||
          '요청을 처리하지 못했습니다.'

        if (status === 401) {
          // 토큰 만료
          toast.setToast(
            '세션이 만료되었습니다. 다시 로그인해주세요.',
            'danger',
          )
          storage.logout()
          router.push('/')
        } else if (status === 400) {
          // 유효성 검증 실패
          toast.setToast(message, 'danger')
        } else if (status === 403) {
          // 권한 없음
          toast.setToast('접근 권한이 없습니다.', 'danger')
        } else {
          // 기타 서버 에러
          toast.setToast(`에러 발생: ${message}`, 'danger')
        }
      } else if (error.request) {
        // 요청이 전송되었으나 응답이 없음
        toast.setToast(
          '서버로부터 응답이 없습니다. 잠시 후 다시 시도해주세요.',
          'danger',
        )
      } else {
        // 기타 에러
        toast.setToast(`에러 발생: ${error.message}`, 'danger')
      }
      return Promise.reject(error)
    },
  )
})

export { api }
