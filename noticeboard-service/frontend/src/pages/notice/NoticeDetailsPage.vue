<template>
  <q-page class="wrap wrap--narrow section">
    <template v-if="notice">
      <h1 class="title-lg">{{ notice.title }}</h1>
      <p class="meta">
        {{ notice.username }} · {{ dateTime(notice.postDate) }}
      </p>
      <p class="content text-pre">{{ notice.content }}</p>

      <div class="row justify-end q-gutter-x-sm q-mb-xl">
        <q-btn outline color="dark" label="목록" :to="{ name: 'NoticeList' }" />
        <template v-if="isEditable">
          <q-btn
            unelevated
            color="dark"
            label="수정"
            :to="{ name: 'NoticeEdit', params: { id: noticeId } }"
          />
          <q-btn flat color="negative" label="삭제" @click="onDelete" />
        </template>
      </div>

      <CommentList :notice-id="noticeId" />
    </template>
  </q-page>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useQuasar } from 'quasar'
import { deleteNotice, getNoticeById } from 'src/api/notices'
import { dateTime } from 'src/utils/format'
import { useStorageStore, useToastStore } from 'stores/app'
import CommentList from 'components/comment/CommentList.vue'

const $q = useQuasar()
const route = useRoute()
const router = useRouter()
const storage = useStorageStore()
const toast = useToastStore()

const noticeId = route.params.id
const notice = ref(null)

const isEditable = computed(
  () => storage.isLogin && storage.getUserId == notice.value.memberId,
)

const fetchNotice = async () => {
  try {
    const { data } = await getNoticeById(noticeId)
    notice.value = data
  } catch (error) {
    console.error(error)
  }
}

const onDelete = () => {
  $q.dialog({
    title: '게시글 삭제',
    message: '이 게시글을 삭제할까요?',
    ok: { label: '삭제', color: 'negative', unelevated: true },
    cancel: { label: '취소', color: 'dark', flat: true },
  }).onOk(async () => {
    try {
      await deleteNotice(noticeId)
      toast.setToast('게시글이 삭제되었습니다.')
      router.push('/post')
    } catch (error) {
      console.error(error)
    }
  })
}

onMounted(fetchNotice)
</script>

<style lang="scss" scoped>
.meta {
  margin: 8px 0 0;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--line);
  color: var(--sub);
}

.content {
  min-height: 200px;
  margin: 28px 0;
  font-size: 17px;
  line-height: 1.75;
}
</style>
