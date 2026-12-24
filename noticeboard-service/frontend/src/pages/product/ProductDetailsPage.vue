<template>
  <q-page>
    <p v-if="failed" class="wrap empty">
      상품을 불러오지 못했어요. 삭제되었거나 잠시 연결이 어려운 상태입니다.
    </p>

    <div v-else-if="product" class="wrap section details">
      <div class="details__top">
        <img
          class="details__image"
          :src="hostUrl(product.imgUrl)"
          :alt="product.title"
        />

        <div class="details__side">
          <div>
            <span class="text-sub">{{ product.category }}</span>
            <h1 class="title-lg">{{ product.title }}</h1>
          </div>

          <div class="price">
            <div>
              <div class="text-sub">현재가</div>
              <div class="price__now">{{ won(currentPrice) }}</div>
              <div class="price__note">
                시작가 {{ won(product.standardPrice) }}
              </div>
            </div>
            <div class="text-right">
              <div class="price__deadline">{{ deadlineLabel(days) }}</div>
              <div class="price__note">
                {{ dateOnly(product.deadline) }}까지
              </div>
            </div>
          </div>

          <p v-if="isDeadlineOver" class="closed">
            마감된 상품이라 더 이상 입찰할 수 없어요.
          </p>
          <form v-else class="stack bid" @submit.prevent="onBid">
            <q-input
              :model-value="bidPrice ? bidPrice.toLocaleString('ko-KR') : ''"
              outlined
              inputmode="numeric"
              label="내 입찰가"
              stack-label
              suffix="원"
              input-class="bid__input"
              :error="!!bidError"
              :error-message="bidError"
              hint="현재가보다 높은 금액을 입력해 주세요."
              @update:model-value="setBidPrice"
            />
            <div class="row q-col-gutter-sm q-mt-sm">
              <div v-for="step in [1000, 5000, 10000]" :key="step" class="col">
                <q-btn
                  class="full-width"
                  unelevated
                  color="grey-2"
                  text-color="dark"
                  padding="10px 4px"
                  :label="`+${step.toLocaleString('ko-KR')}`"
                  @click="addBidPrice(step)"
                />
              </div>
            </div>
            <div class="bid__submit">
              <q-btn
                class="btn-lg full-width"
                type="submit"
                unelevated
                color="primary"
                :loading="bidding"
                :label="bidPrice ? `${won(bidPrice)}에 입찰하기` : '입찰하기'"
              />
            </div>
          </form>

          <template v-if="!isMine">
            <q-btn
              outline
              color="dark"
              label="판매자에게 메시지 보내기"
              :aria-expanded="isMessageOpen"
              @click="isMessageOpen = !isMessageOpen"
            />
            <q-slide-transition>
              <form
                v-if="isMessageOpen"
                class="stack"
                @submit.prevent="onSendMessage"
              >
                <q-input
                  v-model="message"
                  type="textarea"
                  outlined
                  rows="3"
                  label="메시지"
                  placeholder="상품 상태나 거래 방법을 물어보세요"
                />
                <q-btn
                  type="submit"
                  unelevated
                  color="dark"
                  label="보내기"
                  :loading="sending"
                />
              </form>
            </q-slide-transition>
          </template>
        </div>
      </div>

      <section class="details__content">
        <h2 class="title-md">상품 설명</h2>
        <p class="text-pre">{{ product.content }}</p>
        <span class="price__note">{{ dateOnly(product.postDate) }} 등록</span>
      </section>

      <section v-if="related.length">
        <h2 class="title-md q-mb-lg">같은 카테고리 상품</h2>
        <div class="product-grid">
          <ProductCard v-for="item in related" :key="item.id" :product="item" />
        </div>
      </section>
    </div>
  </q-page>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  createProductBid,
  getProductById,
  getProductsByCategory,
} from 'src/api/products'
import { sendMessage } from 'src/api/messages'
import {
  dateOnly,
  daysLeft,
  deadlineLabel,
  hostUrl,
  won,
} from 'src/utils/format'
import { useStorageStore, useToastStore } from 'stores/app'
import ProductCard from 'components/product/ProductCard.vue'

const route = useRoute()
const storage = useStorageStore()
const toast = useToastStore()

const productId = route.params.id
const product = ref(null)
const related = ref([])
const failed = ref(false)

const bidPrice = ref(0)
const bidError = ref('')
const bidding = ref(false)

const isMessageOpen = ref(false)
const message = ref('')
const sending = ref(false)

// 입찰이 없으면 시작가가 현재가
const currentPrice = computed(
  () => product.value.latestPrice ?? product.value.standardPrice,
)
const days = computed(() => daysLeft(product.value.deadline))
const isDeadlineOver = computed(() => days.value !== null && days.value < 0)
const isMine = computed(() => product.value.ownerId == storage.getUserId)

