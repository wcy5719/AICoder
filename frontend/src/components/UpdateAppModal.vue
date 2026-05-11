<template>
  <div class="modal-overlay" @click="close">
    <div class="modal" @click.stop>
      <h3>更新应用</h3>
      <div class="login-form">
        <div class="form-group">
          <label>应用ID</label>
          <input v-model="updateForm.id" type="text" placeholder="请输入应用ID" />
        </div>
        <div class="form-group">
          <label>应用名称</label>
          <input v-model="updateForm.name" type="text" placeholder="请输入新的应用名称" />
        </div>
        <div class="form-actions">
          <button @click="close" class="secondary-button">取消</button>
          <button @click="handleUpdate" class="primary-button" :disabled="loading">
            {{ loading ? '更新中...' : '更新' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { appApi } from '../services/api';

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits(['close', 'update-success']);

const loading = ref(false);
const updateForm = ref({
  id: '',
  name: ''
});

const close = () => {
  emit('close');
};

const handleUpdate = async () => {
  if (!updateForm.value.id || !updateForm.value.name) {
    alert('请填写应用ID和应用名称');
    return;
  }

  loading.value = true;

  try {
    const data = await appApi.updateApp(updateForm.value.id, updateForm.value.name);
    if (data.code === 0) {
      emit('update-success');
      emit('close');
      alert('更新应用成功！');
    } else {
      alert('更新应用失败: ' + (data.message || '未知错误'));
    }
  } catch (error) {
    alert('更新应用失败: ' + error.message);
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
