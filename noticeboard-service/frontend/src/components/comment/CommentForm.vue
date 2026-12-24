<template>
  <form class="stack" @submit.prevent="onSave">
    <q-input
      v-model="content"
      outlined
      type="textarea"
      rows="3"
      :label="label"
      :error="!!valueError"
      :error-message="valueError"
      hide-bottom-space
      @update:model-value="valueError = ''"
    />
    <q-btn
      type="submit"
      unelevated
      color="dark"
      label="등록"
      class="self-end"
    />
  </form>
</template>

<script setup>
import { ref } from 'vue'
import { useStorageStore, useToastStore } from 'stores/app'

defineProps({
  label: { type: String, default: '댓글을 남겨보세요' },
})
const emit = defineEmits(['save'])

const storage = useStorageStore()
const toast = useToastStore()

const content = ref('')
const valueError = ref('')

const onSave = () => {
  if (!content.value.trim()) {
    valueError.value = '내용을 입력해주세요'
    return
  }
  if (!storage.isLogin) {
    toast.setToast('로그인을 한 사용자만 댓글을 작성할 수 있습니다.', 'danger')
    return
  }
  emit('save', content.value)
  content.value = ''
}
</script>
