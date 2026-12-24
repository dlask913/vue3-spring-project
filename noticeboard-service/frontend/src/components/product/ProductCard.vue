<template>
  <router-link
    :to="{ name: 'ProductDetails', params: { id: product.id } }"
    class="card"
  >
    <div class="card__media">
      <img :src="hostUrl(product.imgUrl)" :alt="product.title" loading="lazy" />
      <span
        v-if="label"
        class="card__badge"
        :class="{ 'card__badge--hot': days === 0 || days === 1 }"
      >
        {{ label }}
      </span>
    </div>
    <span class="card__category">{{ product.category }}</span>
    <span class="card__title">{{ product.title }}</span>
    <span class="card__price">{{ won(product.standardPrice) }}</span>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import { daysLeft, deadlineLabel, hostUrl, won } from 'src/utils/format'

const props = defineProps({
  product: { type: Object, required: true },
})

const days = computed(() => daysLeft(props.product.deadline))
const label = computed(() => deadlineLabel(days.value))
</script>

<style lang="scss" scoped>
.card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  text-decoration: none;

  &__media {
    position: relative;
    aspect-ratio: 1;
    margin-bottom: 12px;
    border-radius: 20px;
    overflow: hidden;
    background: var(--fill);

    img {
      position: absolute;
      inset: 0;
      width: 100%;
      height: 100%;
      object-fit: cover;
      transition: transform 0.25s ease;
    }
  }

  &:hover img {
    transform: scale(1.03);
  }

  &__badge {
    position: absolute;
    top: 12px;
    left: 12px;
    padding: 4px 11px;
    border-radius: 999px;
    background: #fff;
    font-size: 13px;
    font-weight: 700;

    &--hot {
      background: $primary;
      color: #fff;
    }
  }

  &__category {
    color: var(--sub);
    font-size: 13px;
  }

  &__title {
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    overflow: hidden;
  }

  &__price {
    font-size: 20px;
    font-weight: 800;
    letter-spacing: -0.02em;
  }
}
</style>
