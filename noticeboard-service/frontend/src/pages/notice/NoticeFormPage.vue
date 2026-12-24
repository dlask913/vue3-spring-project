<template>
  <q-page class="wrap wrap--narrow section">
    <h1 class="title-lg q-mb-lg">
      {{ editing ? '게시글 수정' : '게시글 작성' }}
    </h1>
    <q-form class="stack" greedy @submit="onSaveNotice">
      <q-input
        v-model="form.title"
        outlined
        label="제목"
        lazy-rules
        :rules="[required('제목을 입력해주세요.')]"
      />
      <q-input
        v-model="form.content"
        outlined
        type="textarea"
        rows="12"
        label="내용"
        lazy-rules
        :rules="[required('내용을 입력해주세요.')]"
      />
      <div class="row justify-end q-gutter-x-sm">
        <q-btn flat color="dark" label="취소" :to="{ name: 'NoticeList' }" />
        <q-btn
          type="submit"
          unelevated
          color="primary"
          :label="editing ? '수정' : '저장'"
          :loading="saving"
        />
      </div>
    </q-form>
  </q-page>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createNotice, getNoticeById, updateNotice } from 'src/api/notices'
import { required } from 'src/utils/rules'
import { useStorageStore, useToastStore } from 'stores/app'

const props = defineProps({
  editing: { type: Boolean, default: false },
})

const route = useRoute()
const router = useRouter()
const storage = useStorageStore()
const toast = useToastStore()

const noticeId = route.params.id
const form = ref({ title: '', content: '' })
const saving = ref(false)

const onSaveNotice = async () => {
  saving.value = true
  try {
    const data = { ...form.value, memberId: storage.getUserId }
    if (props.editing) {
      await updateNotice(noticeId, data)
      toast.setToast('게시글 수정 완료!')
    } else {
      await createNotice(data)
      toast.setToast('게시글 저장 완료!')
    }
    router.push('/post')
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}

const fetchNotice = async () => {
  try {
    const { data } = await getNoticeById(noticeId)
    form.value = { title: data.title, content: data.content }
  } catch (error) {
    console.error(error)
  }
}

if (props.editing) fetchNotice()
</script>
