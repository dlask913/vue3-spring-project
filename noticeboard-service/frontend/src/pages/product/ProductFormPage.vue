<template>
  <q-page class="wrap section form">
    <h1 class="title-lg">상품 등록</h1>

    <q-form class="form__grid" greedy @submit="onSaveProduct">
      <ImageUploader
        :image-url="hostUrl('/image/productDefaultImg.jpg')"
        label="상품 사진 선택"
        @file-changed="onFileChanged"
      />

      <div class="stack">
        <q-input
          v-model="form.title"
          outlined
          label="제목"
          maxlength="255"
          lazy-rules
          :rules="[required('상품 이름은 필수 값입니다.')]"
        />
        <q-select
          v-model="form.category"
          outlined
          label="카테고리"
          :options="categories"
          option-value="name"
          option-label="name"
          emit-value
          map-options
          lazy-rules
          :rules="[required('카테고리를 선택해주세요.')]"
        />
        <q-input
          v-model.number="form.standardPrice"
          outlined
          type="number"
          inputmode="numeric"
          label="최소 금액"
          suffix="원"
          lazy-rules
          :rules="[value => value > 0 || '가격은 필수 값입니다.']"
        />
        <q-input
          v-model="form.deadline"
          outlined
          type="date"
          label="마감 기한"
          stack-label
          lazy-rules
          :rules="[
            required('마감 기한은 필수 값입니다.'),
            value => daysLeft(value) >= 0 || '오늘 이후 날짜를 선택해주세요.',
          ]"
        />
        <q-input
          v-model="form.content"
          outlined
          type="textarea"
          label="내용"
          maxlength="255"
          counter
          lazy-rules
          :rules="[required('상품 설명은 필수 값입니다.')]"
        />
        <q-btn
          class="btn-lg"
          type="submit"
          unelevated
          color="primary"
          label="등록하기"
          :loading="saving"
        />
      </div>
    </q-form>
  </q-page>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { createProduct, getCategories } from 'src/api/products'
import { daysLeft, hostUrl } from 'src/utils/format'
import { required } from 'src/utils/rules'
import { useStorageStore, useToastStore } from 'stores/app'
import ImageUploader from 'components/common/ImageUploader.vue'

const router = useRouter()
const storage = useStorageStore()
const toast = useToastStore()

const form = ref({
  title: '',
  content: '',
  category: '',
  standardPrice: null,
  deadline: '',
})
const productImg = ref(null)
const categories = ref([])
const saving = ref(false)

const onFileChanged = file => {
  productImg.value = file
}

const onSaveProduct = async () => {
  saving.value = true
  try {
    await createProduct(
      { ...form.value, ownerId: storage.getUserId },
      productImg,
    )
    toast.setToast('상품 등록 완료!')
    router.push('/product')
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}

const fetchCategories = async () => {
  try {
    const { data } = await getCategories()
    categories.value = data
  } catch (error) {
    console.error(error)
  }
}

fetchCategories()
</script>

<style lang="scss" scoped>
.form {
  max-width: 960px;

  &__grid {
    display: grid;
    grid-template-columns: 300px minmax(0, 1fr);
    gap: 48px;
    align-items: start;
    margin-top: 32px;
  }
}

@media (max-width: 799px) {
  .form__grid {
    grid-template-columns: minmax(0, 1fr);
    gap: 28px;
  }
}
</style>
