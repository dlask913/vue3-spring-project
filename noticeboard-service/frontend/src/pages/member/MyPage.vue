<template>
  <q-page class="wrap section">
    <h1 class="title-lg q-mb-md">마이페이지</h1>

    <q-tabs
      v-model="tab"
      align="left"
      no-caps
      active-color="dark"
      indicator-color="dark"
      class="text-sub tabs"
      outside-arrows
      mobile-arrows
    >
      <q-tab name="home" label="내 정보" />
      <q-tab name="products" label="내 상품" />
      <q-tab name="posts" label="내 게시글" />
      <q-tab name="comments" label="내 댓글" />
      <q-tab name="messages" label="메시지">
        <q-badge
          v-if="hasUnread"
          color="primary"
          class="unread"
          rounded
          aria-label="읽지 않은 메시지 있음"
        />
      </q-tab>
    </q-tabs>

    <q-tab-panels v-model="tab" animated class="q-mt-lg">
      <q-tab-panel name="home" class="q-px-none">
        <div v-if="member" class="profile">
          <ImageUploader
            round
            :image-url="hostUrl(member.imgUrl)"
            @file-changed="onFileChanged"
          />
          <q-form class="stack" @submit="onUpdateMember">
            <q-input
              :model-value="member.email"
              outlined
              readonly
              label="이메일"
            />
            <q-input
              v-model="member.username"
              outlined
              label="이름"
              lazy-rules
              :rules="[required('이름은 필수 값입니다.')]"
            />
            <q-input
              :model-value="member.address"
              outlined
              readonly
              label="주소"
            />
            <q-btn
              class="btn-lg"
              type="submit"
              unelevated
              color="primary"
              label="저장하기"
              :loading="saving"
            />
            <q-btn
              flat
              color="negative"
              class="self-start"
              label="회원탈퇴"
              @click="onQuit"
            />
          </q-form>
        </div>
      </q-tab-panel>

      <q-tab-panel name="products" class="q-px-none">
        <router-link
          v-for="product in products"
          :key="product.id"
          class="row-item"
          :to="{ name: 'ProductDetails', params: { id: product.id } }"
        >
          <strong>{{ product.title }}</strong>
          <span class="block ellipsis">{{ product.content }}</span>
          <span class="meta"
            >{{ product.category }} ·
            {{ dateOnly(product.postDate) }} 등록</span
          >
        </router-link>
        <p v-if="!products.length" class="empty">아직 등록한 상품이 없어요.</p>
      </q-tab-panel>

      <q-tab-panel name="posts" class="q-px-none">
        <router-link
          v-for="notice in notices"
          :key="notice.id"
          class="row-item"
          :to="{ name: 'NoticeDetails', params: { id: notice.id } }"
        >
          <strong>{{ notice.title }}</strong>
          <span class="block ellipsis">{{ notice.content }}</span>
          <span class="meta">{{ dateOnly(notice.postDate) }}</span>
        </router-link>
        <p v-if="!notices.length" class="empty">아직 작성한 게시글이 없어요.</p>
      </q-tab-panel>

      <q-tab-panel name="comments" class="q-px-none">
        <router-link
          v-for="comment in comments"
          :key="comment.id"
          class="row-item"
          :to="{ name: 'NoticeDetails', params: { id: comment.noticeId } }"
        >
          <span class="block">{{ comment.content }}</span>
          <span class="meta"
            >{{ dateOnly(comment.postDate) }} · 게시글 보기</span
          >
        </router-link>
        <p v-if="!comments.length" class="empty">아직 작성한 댓글이 없어요.</p>
      </q-tab-panel>

      <q-tab-panel name="messages" class="q-px-none">
        <button
          v-for="room in rooms"
          :key="room.id"
          type="button"
          class="row-item"
          @click="openRoom(room)"
        >
          <strong>{{ room.otherUsername }}</strong>
          <q-badge
            v-if="room.isRead !== 'Y'"
            color="primary"
            class="q-ml-sm"
            label="새 메시지"
          />
          <span class="block ellipsis text-sub">{{ room.latestMessage }}</span>
        </button>
        <p v-if="!rooms.length" class="empty">아직 주고받은 메시지가 없어요.</p>
      </q-tab-panel>
    </q-tab-panels>

    <ChatDialog v-if="selectedRoom" v-model="isRoomOpen" :room="selectedRoom" />
  </q-page>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useQuasar } from 'quasar'
