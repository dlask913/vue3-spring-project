<template>
  <q-dialog v-model="open">
    <q-card class="dialog">
      <div class="row items-center justify-between">
        <h2 class="title-md">주소 찾기</h2>
        <q-btn
          v-close-popup
          flat
          round
          :icon="symRoundedClose"
          aria-label="닫기"
        />
      </div>
      <form
        class="row no-wrap items-center q-gutter-x-sm"
        @submit.prevent="onSearch"
      >
        <q-input
          v-model="query"
          outlined
          autofocus
          class="col"
          label="동, 도로명, 건물 이름"
        />
        <q-btn
          type="submit"
          unelevated
          color="dark"
          label="검색"
          :loading="loading"
        />
      </form>

      <div class="dialog__list">
        <button
          v-for="place in places"
          :key="place.place_url"
          type="button"
          class="row-item"
          @click="select(place)"
        >
          <strong>{{ place.place_name }}</strong>
          <span class="block text-sub">{{ place.address_name }}</span>
        </button>
        <p v-if="searched && !places.length" class="empty">
          검색 결과가 없어요.
        </p>
      </div>

      <q-pagination
        v-if="pageCount > 1"
        :model-value="page"
        :max="pageCount"
        :max-pages="5"
        direction-links
        color="dark"
        class="self-center"
        @update:model-value="search"
      />
    </q-card>
  </q-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { symRoundedClose } from '@quasar/extras/material-symbols-rounded'
import { searchAddressByKakao } from 'src/api/users'

const LIMIT = 10

const open = defineModel({ type: Boolean, default: false })
const emit = defineEmits(['select'])

const query = ref('')
const places = ref([])
const page = ref(1)
const totalCount = ref(0)
const loading = ref(false)
const searched = ref(false)

const pageCount = computed(() => Math.ceil(totalCount.value / LIMIT))

const search = async target => {
  loading.value = true
  try {
    const { data } = await searchAddressByKakao(
      query.value.trim(),
      target,
      LIMIT,
    )
    page.value = target
    places.value = data.documents
    totalCount.value = data.totalCount
    searched.value = true
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const onSearch = () => {
  if (query.value.trim()) search(1)
}

const select = place => {
  emit('select', place)
  open.value = false
}
</script>

<style lang="scss" scoped>
.dialog {
  display: flex;
  flex-direction: column;
  gap: 16px;
  width: 480px;
  padding: 24px;

  &__list {
    max-height: 45vh;
    overflow-y: auto;
  }
}
</style>
