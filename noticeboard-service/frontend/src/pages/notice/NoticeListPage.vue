<template>
  <q-page class="wrap section stack">
    <div class="row items-center justify-between">
      <h1 class="title-lg">게시판</h1>
      <q-btn
        v-if="storage.isLogin"
        unelevated
        rounded
        color="dark"
        label="새 글 작성"
        :to="{ name: 'NoticeForm' }"
      />
    </div>

    <SearchBar
      :options="searchOptions"
      placeholder="게시글을 찾아보세요"
      @search="onSearch"
    />

    <div class="row justify-end">
      <q-select
        v-model="sort"
        :options="sortOptions"
        borderless
        dense
        aria-label="정렬"
        @update:model-value="goToPage(1)"
      />
    </div>

    <div class="list">
      <router-link
        v-for="notice in notices"
        :key="notice.id"
        class="row-item"
        :to="{ name: 'NoticeDetails', params: { id: notice.id } }"
      >
        <span class="list__title">
          {{ notice.title }}
          <q-badge
            v-if="isNew(notice.postDate)"
            color="secondary"
            text-color="dark"
            label="NEW"
          />
          <q-badge v-if="isHot(notice.viewCount)" color="primary" label="HOT" />
        </span>
        <span class="list__meta"
          >{{ notice.username }} · {{ dateTime(notice.postDate) }} · 조회
          {{ notice.viewCount }}</span
        >
      </router-link>
      <p v-if="loaded && !notices.length" class="empty">게시글이 없어요.</p>
    </div>

    <q-pagination
      v-if="pageCount > 1"
      :model-value="page"
      :max="pageCount"
      :max-pages="5"
      direction-links
      color="dark"
      class="self-center q-mt-md"
      @update:model-value="goToPage"
    />
  </q-page>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getNotices, getNoticesByKeyword } from 'src/api/notices'
import { dateTime } from 'src/utils/format'
import { useStorageStore } from 'stores/app'
import SearchBar from 'components/common/SearchBar.vue'

const LIMIT = 10

const searchOptions = [
  { value: 'title', label: '제목' },
  { value: 'username', label: '글쓴이' },
]
const sortOptions = [
  { label: '최신순', key: 'post_date', order: 'desc' },
  { label: '오래된순', key: 'post_date', order: 'asc' },
  { label: '조회순', key: 'view_count', order: 'desc' },
  { label: '제목순', key: 'title', order: 'asc' },
]

const storage = useStorageStore()
const notices = ref([])
const option = ref('title')
const keyword = ref('')
const sort = ref(sortOptions[0])
const page = ref(1)
const totalCount = ref(0)
const loaded = ref(false)

const pageCount = computed(() => Math.ceil(totalCount.value / LIMIT))

const fetchTotalCount = async () => {
  try {
    const { data } = await getNotices(option.value, keyword.value)
    totalCount.value = data.length
  } catch (error) {
    console.error(error)
  }
}

const goToPage = async target => {
  page.value = target
  try {
    const { data } = await getNoticesByKeyword(
      page.value,
      LIMIT,
      option.value,
      keyword.value,
      sort.value.key,
      sort.value.order,
    )
    notices.value = data
    loaded.value = true
  } catch (error) {
    console.error(error)
  }
}

const onSearch = (selected, value) => {
  option.value = selected
  keyword.value = value
  fetchTotalCount()
  goToPage(1)
}

// 24시간(1일) 이내일 경우 NEW 표시
const isNew = postDate =>
  Date.now() - new Date(postDate).getTime() <= 24 * 60 * 60 * 1000

const isHot = viewCount => viewCount >= 10 // todo: 기준값 다시 정하기.

onMounted(() => {
  fetchTotalCount()
  goToPage(1)
})
</script>

<style lang="scss" scoped>
.list {
  border-top: 2px solid var(--ink);

  &__title {
    display: block;
    font-size: 17px;
    font-weight: 600;
  }

  &__meta {
    color: var(--sub);
    font-size: 14px;
  }
}
</style>
