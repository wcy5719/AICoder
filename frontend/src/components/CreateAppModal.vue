<template>
  <div class="modal-overlay" @click="close">
    <div class="modal" @click.stop>
      <h3>创建应用</h3>
      <div class="create-app-form">
        <div class="form-group">
          <label>应用名称</label>
          <input v-model="appForm.appName" type="text" placeholder="请输入应用名称" />
        </div>
        <div class="form-group">
          <label>初始需求</label>
          <textarea v-model="appForm.initPrompt" placeholder="请输入应用的初始需求..." rows="4"></textarea>
        </div>
        <div class="form-actions">
          <button @click="close" class="secondary-button">取消</button>
          <button @click="handleCreateApp" class="primary-button" :disabled="loading">
            {{ loading ? '创建中...' : '创建' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { appApi } from '../services/api';

const emit = defineEmits(['close', 'create-success']);

const loading = ref(false);
const appForm = ref({
  appName: '',
  initPrompt: ''
});

const close = () => {
  emit('close');
};

const handleCreateApp = async () => {
  if (!appForm.value.appName.trim()) {
    alert('请输入应用名称');
    return;
  }

  if (!appForm.value.initPrompt.trim()) {
    alert('请输入初始需求');
    return;
  }

  loading.value = true;

  try {
    const data = await appApi.createApp(appForm.value.appName, appForm.value.initPrompt);
    if (data.code === 0) {
      emit('create-success');
      emit('close');
    } else {
      alert('创建应用失败: ' + (data.message || '未知错误'));
    }
  } catch (error) {
    alert('创建应用失败: ' + error.message);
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
  max-width: 500px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.modal h3 {
  margin-top: 0;
  color: #646cff;
  text-align: center;
}

.create-app-form {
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

.form-group input,
.form-group textarea {
  padding: 0.8rem;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.05);
  color: white;
  font-size: 1rem;
}

.form-group input::placeholder,
.form-group textarea::placeholder {
  color: rgba(255, 255, 255, 0.5);
}

.form-group textarea {
  resize: vertical;
  min-height: 100px;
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
