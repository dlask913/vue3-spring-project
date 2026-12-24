<template>
  <q-page class="wrap wrap--form section">
    <h1 class="title-lg q-mb-lg">회원가입</h1>
    <q-form class="stack" greedy @submit="onSave">
      <q-input
        v-model="member.email"
        outlined
        type="email"
        autocomplete="email"
        label="이메일"
        lazy-rules
        :rules="[required('이메일은 필수 값입니다.')]"
      />
      <q-input
        v-model="member.username"
        outlined
        autocomplete="name"
        label="이름"
        lazy-rules
        :rules="[required('이름은 필수 값입니다.')]"
      />
      <q-input
        v-model="member.password"
        outlined
        type="password"
        autocomplete="new-password"
        label="비밀번호"
        lazy-rules
        :rules="[required('비밀번호는 필수 값입니다.')]"
      />
      <q-input
        v-model="passwordConfirm"
        outlined
        type="password"
        autocomplete="new-password"
        label="비밀번호 확인"
        reactive-rules
        lazy-rules
        :rules="[
          value => value === member.password || '비밀번호가 일치하지 않습니다.',
        ]"
      />
      <div class="row q-gutter-x-sm no-wrap items-center">
        <q-input
          :model-value="member.address.addressName"
          outlined
          readonly
          class="col"
          label="주소 (선택)"
        />
        <q-btn
          outline
          color="dark"
          label="주소 찾기"
          @click="isAddressOpen = true"
        />
      </div>
      <q-btn
        class="btn-lg q-mt-md"
        type="submit"
        unelevated
        color="primary"
        label="가입하기"
        :loading="saving"
      />
    </q-form>

    <AddressDialog v-model="isAddressOpen" @select="onSelectAddress" />
  </q-page>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { createMember } from 'src/api/users'
import { required } from 'src/utils/rules'
import { useToastStore } from 'stores/app'
import AddressDialog from 'components/member/AddressDialog.vue'

const toast = useToastStore()
const router = useRouter()

const member = ref({ email: '', username: '', password: '', address: {} })
const passwordConfirm = ref('')
const isAddressOpen = ref(false)
const saving = ref(false)

const onSelectAddress = address => {
  // 카카오 응답은 x가 경도, y가 위도
  member.value.address = {
    addressName: address.address_name,
    roadAddressName: address.road_address_name,
    longitude: address.x,
    latitude: address.y,
  }
}

const onSave = async () => {
  saving.value = true
  try {
    await createMember(member.value)
    toast.setToast('회원가입 완료!')
    router.push('/login')
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}
</script>
