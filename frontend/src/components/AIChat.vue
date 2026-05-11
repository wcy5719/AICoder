<template>
  <div class="ai-chat">
    <header class="chat-header">
      <h2>AI对话 - {{ currentApp?.appName || '应用更新' }}</h2>
      <button @click="goBack" class="back-button">返回</button>
    </header>
    <main class="chat-main">
      <!-- 对话历史区域 -->
      <div class="chat-history">
        <div v-for="(message, index) in messages" :key="index" :class="['message', message.role]">
          <div class="message-avatar" :class="message.role">
            <span>{{ message.role === 'user' ? '你' : 'AI' }}</span>
          </div>
          <div class="message-content">
            <div class="message-header">
              <span class="message-role">{{ message.role === 'user' ? '你' : 'AI' }}</span>
              <span class="message-time">{{ message.time }}</span>
            </div>
            <div class="message-body">
              <template v-if="message.role === 'ai' && message.code">
                <StreamCodeEditor :code="message.code" />
              </template>
              <template v-else>
                {{ message.content }}
              </template>
            </div>
          </div>
        </div>
        <div v-if="loading" class="loading-message">
          <div class="loading-dots">
            <span></span>
            <span></span>
            <span></span>
          </div>
          <span>AI正在思考...</span>
        </div>
      </div>
      
      <!-- 输入区域 -->
      <div class="chat-input">
        <textarea 
          v-model="prompt" 
          placeholder="请输入您的修改需求..." 
          rows="3"
          :disabled="loading"
        ></textarea>
        <div class="input-buttons">
          <button @click="sendMessage" class="primary-button" :disabled="loading || !prompt.trim()">
            {{ loading ? '发送中...' : '发送' }}
          </button>
          <button v-if="loading" @click="cancelSend" class="secondary-button">
            取消
          </button>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { appApi } from '../services/api';
import StreamCodeEditor from './StreamCodeEditor.vue';

const router = useRouter();
const route = useRoute();

const currentAppId = ref(route.query.appId);
const currentApp = ref(null);
const prompt = ref('');
const messages = ref([]);
const loading = ref(false);
const abortController = ref(null);

// 返回上一页
const goBack = () => {
  router.back();
};

// 添加消息到对话历史
const addMessage = (role, content, code = null) => {
  const now = new Date();
  const time = now.toLocaleTimeString();
  messages.value.push({
    role,
    content,
    code,
    time
  });
};

// 发送消息
const sendMessage = async () => {
  if (!prompt.value.trim()) {
    return;
  }
  
  // 检查appId是否存在
  if (!currentAppId.value) {
    addMessage('ai', '错误：应用ID不存在，请返回应用列表页面重新选择应用。');
    loading.value = false;
    return;
  }

  // 添加用户消息
  addMessage('user', prompt.value);
  
  loading.value = true;
  
  // 创建AbortController用于取消请求
  abortController.value = new AbortController();

  try {
    // 调用代码生成API
    const body = await appApi.generateCode(currentAppId.value, prompt.value, abortController.value.signal);
    const reader = body.getReader();
    const decoder = new TextDecoder();
    
    let aiResponse = '';
    let messageIndex = messages.value.length;
    
    // 添加一个临时的AI消息
    messages.value.push({
      role: 'ai',
      content: '',
      code: '',
      time: new Date().toLocaleTimeString()
    });

    while (true) {
      const { done, value } = await reader.read();
      if (done) break;

      const chunk = decoder.decode(value, { stream: true });
      const lines = chunk.split('\n');

      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.substring(5).trim();
          if (data) {
            try {
              if (data.startsWith('{') && data.endsWith('}')) {
                const parsed = JSON.parse(data);
                if (parsed.d) {
                  aiResponse += parsed.d;
                  messages.value = [...messages.value.slice(0, messageIndex), {
                    ...messages.value[messageIndex],
                    code: aiResponse
                  }, ...messages.value.slice(messageIndex + 1)];
                } else {
                  aiResponse += data;
                  messages.value = [...messages.value.slice(0, messageIndex), {
                    ...messages.value[messageIndex],
                    code: aiResponse
                  }, ...messages.value.slice(messageIndex + 1)];
                }
              } else {
                aiResponse += data;
                messages.value = [...messages.value.slice(0, messageIndex), {
                  ...messages.value[messageIndex],
                  code: aiResponse
                }, ...messages.value.slice(messageIndex + 1)];
              }
            } catch (e) {
              console.error('解析数据失败:', e, '数据:', data);
              aiResponse += data;
              messages.value = [...messages.value.slice(0, messageIndex), {
                ...messages.value[messageIndex],
                code: aiResponse
              }, ...messages.value.slice(messageIndex + 1)];
            }
          }
        }
      }
    }
  } catch (error) {
    if (error.name === 'AbortError') {
      console.log('发送被取消');
      if (messages.value.length > 0) {
        messages.value.pop();
      }
    } else {
      console.error('发送失败:', error);
      addMessage('ai', '抱歉，处理您的请求时出现错误，请重试。');
    }
  } finally {
    loading.value = false;
    prompt.value = '';
    abortController.value = null;
  }
};

// 取消发送
const cancelSend = () => {
  if (abortController.value) {
    abortController.value.abort();
    console.log('已取消发送');
    loading.value = false;
    prompt.value = '';
    abortController.value = null;
    if (messages.value.length > 0) {
      messages.value.pop();
    }
  }
};

