const page = (path, name, component, extra = {}) => ({
  path,
  name,
  component,
  ...extra,
})

export default [
  {
    path: '/',
    component: () => import('layouts/MainLayout.vue'),
    children: [
      { path: '', name: 'Home', redirect: { name: 'ProductList' } },
      page(
        'register',
        'RegisterForm',
        () => import('pages/member/RegisterPage.vue'),
      ),
      page('login', 'LoginForm', () => import('pages/member/LoginPage.vue')),
      page('my-page', 'MyPage', () => import('pages/member/MyPage.vue')),
      page(
        'post',
        'NoticeList',
        () => import('pages/notice/NoticeListPage.vue'),
      ),
      page(
        'post/new',
        'NoticeForm',
        () => import('pages/notice/NoticeFormPage.vue'),
      ),
      page(
        'post-details/:id',
        'NoticeDetails',
        () => import('pages/notice/NoticeDetailsPage.vue'),
      ),
      page(
        'post-edit/:id',
        'NoticeEdit',
        () => import('pages/notice/NoticeFormPage.vue'),
        {
          props: { editing: true },
        },
      ),
      page(
        'product',
        'ProductList',
        () => import('pages/product/ProductListPage.vue'),
      ),
      page(
        'product/new',
        'ProductForm',
        () => import('pages/product/ProductFormPage.vue'),
      ),
      // 모바일 상세는 입찰 버튼이 하단에 고정되므로 하단 탭을 숨긴다
      page(
        'product-details/:id',
        'ProductDetails',
        () => import('pages/product/ProductDetailsPage.vue'),
        {
          meta: { hideTabs: true },
        },
      ),
    ],
  },
  {
    path: '/:catchAll(.*)*',
    component: () => import('pages/ErrorNotFound.vue'),
  },
]
