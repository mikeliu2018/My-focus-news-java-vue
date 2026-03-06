<template>
  <a-layout class="layout">
    <a-layout-header>
      <div class="logo" />
      <a-menu
        v-model:selectedKeys="selectedKeys"
        theme="dark"
        mode="horizontal"
        :style="{ lineHeight: '64px' }"
      >
        <a-menu-item key="home">
            <router-link to="/">首頁</router-link>
        </a-menu-item>
        <a-menu-item key="saved" v-if="isLoggedIn">
            <router-link to="/saved">我的關注</router-link>
        </a-menu-item>

        <a-menu-item key="login" v-if="!isLoggedIn" style="margin-left: auto;">
            <router-link to="/login">登入</router-link>
        </a-menu-item>
        <a-menu-item key="register" v-if="!isLoggedIn">
            <router-link to="/register">註冊</router-link>
        </a-menu-item>

        <a-menu-item key="user" v-if="isLoggedIn" style="margin-left: auto;">
             {{ currentUser ? currentUser.username || currentUser.email : 'User' }}
        </a-menu-item>
        <a-menu-item key="logout" v-if="isLoggedIn" @click="handleLogout">
            登出
        </a-menu-item>
      </a-menu>
    </a-layout-header>
    <a-layout-content class="site-layout-content">
      <div class="site-layout-background">
        <router-view></router-view>
      </div>
    </a-layout-content>
    <a-layout-footer style="text-align: center">
      My Focus News (Java Edition) ©2026 Created by Mike
    </a-layout-footer>
  </a-layout>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue';
import { useAuthStore } from './stores/auth.store';
import { useNewsStore } from './stores/news.store'; // Import News Store
import { useRouter } from 'vue-router';

const selectedKeys = ref(['home']);
const authStore = useAuthStore();
const newsStore = useNewsStore(); // Initialize News Store
const router = useRouter();

const isLoggedIn = computed(() => authStore.status.loggedIn);
const currentUser = computed(() => authStore.user);

const handleLogout = () => {
    authStore.logout();
    router.push('/login');
};

// Notification permission request (Keep this local if only used here, or move to store)
const requestNotificationPermission = async () => {
    if (!("Notification" in window)) {
        return;
    }
    if (Notification.permission !== "granted" && Notification.permission !== "denied") {
        await Notification.requestPermission();
    }
};

onMounted(() => {
    requestNotificationPermission(); 
    newsStore.connectSSE(); // Start SSE via Store
});

onUnmounted(() => {
    newsStore.closeSSE();
});
</script>

<style scoped>
.layout {
    min-height: 100vh;
}
.logo {
  float: left;
  width: 120px;
  height: 31px;
  background: rgba(255, 255, 255, 0.2);
  margin: 16px 24px 16px 0;
}

.site-layout-content {
  padding: 0 50px;
}
.site-layout-background {
  background: #fff;
  padding: 24px;
  min-height: 280px;
  margin-top: 16px;
}

@media (max-width: 768px) {
  .site-layout-content {
    padding: 0;
  }
  .site-layout-background {
    padding: 0;
    margin-top: 0;
  }
}
</style>
