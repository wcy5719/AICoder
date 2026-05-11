import { createRouter, createWebHistory } from 'vue-router';
import App from '../App.vue';
import AIChat from '../components/AIChat.vue';

const routes = [
  {
    path: '/',
    name: 'Home',
    component: App
  },
  {
    path: '/chat',
    name: 'AIChat',
    component: AIChat,
    props: (route) => ({ appId: route.query.appId })
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

export default router;