<template>
  <div class="register-container">
    <a-card title="註冊" style="width: 400px; margin: 0 auto; margin-top: 50px;">
      <a-form
        :model="formState"
        name="register"
        class="register-form"
        @finish="onFinish"
        @finishFailed="onFinishFailed"
      >
        <a-form-item
          label="使用者名稱"
          name="username"
          :rules="[{ required: true, message: '請輸入使用者名稱！' }]"
        >
          <a-input v-model:value="formState.username">
             <template #prefix>
              <UserOutlined class="site-form-item-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item
          label="電子郵件"
          name="email"
          :rules="[{ required: true, type: 'email', message: '請輸入有效的電子郵件！' }]"
        >
          <a-input v-model:value="formState.email">
             <template #prefix>
              <MailOutlined class="site-form-item-icon" />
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
          <a-button :loading="loading" type="primary" html-type="submit" class="register-form-button" block>
            註冊
          </a-button>
          已經有帳號了嗎？
          <router-link to="/login">登入</router-link>
        </a-form-item>

        <a-alert
          v-if="message"
          :message="message"
          :type="successful ? 'success' : 'error'"
          show-icon
        />
      </a-form>
    </a-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth.store';
import { UserOutlined, LockOutlined, MailOutlined } from '@ant-design/icons-vue';

const authStore = useAuthStore();
const router = useRouter();
const loading = ref(false);
const message = ref('');
const successful = ref(false);

const formState = reactive({
  username: '',
  email: '',
  password: '',
});

const onFinish = async (values) => {
  loading.value = true;
  message.value = '';
  successful.value = false;

  try {
    const response = await authStore.register({
      name: values.username,
      email: values.email,
      password: values.password,
    });
    message.value = response.data.message;
    successful.value = true;
    loading.value = false;
    setTimeout(() => {
      router.push('/login');
    }, 2000);
  } catch (error) {
    message.value = (error.response && error.response.data && error.response.data.message) ||
                error.message ||
                error.toString();
    successful.value = false;
    loading.value = false;
  }
};

const onFinishFailed = (errorInfo) => {
  console.log('Failed:', errorInfo);
};
</script>

<style scoped>
.register-container {
  display: flex;
  justify-content: center;
  align-items: flex-start;
  min-height: 100vh;
}
</style>
