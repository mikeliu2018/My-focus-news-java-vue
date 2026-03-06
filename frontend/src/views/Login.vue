<template>
  <div class="login-container">
    <a-card title="登入" style="width: 400px; margin: 0 auto; margin-top: 50px;">
      <a-form
        :model="formState"
        name="normal_login"
        class="login-form"
        @finish="onFinish"
        @finishFailed="onFinishFailed"
      >
        <a-form-item
          label="電子郵件"
          name="email"
          :rules="[{ required: true, type: 'email', message: '請輸入有效的電子郵件！' }]"
        >
          <a-input v-model:value="formState.email">
            <template #prefix>
              <UserOutlined class="site-form-item-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item
          label="密碼"
          name="password"
          :rules="[{ required: true, message: '請輸入密碼！' }]"
        >
          <a-input-password v-model:value="formState.password">
            <template #prefix>
              <LockOutlined class="site-form-item-icon" />
            </template>
          </a-input-password>
        </a-form-item>

        <a-form-item>
          <a-button :loading="loading" type="primary" html-type="submit" class="login-form-button" block>
            登入
          </a-button>
          或
          <router-link to="/register">立即註冊！</router-link>
        </a-form-item>

        <a-alert
          v-if="message"
          :message="message"
          type="error"
          show-icon
        />
      </a-form>
    </a-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useAuthStore } from '../stores/auth.store';
import { useRouter } from 'vue-router';
import { UserOutlined, LockOutlined } from '@ant-design/icons-vue';

const router = useRouter();
const authStore = useAuthStore();
const loading = ref(false);
const message = ref('');

const formState = reactive({
  email: '',
  password: '',
});

const onFinish = async (values) => {
  loading.value = true;
  message.value = '';
  try {
    await authStore.login(values);
    router.push('/');
  } catch (error) {
    loading.value = false;
    message.value = (error.response && error.response.data && error.response.data.message) ||
                error.message ||
                error.toString();
  }
};

const onFinishFailed = (errorInfo) => {
  console.log('Failed:', errorInfo);
};
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: flex-start;
  min-height: 100vh;
}
</style>
