<template>
  <article class="comment">
    <img :src="hostUrl(comment.memberImgUrl)" alt="" class="comment__avatar" />
    <div class="comment__body">
      <div>
        <strong>{{ comment.username }}</strong>
        <span class="comment__date">{{ dateTime(comment.postDate) }}</span>
      </div>
      <form v-if="editing" class="stack q-mt-sm" @submit.prevent="onSave">
        <q-input
          v-model="draft"
          outlined
          autofocus
          type="textarea"
          rows="3"
          aria-label="댓글 수정"
        />
        <div class="row justify-end q-gutter-x-sm">
          <q-btn flat color="dark" label="취소" @click="editing = false" />
          <q-btn type="submit" unelevated color="dark" label="저장" />
        </div>
      </form>
      <p v-else class="comment__content text-pre">{{ comment.content }}</p>
      <div v-if="!editing" class="row items-center comment__actions">
        <slot />
        <template v-if="isMine">
          <q-btn flat dense label="수정" @click="onEdit" />
          <q-btn flat dense label="삭제" @click="emit('remove')" />
        </template>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed, ref } from 'vue'
import { dateTime, hostUrl } from 'src/utils/format'
import { useStorageStore } from 'stores/app'

const props = defineProps({
  comment: { type: Object, required: true },
})
const emit = defineEmits(['update', 'remove'])

const storage = useStorageStore()
const editing = ref(false)
const draft = ref('')

const isMine = computed(
  () => storage.isLogin && storage.getUserId == props.comment.memberId,
)

const onEdit = () => {
  draft.value = props.comment.content
  editing.value = true
}

const onSave = () => {
  if (!draft.value.trim()) return
  emit('update', draft.value)
  editing.value = false
}
</script>

<style lang="scss" scoped>
.comment {
  display: flex;
  gap: 14px;
  padding: 18px 0;

  &__avatar {
    flex: none;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    object-fit: cover;
    background: var(--fill);
  }

  &__body {
    flex: 1;
    min-width: 0;
  }

  &__date {
    margin-left: 8px;
    color: var(--sub);
    font-size: 14px;
  }

  &__content {
    margin: 4px 0 2px;
  }

  &__actions {
    gap: 4px 12px;
    color: var(--sub);
  }
}
</style>
