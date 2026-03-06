import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import Antd from 'ant-design-vue'
import router from './router'
import setupAxios from './setupAxios'
// Ant Design 4.x style import
import 'ant-design-vue/dist/reset.css'; 
import './assets/main.css'; // Add Global CSS import

setupAxios();

createApp(App).use(Antd).use(createPinia()).use(router).mount('#app')

