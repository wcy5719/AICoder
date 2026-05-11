<template>
  <div class="modal-overlay" @click="close">
    <div class="modal" @click.stop>
      <h3>用户登录</h3>
      <div class="login-form">
        <div class="form-group">
          <label>账号</label>
          <input v-model="loginForm.userAccount" type="text" placeholder="请输入账号" />
        </div>
        <div class="form-group">
          <label>密码</label>
          <input v-model="loginForm.userPassword" type="password" placeholder="请输入密码" />
        </div>
        <div class="form-actions">
          <button @click="close" class="secondary-button">取消</button>
          <button @click="handleLogin" class="primary-button" :disabled="loading">
            {{ loading ? '登录中...' : '登录' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { useUserStore } from '../store/userStore';

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits(['close', 'login-success']);

const { login } = useUserStore();
const loading = ref(false);
const loginForm = ref({
  userAccount: '',
  userPassword: ''
});

const close = () => {
  emit('close');
};

const handleLogin = async () => {
  if (!loginForm.value.userAccount || !loginForm.value.userPassword) {
    alert('请输入账号和密码');
    return;
  }

  loading.value = true;

  try {
    const success = await login(loginForm.value.userAccount, loginForm.value.userPassword);
    if (success) {
      emit('login-success');
      emit('close');
    } else {
      alert('登录失败，请检查账号和密码');
    }
  } catch (error) {
    alert('登录失败: ' + error.message);
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal {
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  border-radius: 12px;
  padding: 2rem;
  width: 100%;
  max-width: 400px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.modal h3 {
  margin-top: 0;
  color: #646cff;
  text-align: center;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.form-group label {
  color: rgba(255, 255, 255, 0.8);
  font-size: 0.9rem;
}

.form-group input {
  padding: 0.8rem;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.05);
  color: white;
  font-size: 1rem;
}

.form-group input::placeholder {
  color: rgba(255, 255, 255, 0.5);
}

.form-actions {
  display: flex;
  gap: 1rem;
  justify-content: flex-end;
  margin-top: 1rem;
}

.primary-button {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  padding: 0.8rem 2rem;
  font-size: 1rem;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.primary-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.secondary-button {
  background: transparent;
  color: #646cff;
  border: 1px solid #646cff;
  padding: 0.8rem 2rem;
  font-size: 1rem;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.secondary-button:hover {
  background: rgba(100, 108, 255, 0.1);
}
</style>
