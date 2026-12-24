<template>
  <q-layout view="hHh lpR fFf">
    <q-header class="bg-white text-dark header">
      <div class="wrap row items-center no-wrap header__bar">
        <router-link :to="{ name: 'ProductList' }" class="header__logo"
          >경매마켓</router-link
        >

        <nav class="gt-xs row q-gutter-x-lg q-ml-md" aria-label="주 메뉴">
          <router-link :to="{ name: 'ProductList' }" class="header__link"
            >상품</router-link
          >
          <router-link :to="{ name: 'NoticeList' }" class="header__link"
            >게시판</router-link
          >
        </nav>

        <q-space />

        <div class="row items-center no-wrap q-gutter-x-xs">
          <template v-if="storage.isLogin">
            <q-btn
              class="gt-xs"
              flat
              rounded
              label="마이페이지"
              :to="{ name: 'MyPage' }"
            />
            <q-btn flat rounded label="로그아웃" @click="onLogout" />
            <q-btn
              class="gt-xs"
              unelevated
              rounded
              color="dark"
              label="상품 등록"
              :to="{ name: 'ProductForm' }"
            />
          </template>
          <template v-else>
            <q-btn flat rounded label="로그인" :to="{ name: 'LoginForm' }" />
            <q-btn
              unelevated
              rounded
              color="dark"
              label="회원가입"
              :to="{ name: 'RegisterForm' }"
            />
          </template>
        </div>
      </div>
    </q-header>

    <q-page-container>
      <router-view :key="$route.path" />
      <footer class="footer">
        <div class="wrap row justify-between q-gutter-y-xs">
          <span>© 2024 Limnj Inc.</span>
          <span>spring boot &amp; vue3 toy project</span>
        </div>
      </footer>
    </q-page-container>

    <q-footer
      v-if="$q.screen.xs && !$route.meta.hideTabs"
      class="bg-white text-dark tabs"
    >
      <nav class="row" aria-label="하단 메뉴">
        <router-link
          v-for="tab in tabs"
          :key="tab.label"
          :to="{ name: tab.to }"
          class="tabs__item col"
        >
          <q-icon :name="tab.icon" size="24px" />
          {{ tab.label }}
        </router-link>
      </nav>
    </q-footer>
  </q-layout>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import {
  symRoundedAddCircle,
  symRoundedForum,
  symRoundedPerson,
  symRoundedStorefront,
} from '@quasar/extras/material-symbols-rounded'
import { useStorageStore } from 'stores/app'

const router = useRouter()
const storage = useStorageStore()

const tabs = computed(() => [
  { label: '상품', icon: symRoundedStorefront, to: 'ProductList' },
  ...(storage.isLogin
    ? [{ label: '등록', icon: symRoundedAddCircle, to: 'ProductForm' }]
    : []),
  { label: '게시판', icon: symRoundedForum, to: 'NoticeList' },
  storage.isLogin
    ? { label: '마이', icon: symRoundedPerson, to: 'MyPage' }
    : { label: '로그인', icon: symRoundedPerson, to: 'LoginForm' },
])

const onLogout = () => {
  storage.logout()
  router.push('/login')
}
</script>

<style lang="scss" scoped>
.header {
  border-bottom: 1px solid var(--line);

  &__bar {
    min-height: 68px;
  }

  &__logo {
    font-size: 22px;
    font-weight: 800;
    letter-spacing: -0.04em;
    text-decoration: none;
    white-space: nowrap;
  }

  &__link {
    padding: 12px 0;
    color: var(--sub);
    text-decoration: none;

    &.router-link-active {
      color: var(--ink);
      font-weight: 700;
    }
  }
}

.footer {
  padding: 32px 0;
  background: $dark;
  color: #c3c5cb;
  font-size: 14px;
}

.tabs {
  border-top: 1px solid var(--line);
  padding-bottom: env(safe-area-inset-bottom, 0);

  &__item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    min-height: 60px;
    color: var(--sub);
    font-size: 13px;
    font-weight: 700;
    text-decoration: none;

    &.router-link-exact-active {
      color: $primary;
    }
  }
}
</style>
