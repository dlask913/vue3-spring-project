<template>
  <q-btn
    flat
    dense
    :icon="isLike ? symRoundedFavoriteFill : symRoundedFavorite"
    :text-color="isLike ? 'primary' : undefined"
    :label="heartCnt"
    aria-label="좋아요"
    :aria-pressed="isLike"
    @click="toggleHeart"
  />
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { symRoundedFavorite } from '@quasar/extras/material-symbols-rounded'
import { matFavorite as symRoundedFavoriteFill } from '@quasar/extras/material-icons'
import { getHeartStatus, saveHeart, removeHeart } from 'src/api/hearts'
import { useStorageStore, useToastStore } from 'stores/app'

const props = defineProps({
  commentId: {
    type: Number,
    required: true,
  },
})

const storage = useStorageStore()
const toast = useToastStore()

const isLike = ref(false)
const heartId = ref(0)
const heartCnt = ref(0)

const toggleHeart = async () => {
  if (!storage.isLogin) {
    toast.setToast('로그인한 사용자만 좋아요를 누를 수 있습니다.', 'danger')
    return
  }
  try {
    if (!isLike.value) {
      const request = {
        memberId: storage.getUserId,
        commentId: props.commentId,
      }
      await saveHeart(request)
    } else {
      await removeHeart(heartId.value)
      isLike.value = false
    }
    await fetchHeartStatus()
  } catch (error) {
    console.error(error)
  }
}

const fetchHeartStatus = async () => {
  try {
    const { data } = await getHeartStatus(storage.getUserId, props.commentId)
    if (data) {
      if (storage.getUserId == data.memberId) {
        isLike.value = true
      }
      heartId.value = data.id
      heartCnt.value = data.cnt
    } else {
      isLike.value = false
    }
  } catch (error) {
    console.error(error)
  }
}

onMounted(fetchHeartStatus)
</script>
