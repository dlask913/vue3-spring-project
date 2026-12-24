<template>
  <main
    class="column flex-center text-center q-pa-lg"
    style="min-height: 100vh"
  >
    <h1 class="title-lg">페이지를 찾을 수 없어요</h1>
    <p class="text-sub">주소가 바뀌었거나 삭제된 페이지입니다.</p>
    <q-btn
      color="dark"
      rounded
      label="상품 보러 가기"
      :to="{ name: 'ProductList' }"
    />
  </main>
</template>
