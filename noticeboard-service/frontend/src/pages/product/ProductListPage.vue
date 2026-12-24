<template>
  <q-page>
    <section v-if="featured" class="hero">
      <div class="wrap hero__inner">
        <div class="hero__text">
          <span class="hero__badge">{{
            deadlineLabel(daysLeft(featured.deadline))
          }}</span>
          <h1 class="hero__title">{{ featured.title }}</h1>
          <p class="hero__price">
            현재가 <strong>{{ won(featured.standardPrice) }}</strong>
          </p>
          <q-btn
            unelevated
            rounded
            color="dark"
            size="16px"
            label="입찰하러 가기"
            :to="{ name: 'ProductDetails', params: { id: featured.id } }"
          />
        </div>
        <img
          class="hero__image"
          :src="hostUrl(featured.imgUrl)"
          :alt="featured.title"
        />
      </div>
    </section>

    <section class="wrap section stack">
      <SearchBar
        :options="searchOptions"
        placeholder="찾는 상품이 있나요?"
        @search="onSearch"
      />

      <div class="row q-gutter-sm">
        <q-btn
          v-for="name in categoryNames"
          :key="name"
          rounded
          :unelevated="name === category"
          :outline="name !== category"
          color="dark"
          :label="name"
          :aria-pressed="name === category"
          @click="category = name"
        />
      </div>

      <div class="row items-center justify-between q-mt-md">
        <h2 class="title-md">
          {{ category === ALL ? '지금 올라온 상품' : category }}
          <span class="count">{{ visible.length }}개</span>
        </h2>
        <q-select
          v-model="sort"
          :options="sortOptions"
          emit-value
          map-options
          borderless
          dense
          aria-label="정렬"
        />
      </div>

      <div v-if="loading" class="product-grid" aria-busy="true">
        <q-skeleton v-for="n in 8" :key="n" class="skeleton" />
      </div>
      <p v-else-if="failed" class="empty">
        상품을 불러오지 못했어요. 잠시 후 다시 시도해주세요.
      </p>
      <p v-else-if="!visible.length" class="empty">
        조건에 맞는 상품이 없어요. 다른 검색어나 카테고리를 골라보세요.
      </p>
      <div v-else class="product-grid">
        <ProductCard
          v-for="product in visible"
          :key="product.id"
          :product="product"
        />
      </div>
    </section>
  </q-page>
</template>

<script setup>
import { computed, ref } from 'vue'
import { getCategories, getProductsByKeyword } from 'src/api/products'
import { daysLeft, deadlineLabel, hostUrl, won } from 'src/utils/format'
import ProductCard from 'components/product/ProductCard.vue'
import SearchBar from 'components/common/SearchBar.vue'

const ALL = '전체'

const searchOptions = [
  { value: 'title', label: '제목' },
  { value: 'content', label: '내용' },
]
const sortOptions = [
  { value: 'latest', label: '최신순' },
  { value: 'deadline', label: '마감 임박순' },
  { value: 'price', label: '낮은 가격순' },
]

const products = ref([]) // 서버가 최신 등록순으로 내려준다
const categories = ref([])
const category = ref(ALL)
const sort = ref('latest')
const featured = ref(null)
const loading = ref(true)
const failed = ref(false)

const categoryNames = computed(() => [
  ALL,
  ...categories.value.map(({ name }) => name),
])

// 마감이 지났거나 마감일이 없는 상품은 뒤로 보낸다
const deadlineOrder = product => {
  const days = daysLeft(product.deadline)
  return days === null || days < 0 ? Infinity : days
}
const compare = (a, b) => (a === b ? 0 : a - b)
const byDeadline = (a, b) => compare(deadlineOrder(a), deadlineOrder(b))

const visible = computed(() => {
  const list = products.value.filter(
    product => category.value === ALL || product.category === category.value,
  )
  if (sort.value === 'deadline') return list.sort(byDeadline)
  if (sort.value === 'price')
    return list.sort((a, b) => a.standardPrice - b.standardPrice)
  return list
})

const fetchProducts = async (option = 'title', value = '') => {
  loading.value = true
  failed.value = false
  try {
    const { data } = await getProductsByKeyword(
      option,
      value,
      'post_date',
      'desc',
    )
    products.value = data
  } catch (error) {
    console.error(error)
    products.value = []
    failed.value = true
  } finally {
    loading.value = false
  }
}

const onSearch = (option, value) => fetchProducts(option, value)

const fetchCategories = async () => {
  try {
    const { data } = await getCategories()
    categories.value = data
  } catch (error) {
    console.error(error)
  }
}

const init = async () => {
  fetchCategories()
  await fetchProducts()
  const [closest] = [...products.value].sort(byDeadline)
  if (closest && deadlineOrder(closest) !== Infinity) featured.value = closest
}

init()
</script>

<style lang="scss" scoped>
.hero {
  background: $secondary;

  &__inner {
    display: flex;
    align-items: center;
    gap: 48px;
    padding-top: 40px;
    padding-bottom: 40px;
  }

  &__text {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }

  &__badge {
    padding: 5px 14px;
    border-radius: 999px;
    background: $primary;
    color: #fff;
    font-size: 15px;
    font-weight: 700;
  }

  &__title {
    margin: 0;
    font-size: 52px;
    font-weight: 800;
    line-height: 1.15;
    letter-spacing: -0.04em;
  }

  &__price {
    margin: 0 0 10px;
    font-size: 17px;

    strong {
      margin-left: 6px;
      font-size: 26px;
      font-weight: 800;
    }
  }

  &__image {
    width: 380px;
    max-width: 42%;
    aspect-ratio: 1;
    object-fit: cover;
    border-radius: 28px;
  }
}

.count {
  color: var(--sub);
  font-size: 18px;
  font-weight: 500;
}

.skeleton {
  height: auto;
  aspect-ratio: 1;
  border-radius: 20px;
}

@media (max-width: $breakpoint-xs-max) {
  .hero__inner {
    flex-direction: column;
    align-items: stretch;
    gap: 24px;
    padding-top: 32px;
    padding-bottom: 28px;
  }

  .hero__title {
    font-size: 34px;
  }

  .hero__image {
    width: 100%;
    max-width: none;
    aspect-ratio: 4 / 3;
  }
}
</style>