const fetchProduct = async () => {
  try {
    const { data } = await getProductById(productId)
    if (!data) throw new Error('상품이 존재하지 않습니다.')
    product.value = data
    bidPrice.value = currentPrice.value + 1000
  } catch (error) {
    console.error(error)
    failed.value = !product.value
  }
}

const fetchRelated = async () => {
  try {
    const { data } = await getProductsByCategory(product.value.category)
    related.value = data
      .filter(item => item.id != productId && !(daysLeft(item.deadline) < 0))
      .slice(0, 4)
  } catch (error) {
    console.error(error)
  }
}

const setBidPrice = value => {
  bidPrice.value = Number(
    String(value ?? '')
      .replace(/\D/g, '')
      .slice(0, 9),
  )
  bidError.value = ''
}

const addBidPrice = step =>
  setBidPrice(Math.max(bidPrice.value, currentPrice.value) + step)

const onBid = async () => {
  if (!storage.isLogin) {
    toast.setToast('로그인한 유저만 참여가 가능합니다.', 'danger')
    return
  }
  if (bidPrice.value <= currentPrice.value) {
    bidError.value = `현재가 ${won(currentPrice.value)}보다 높아야 입찰할 수 있어요.`
    return
  }

  bidding.value = true
  try {
    await createProductBid({
      bidPrice: bidPrice.value,
      productId: product.value.id,
      customerId: storage.getUserId,
    })
    toast.setToast(`${won(bidPrice.value)}에 입찰했어요.`)
  } catch (error) {
    console.error(error) // 실패 사유는 응답 인터셉터가 안내한다
  } finally {
    // 다른 사람이 먼저 입찰해 실패한 경우에도 최신 가격을 보여준다
    await fetchProduct()
    bidding.value = false
  }
}

const onSendMessage = async () => {
  if (!storage.isLogin) {
    toast.setToast('로그인해주세요.', 'danger')
    return
  }
  if (!message.value.trim()) {
    toast.setToast('메시지를 입력해주세요.', 'danger')
    return
  }

  sending.value = true
  try {
    await sendMessage({
      senderId: storage.getUserId,
      receiverId: product.value.ownerId,
      content: message.value,
    })
    toast.setToast('메시지를 전송하였습니다.')
    message.value = ''
    isMessageOpen.value = false
  } catch (error) {
    console.error(error)
  } finally {
    sending.value = false
  }
}

const init = async () => {
  await fetchProduct()
  if (product.value) fetchRelated()
}

init()
</script>

<style lang="scss" scoped>
.details {
  display: flex;
  flex-direction: column;
  gap: 56px;

  &__top {
    display: grid;
    grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
    gap: 56px;
    align-items: start;
  }

  &__image {
    display: block;
    width: 100%;
    aspect-ratio: 1;
    object-fit: cover;
    border-radius: 28px;
    background: var(--fill);
  }

  &__side {
    display: flex;
    flex-direction: column;
    gap: 24px;
    min-width: 0;
  }

  &__content {
    max-width: 720px;

    p {
      margin: 12px 0 14px;
      font-size: 17px;
      line-height: 1.75;
    }
  }
}

.price {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  padding: 20px 22px;
  border-radius: 20px;
  background: #fce9e5;

  &__now {
    font-size: 36px;
    font-weight: 800;
    line-height: 1.2;
    letter-spacing: -0.03em;
  }

  &__deadline {
    color: $negative;
    font-size: 18px;
    font-weight: 800;
  }

  &__note {
    color: var(--sub);
    font-size: 14px;
  }
}

.closed {
  margin: 0;
  padding: 18px;
  border-radius: 16px;
  background: var(--fill);
  text-align: center;
  font-weight: 700;
}

.bid :deep(.q-field__control) {
  height: 72px;
}

.bid :deep(.q-field__native) {
  padding-top: 28px;
}

.bid :deep(.bid__input) {
  font-size: 24px;
  font-weight: 800;
}

@media (max-width: $breakpoint-sm-max) {
  .details__top {
    gap: 32px;
  }
}

@media (max-width: 799px) {
  .details {
    padding-top: 0;
    gap: 44px;

    &__top {
      grid-template-columns: minmax(0, 1fr);
      gap: 24px;
    }

    &__image {
      width: calc(100% + 40px);
      max-width: none;
      margin: 0 -20px;
      aspect-ratio: 4 / 3;
      border-radius: 0;
    }
  }

  .bid__submit {
    position: sticky;
    bottom: 0;
    z-index: 2;
    padding: 8px 0 12px;
    background: #fff;
  }
}
</style>