import { deleteMember, getMemberById, updateMember } from 'src/api/users'
import { getNoticesByMember } from 'src/api/notices'
import { getCommentsByMember } from 'src/api/comments'
import { getRoomsByMemberId, updateReadStatus } from 'src/api/messages'
import { getProductsByMemberId } from 'src/api/products'
import { dateOnly, hostUrl } from 'src/utils/format'
import { required } from 'src/utils/rules'
import { useStorageStore, useToastStore } from 'stores/app'
import ChatDialog from 'components/member/ChatDialog.vue'
import ImageUploader from 'components/common/ImageUploader.vue'

const $q = useQuasar()
const router = useRouter()
const toast = useToastStore()
const storage = useStorageStore()

const tab = ref('home')
const member = ref(null)
const memberImg = ref(null)
const notices = ref([])
const products = ref([])
const comments = ref([])
const rooms = ref([]) // 내 채팅방들
const selectedRoom = ref(null)
const isRoomOpen = ref(false)
const saving = ref(false)

const hasUnread = computed(() => rooms.value.some(room => room.isRead !== 'Y'))

const fetchData = async () => {
  const userId = storage.getUserId
  try {
    const [memberRes, noticesRes, commentsRes, roomsRes, productsRes] =
      await Promise.all([
        getMemberById(userId),
        getNoticesByMember(),
        getCommentsByMember(),
        getRoomsByMemberId(userId),
        getProductsByMemberId(userId),
      ])
    member.value = memberRes.data
    notices.value = noticesRes.data
    products.value = productsRes.data
    comments.value = commentsRes.data
    rooms.value = roomsRes.data.map(room => {
      const isLower = room.lowerId == userId
      return {
        ...room,
        otherUserId: isLower ? room.higherId : room.lowerId, // 상대방 id
        otherUsername: isLower ? room.higherIdUsername : room.lowerIdUsername, // 상대방 username
      }
    })
  } catch (error) {
    console.error(error)
  }
}

const onFileChanged = file => {
  memberImg.value = file
}

const onUpdateMember = async () => {
  saving.value = true
  try {
    // 주소는 백엔드가 수정을 지원하지 않고, 문자열로 보내면 400이 되므로 제외한다
    const { id, email, username, password } = member.value
    await updateMember(id, { id, email, username, password }, memberImg)
    toast.setToast('정보 수정이 완료되었습니다.')
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}

const onQuit = () => {
  $q.dialog({
    title: '회원탈퇴',
    message: '정말 탈퇴하시겠습니까? 작성한 글과 상품도 함께 삭제됩니다.',
    ok: { label: '탈퇴하기', color: 'negative', unelevated: true },
    cancel: { label: '취소', color: 'dark', flat: true },
  }).onOk(async () => {
    try {
      await deleteMember(storage.getUserId)
      storage.logout()
      toast.setToast('회원 탈퇴 완료')
      router.push('/')
    } catch (error) {
      console.error(error)
    }
  })
}

const openRoom = async room => {
  selectedRoom.value = room
  isRoomOpen.value = true
  if (room.isRead === 'N') {
    try {
      await updateReadStatus(storage.getUserId, room.otherUserId) // room 내 상대방 메시지를 읽음 처리
      room.isRead = 'Y'
    } catch (error) {
      console.error(error)
    }
  }
}

onMounted(fetchData)
</script>

<style lang="scss" scoped>
.tabs {
  border-bottom: 1px solid var(--line);
}

.profile {
  display: grid;
  grid-template-columns: 240px minmax(0, 480px);
  gap: 48px;
  align-items: start;
}

.unread {
  position: absolute;
  top: 10px;
  right: -10px;
}

.meta {
  color: var(--sub);
  font-size: 14px;
}

@media (max-width: 799px) {
  .profile {
    grid-template-columns: minmax(0, 1fr);
    gap: 28px;
  }
}
</style>
