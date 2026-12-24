<template>
  <div class="uploader" :class="{ 'uploader--round': round }">
    <img :src="preview || imageUrl" alt="선택한 이미지 미리보기" />
    <q-btn
      outline
      color="dark"
      :icon="symRoundedPhotoCamera"
      :label="label"
      @click="fileInput.click()"
    />
    <input
      ref="fileInput"
      type="file"
      accept="image/*"
      hidden
      @change="onFileChange"
    />
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { symRoundedPhotoCamera } from '@quasar/extras/material-symbols-rounded'

defineProps({
  imageUrl: { type: String, required: true },
  label: { type: String, default: '사진 변경' },
  round: { type: Boolean, default: false },
})
const emit = defineEmits(['file-changed'])

const preview = ref('')
const fileInput = ref(null)

const onFileChange = event => {
  const file = event.target.files[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = e => {
    preview.value = e.target.result
    emit('file-changed', file)
  }
  reader.readAsDataURL(file)
}
</script>

<style lang="scss" scoped>
.uploader {
  display: flex;
  flex-direction: column;
  gap: 14px;

  img {
    display: block;
    width: 100%;
    aspect-ratio: 1;
    object-fit: cover;
    border-radius: 24px;
    background: var(--fill);
  }

  &--round {
    align-items: center;

    img {
      width: 160px;
      border-radius: 50%;
    }
  }
}
</style>
