<template>
  <form class="search" role="search" @submit.prevent="submit">
    <q-select
      v-model="option"
      :options="options"
      emit-value
      map-options
      borderless
      aria-label="검색 기준"
      class="search__option"
    />
    <q-input
      v-model="value"
      type="search"
      borderless
      :placeholder="placeholder"
      aria-label="검색어"
      class="col"
    />
    <q-btn
      type="submit"
      flat
      round
      :icon="symRoundedSearch"
      aria-label="검색"
    />
  </form>
</template>

<script setup>
import { ref } from 'vue'
import { symRoundedSearch } from '@quasar/extras/material-symbols-rounded'

const props = defineProps({
  options: { type: Array, required: true },
  placeholder: { type: String, default: '검색어를 입력하세요' },
})
const emit = defineEmits(['search'])

const option = ref(props.options[0].value)
const value = ref('')

const submit = () => emit('search', option.value, value.value.trim())
</script>

<style lang="scss" scoped>
.search {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 10px 0 18px;
  border-radius: 16px;
  background: var(--fill);

  &__option {
    min-width: 72px;
    font-weight: 700;
  }
}
</style>
