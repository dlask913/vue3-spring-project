<template>
  <section>
    <h2 class="title-md q-mb-md">댓글 {{ comments.length }}</h2>
    <CommentForm @save="saveComment" />

    <div v-for="comment in comments" :key="comment.id" class="thread">
      <CommentItem
        :comment="comment"
        @update="content => editComment(comment, content)"
        @remove="removeComment(comment.id)"
      >
        <HeartIcon :comment-id="comment.id" />
        <q-btn
          flat
          dense
          :label="`답글 ${comment.replyCount ?? 0}`"
          :aria-expanded="openedId === comment.id"
          @click="openedId = openedId === comment.id ? null : comment.id"
        />
      </CommentItem>
      <ReplyList
        v-if="openedId === comment.id"
        :comment-id="comment.id"
        @update-reply-count="count => (comment.replyCount = count)"
      />
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import {
  createComment,
  deleteComment,
  getCommentsByNoticeId,
  updateComment,
} from 'src/api/comments'
import { useStorageStore, useToastStore } from 'stores/app'
import CommentForm from './CommentForm.vue'
import CommentItem from './CommentItem.vue'
import HeartIcon from './HeartIcon.vue'
import ReplyList from './ReplyList.vue'

const props = defineProps({
  noticeId: { type: [String, Number], required: true },
})

const storage = useStorageStore()
const toast = useToastStore()
const comments = ref([])
const openedId = ref(null) // 답글을 펼친 댓글

const fetchComments = async () => {
  try {
    const { data } = await getCommentsByNoticeId(props.noticeId)
    comments.value = data
  } catch (error) {
    console.error(error)
  }
}

const saveComment = async content => {
  try {
    await createComment({
      content,
      noticeId: props.noticeId,
      memberId: storage.getUserId,
    })
    fetchComments()
  } catch (error) {
    console.error(error)
  }
}

const editComment = async (comment, content) => {
  try {
    await updateComment(comment.id, { id: comment.id, content })
    fetchComments()
  } catch (error) {
    console.error(error)
  }
}

const removeComment = async id => {
  try {
    await deleteComment(id)
    fetchComments()
    toast.setToast('댓글 삭제 완료!')
  } catch (error) {
    console.error(error)
  }
}

onMounted(fetchComments)
</script>

<style lang="scss" scoped>
.thread {
  border-bottom: 1px solid var(--line);
}
</style>
