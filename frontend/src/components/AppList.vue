<template>
  <div class="card">
    <h2>我的应用</h2>
    <div v-if="apps.length === 0" class="empty-apps">
      <p>暂无应用，请创建一个新应用</p>
      <button @click="createApp" class="primary-button" style="margin-top: 20px;">创建应用</button>
    </div>
    <div v-else class="app-list">
      <div v-for="app in apps" :key="app.id" class="app-item">
        <div class="app-item-content">
          <div class="app-info">
            <div class="app-header-info">
              <h3>{{ app.appName }}</h3>
            </div>
            <p>创建时间：{{ formatTime(app.createTime) }}</p>
            <p>类型：{{ app.codeGenType }}</p>
          </div>
          <div class="app-actions">
            <button @click="selectApp(app.id)" class="secondary-button">查看</button>
            <button @click="deployApp(app.id)" class="secondary-button" :disabled="deploying">
              {{ deploying ? '部署中...' : '部署' }}
            </button>
            <button @click="downloadApp(app.id)" class="secondary-button" :disabled="downloading">
              {{ downloading ? '下载中...' : '下载' }}
            </button>
            <button @click="deleteApp(app.id)" class="secondary-button" :disabled="deleting">
              {{ deleting ? '删除中...' : '删除' }}
            </button>
          </div>
        </div>
        <div v-if="app.cover" class="app-screenshot">
          <img :src="app.cover" alt="应用页面截图" />
        </div>
      </div>
    </div>
    <div class="app-list-actions">
      <button @click="createApp" class="primary-button">创建新应用</button>
      <button @click="back" class="secondary-button">返回</button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useUserStore } from '../store/userStore';
import { appApi } from '../services/api';

const emit = defineEmits(['select-app', 'back', 'create-app', 'show-login']);

const { apps, refreshAppList, isLoggedIn } = useUserStore();
const deploying = ref(false);
const downloading = ref(false);
const deleting = ref(false);

onMounted(() => {
  refreshAppList();
});

const formatTime = (time) => {
  if (!time) return '';
  const date = new Date(time);
  return date.toLocaleString();
};

const selectApp = (appId) => {
  emit('select-app', appId);
  emit('back');
};

const deployApp = async (appId) => {
  // 检查登录状态
  if (!isLoggedIn.value) {
    alert('请先登录后再部署应用！');
    emit('show-login');
    return;
  }
  
  deploying.value = true;
  try {
    const data = await appApi.deployApp(appId);
    if (data.code === 0) {
      alert('部署成功！访问地址：' + data.data);
      // 部署成功后刷新应用列表，以显示新生成的截图
      await refreshAppList();
    } else {
      if (data.message.includes('未登录')) {
        alert('部署失败: 请先登录后再部署应用！');
        emit('show-login');
      } else {
        alert('部署失败: ' + (data.message || '未知错误'));
      }
    }
  } catch (error) {
    // 检查是否是未登录错误
    if (error.message.includes('未登录')) {
      // 更新登录状态为未登录
      sessionStorage.removeItem('isLoggedIn');
      // 触发登录弹窗
      emit('show-login');
    } else {
      alert('部署失败: ' + error.message);
    }
  } finally {
    deploying.value = false;
  }
};

const downloadApp = async (appId) => {
  downloading.value = true;
  try {
    const response = await appApi.downloadApp(appId);
    const blob = await response.blob();
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = appId + '.zip';
    document.body.appendChild(a);
    a.click();
    window.URL.revokeObjectURL(url);
    document.body.removeChild(a);
    alert('下载成功！');
  } catch (error) {
    alert('下载失败: ' + error.message);
  } finally {
    downloading.value = false;
  }
};

const back = () => {
  emit('back');
};

const createApp = () => {
  emit('create-app');
};

const deleteApp = async (appId) => {
  if (!confirm('确定要删除这个应用吗？')) {
    return;
  }
  
  deleting.value = true;
  try {
    const data = await appApi.deleteApp(appId);
    if (data.code === 0) {
      alert('删除成功！');
      await refreshAppList();
    } else {
      alert('删除失败: ' + (data.message || '未知错误'));
    }
  } catch (error) {
    alert('删除失败: ' + error.message);
  } finally {
    deleting.value = false;
  }
};
</script>

<style scoped>
.empty-apps {
  text-align: center;
  padding: 2rem;
  color: rgba(255, 255, 255, 0.7);
}

.app-list {
  margin-top: 1rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.app-item {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  padding: 1.5rem;
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.app-item-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.app-header-info {
  display: flex;
  align-items: center;
  gap: 1rem;
  margin-bottom: 0.5rem;
}

.app-screenshot {
  margin-top: 1rem;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.2);
  max-width: 400px;
  max-height: 250px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.app-screenshot img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.app-info h3 {
  margin: 0;
  color: #646cff;
}

.app-info p {
  margin: 0.3rem 0;
  color: rgba(255, 255, 255, 0.7);
  font-size: 0.9rem;
}

.app-actions {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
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
  padding: 0.6rem 1.5rem;
  font-size: 0.9rem;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.secondary-button:hover {
  background: rgba(100, 108, 255, 0.1);
}

.secondary-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.app-list-actions {
  display: flex;
  gap: 1rem;
  justify-content: center;
  margin-top: 20px;
  flex-wrap: wrap;
}
</style>
