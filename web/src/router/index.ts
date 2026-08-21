import { createRouter, createWebHashHistory } from 'vue-router'
import GalleryView from '@/gallery/GalleryView.vue'
import ScreenView from '@/gallery/ScreenView.vue'

export const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', name: 'gallery', component: GalleryView },
    { path: '/p/:id', name: 'screen', component: ScreenView, props: true },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})
