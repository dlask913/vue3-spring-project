<template>
  <div class="replies">
    <CommentItem
      v-for="reply in replies"
      :key="reply.id"
      :comment="reply"
      @update="content => editReply(reply, content)"
      @remove="removeReply(reply.id)"
    />
    <CommentForm label="답글을 남겨보세요" @save="saveReply" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import {
  createReply,
  deleteReply,
  getRepliesByComment,
  updateReply,
} from 'src/api/replies'
import { useStorageStore } from 'stores/app'
import CommentForm from './CommentForm.vue'
import CommentItem from './CommentItem.vue'

const props = defineProps({
  commentId: { type: [String, Number], required: true },
})
const emit = defineEmits(['update-reply-count'])

const storage = useStorageStore()
const replies = ref([])

const fetchReplies = async () => {
  try {
    const { data } = await getRepliesByComment(props.commentId)
    replies.value = data
    emit('update-reply-count', data.length)
  } catch (error) {
    console.error(error)
  }
}

const saveReply = async content => {
  try {
    await createReply({
      content,
      commentId: props.commentId,
      memberId: storage.getUserId,
    })
    fetchReplies()
  } catch (error) {
    console.error(error)
  }
}

const editReply = async (reply, content) => {
  try {
    await updateReply(reply.id, { ...reply, content })
    fetchReplies()
  } catch (error) {
    console.error(error)
  }
}

const removeReply = async id => {
  try {
    await deleteReply(id)
    fetchReplies()
  } catch (error) {
    console.error(error)
  }
}

onMounted(fetchReplies)
</script>

<style lang="scss" scoped>
.replies {
  margin: 0 0 20px 54px;
  padding: 4px 18px 18px;
  border-radius: 16px;
  background: #fafafb;
}

@media (max-width: $breakpoint-xs-max) {
  .replies {
    margin-left: 0;
  }
}
</style>