// 初始化
onMounted(async () => {
  // 加载应用信息
  if (currentAppId.value) {
    try {
      // 这里可以添加获取应用信息的API调用
      // 暂时模拟应用信息
      currentApp.value = {
        appName: '当前应用'
      };
      
      // AI发送打招呼消息
      setTimeout(() => {
        addMessage('ai', '你好！我是你的AI助手，很高兴为你服务。\n\n你可以告诉我你想要对应用进行哪些修改或优化，我会帮你实现。\n\n例如：\n- 修改页面样式\n- 添加新功能\n- 优化代码结构\n- 修复bug\n\n请输入你的需求：');
      }, 500);
    } catch (error) {
      console.error('加载应用信息失败:', error);
    }
  }
});
</script>

<style scoped>
.ai-chat {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);
  position: relative;
  overflow: hidden;
}

.ai-chat::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background:
    radial-gradient(circle at 20% 80%, rgba(120, 119, 198, 0.3) 0%, transparent 50%),
    radial-gradient(circle at 80% 20%, rgba(255, 119, 198, 0.3) 0%, transparent 50%),
    radial-gradient(circle at 40% 40%, rgba(120, 219, 255, 0.2) 0%, transparent 50%);
  pointer-events: none;
}

.ai-chat::after {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image:
    radial-gradient(circle at 50% 50%, rgba(255, 255, 255, 0.05) 1px, transparent 1px);
  background-size: 50px 50px;
  pointer-events: none;
}

.chat-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 1.5rem 2rem;
  color: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative;
  z-index: 1;
}

.chat-header h2 {
  margin: 0;
  font-size: 1.5rem;
}

.back-button {
  background: rgba(255, 255, 255, 0.2);
  border: 2px solid rgba(255, 255, 255, 0.5);
  color: white;
  padding: 0.5rem 1rem;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
  font-weight: 600;
}

.back-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(100, 108, 255, 0.4);
  background: rgba(255, 255, 255, 0.3);
  border-color: white;
}

.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 2rem;
  position: relative;
  z-index: 1;
}

.chat-history {
  flex: 1;
  overflow-y: auto;
  padding: 1rem;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
  max-height: calc(100vh - 200px);
}

.message {
  display: flex;
  gap: 0.8rem;
  margin-bottom: 0.5rem;
  align-items: flex-start;
}

.message.user {
  flex-direction: row-reverse;
}

.message.ai {
  flex-direction: row;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.9rem;
  font-weight: 600;
  flex-shrink: 0;
  margin-top: 0.2rem;
}

.message-avatar.user {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.message-avatar.ai {
  background: rgba(255, 255, 255, 0.2);
  color: #646cff;
  border: 1px solid rgba(100, 108, 255, 0.3);
}

.message-content {
  max-width: 70%;
  padding: 0.8rem 1rem;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  position: relative;
}

.message.user .message-content {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-bottom-right-radius: 4px;
  border-top-right-radius: 4px;
  border-top-left-radius: 12px;
  border-bottom-left-radius: 12px;
}

.message.ai .message-content {
  background: rgba(255, 255, 255, 0.1);
  color: #e0e0e0;
  border-bottom-left-radius: 4px;
  border-top-left-radius: 4px;
  border-top-right-radius: 12px;
  border-bottom-right-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
  font-size: 0.9rem;
  opacity: 0.8;
}

.message-role {
  font-weight: 600;
}

.message-time {
  font-size: 0.8rem;
}

.message-body {
  font-size: 1rem;
  line-height: 1.5;
}

.loading-message {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 1rem;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #646cff;
  align-self: flex-start;
}

.loading-dots {
  display: flex;
  gap: 0.3rem;
}

.loading-dots span {
  width: 8px;
  height: 8px;
  background: #646cff;
  border-radius: 50%;
  animation: pulse 1.5s infinite ease-in-out;
}

.loading-dots span:nth-child(2) {
  animation-delay: 0.2s;
}

.loading-dots span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes pulse {
  0%, 100% {
    transform: scale(0.8);
    opacity: 0.5;
  }
  50% {
    transform: scale(1.2);
    opacity: 1;
  }
}

.chat-input {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  margin-top: 1rem;
}

.chat-input textarea {
  flex: 1;
  min-height: 100px;
  max-height: 300px;
  resize: vertical;
  width: 100%;
  padding: 1rem;
  border: 2px solid #ddd;
  border-radius: 8px;
  background: #ffffff;
  color: #333333;
  font-family: 'Courier New', Courier, monospace;
  font-size: 1.1rem;
  font-weight: 500;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.chat-input textarea::placeholder {
  color: #999999;
}

.chat-input textarea:focus {
  outline: none;
  border-color: #646cff;
  background: #ffffff;
  box-shadow: 0 0 0 3px rgba(100, 108, 255, 0.2);
}

.input-buttons {
  display: flex;
  gap: 1rem;
  justify-content: flex-end;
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

.primary-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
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

@media (max-width: 768px) {
  .chat-header {
    padding: 1rem;
  }
  
  .chat-header h2 {
    font-size: 1.2rem;
  }
  
  .chat-main {
    padding: 1rem;
  }
  
  .message-content {
    max-width: 90%;
  }
  
  .input-buttons {
    flex-direction: column;
    align-items: stretch;
  }
  
  .primary-button,
  .secondary-button {
    align-self: stretch;
  }
}
</style>