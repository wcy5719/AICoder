<template>
  <div class="app">
    <header class="header">
      <h1>AiCoder</h1>
      <p>智能代码生成工具</p>
      <div class="header-actions">
        <button v-if="!isLoggedIn" @click="showLogin = true" class="secondary-button">登录</button>
        <button v-if="!isLoggedIn" @click="showRegister = true" class="secondary-button">注册</button>
        <template v-else>
          <button @click="showAppList = !showAppList" class="secondary-button">应用列表</button>
          <button @click="handleLogout" class="secondary-button">登出</button>
        </template>
      </div>
    </header>
    <main class="main">
      <div v-if="!isLoggedIn" class="card">
        <h2>请先登录</h2>
        <p>登录后才能使用代码生成功能</p>
        <button @click="showLogin = true" class="primary-button">去登录</button>
      </div>
      <AppList
        v-else-if="showAppList"
        @select-app="selectApp"
        @back="showAppList = false"
        @create-app="showCreateAppModal = true"
        @show-login="showLogin = true"
      />
      <div v-else-if="!currentAppId" class="card">
        <h2>请选择或创建应用</h2>
        <p>您需要先选择一个应用，然后才能生成代码</p>
        <div class="app-actions">
          <button @click="showCreateAppModal = true" class="primary-button">创建应用</button>
          <button @click="showAppList = true" class="secondary-button">查看已有应用</button>
        </div>
      </div>
      <div v-else class="card">
        <!-- 应用信息区域（顶部栏） -->
        <div class="app-info-section">
          <div class="app-header">
            <div class="app-basic-info">
              <h2>{{ currentApp?.appName || 'AI 对话' }}</h2>
              <div class="app-meta">
                <p>创建时间：{{ formatTime(currentApp?.createTime) }}</p>
                <p>类型：{{ currentApp?.codeGenType }}</p>
              </div>
            </div>
            <div v-if="currentApp?.cover" class="app-cover">
              <img :src="currentApp.cover" alt="应用封面" />
            </div>
          </div>
        </div>
        
        <!-- 工作流执行区域 -->
        <div v-if="workflowMessages.length > 0 || workflowLoading" class="workflow-section">
          <h3>工作流执行状态</h3>
          
          <!-- 当前执行节点 -->
          <div v-if="currentWorkflowNode" class="current-workflow-node">
            <div class="current-node-indicator">●</div>
            <div class="current-node-text">
              <span class="node-label">当前执行：</span>
              <span class="node-name">{{ currentWorkflowNode }}</span>
            </div>
          </div>
          
          <!-- 进度条 -->
          <div v-if="workflowLoading || workflowMessages.length > 0" class="workflow-progress-container">
            <div class="workflow-progress-bar">
              <div class="workflow-progress-fill" :style="{ width: workflowProgress + '%' }"></div>
            </div>
            <div class="workflow-progress-text">{{ workflowProgress }}%</div>
          </div>
          
          <!-- 工作流节点列表 -->
          <div v-if="workflowNodes.length > 0" class="workflow-nodes-list">
            <h4>执行节点</h4>
            <div class="nodes-container">
              <div 
                v-for="node in workflowNodes" 
                :key="node.id" 
                class="workflow-node-item" 
                :class="node.status"
              >
                <div class="node-status-indicator" :class="node.status">{{ getNodeStatusIcon(node.status) }}</div>
                <div class="node-info">
                  <div class="node-name">{{ node.name }}</div>
                  <div class="node-time">
                    <span>{{ node.startTime }}</span>
                    <span v-if="node.endTime"> - {{ node.endTime }}</span>
                  </div>
                  <div v-if="node.result" class="node-result">{{ node.result }}</div>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 工作流消息 -->
          <div class="workflow-messages">
            <h4>执行日志</h4>
            <div v-for="(message, index) in workflowMessages" :key="index" class="workflow-message">
              <div class="workflow-message-time">{{ message.time }}</div>
              <div class="workflow-message-content">{{ message.content }}</div>
            </div>
          </div>
        </div>
        
        <!-- 对话历史区域（微信风格） -->
        <div class="chat-history">
          <div v-if="messages.length === 0 && workflowExecuted" class="empty-chat">
            <p>开始与 AI 对话，修改和优化你的项目</p>
          </div>
          <div v-else-if="messages.length === 0 && !workflowExecuted" class="empty-chat">
            <p>请先执行工作流创建项目</p>
          </div>
          <div 
            v-for="(message, index) in messages" 
            :key="index" 
            :class="['message', message.role]"
          >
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
            <span>AI 正在思考...</span>
          </div>
        </div>
        
        <!-- 输入区域（底部） -->
        <div class="chat-input">
          <div class="input-hint" v-if="!workflowExecuted && workflowMessages.length === 0">
            <p>💡 提示：请输入项目需求，然后点击"执行工作流"创建项目（只需执行一次）</p>
          </div>
          <div class="input-hint" v-if="workflowExecuted">
            <p>💡 提示：请输入想要修改的内容，然后点击"发送"与 AI 对话</p>
          </div>
          <div class="input-wrapper">
            <textarea
              v-model="prompt"
              @keydown.enter.exact.prevent="handleEnterKey"
              placeholder="请输入你的需求..."
              rows="3"
            ></textarea>
            <div class="input-actions">
              <div class="action-buttons">
                <!-- 只在未执行工作流时显示"执行工作流"按钮 -->
                <button 
                  v-if="!workflowExecuted"
                  @click="executeWorkflow" 
                  class="primary-button"
                  :disabled="workflowLoading || !prompt.trim()"
                  title="执行工作流生成代码"
                >
                  {{ workflowLoading ? '执行中...' : '执行工作流' }}
                </button>
                <!-- 只在已执行工作流后显示"发送"按钮 -->
                <button 
                  v-if="workflowExecuted"
                  @click="sendMessage" 
                  class="primary-button"
                  :disabled="loading || !prompt.trim()"
                  title="发送消息与 AI 对话"
                >
                  {{ loading ? '发送中...' : '发送' }}
                </button>
              </div>
              <div class="hint-text">
                <span>Enter 发送，Shift+Enter 换行</span>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 操作按钮区域 -->
        <div class="action-section" v-if="workflowExecuted">
          <div class="action-buttons-row">
            <button 
              @click="deployApp" 
              class="primary-button" 
              :disabled="deploying || !currentAppId"
            >
              {{ deploying ? '部署中...' : '部署应用' }}
            </button>
            <button 
              @click="downloadCode" 
              class="secondary-button" 
              :disabled="downloading || !currentAppId"
            >
              {{ downloading ? '下载中...' : '下载代码' }}
            </button>
            <button 
              v-if="previewUrl"
              @click="openPreview" 
              class="secondary-button"
            >
              预览页面
            </button>
          </div>
        </div>
      </div>
    </main>
    
    <!-- 登录弹窗 -->
    <div v-if="showLogin" class="modal-overlay" @click="showLogin = false">
      <div class="modal" @click.stop>
        <h2>登录</h2>
        <input v-model="loginForm.userAccount" placeholder="账号" />
        <input v-model="loginForm.userPassword" type="password" placeholder="密码" />
        <button @click="handleLogin" class="primary-button">登录</button>
        <button @click="showLogin = false" class="secondary-button">取消</button>
      </div>
    </div>
    
    <!-- 注册弹窗 -->
    <div v-if="showRegister" class="modal-overlay" @click="showRegister = false">
      <div class="modal" @click.stop>
        <h2>注册</h2>
        <input v-model="registerForm.userAccount" placeholder="账号" />
        <input v-model="registerForm.userPassword" type="password" placeholder="密码" />
        <input v-model="registerForm.checkPassword" type="password" placeholder="确认密码" />
        <button @click="handleRegister" class="primary-button">注册</button>
        <button @click="showRegister = false" class="secondary-button">取消</button>
      </div>
    </div>
    
    <!-- 创建应用弹窗 -->
    <CreateAppModal
      v-if="showCreateAppModal"
      @create-success="handleCreateAppSuccess"
      @close="showCreateAppModal = false"
    />
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue';
import { useUserStore } from './store/userStore';
import { appApi, workflowApi, userApi } from './services/api';
import StreamCodeEditor from './components/StreamCodeEditor.vue';
import AppList from './components/AppList.vue';
import CreateAppModal from './components/CreateAppModal.vue';

// 从 localStorage 加载当前选中的应用 ID，实现持久化
const loadCurrentAppId = () => {
  try {
    const saved = localStorage.getItem('aicoder_current_app_id');
    return saved ? parseInt(saved) : null;
  } catch (e) {
    console.error('加载当前应用 ID 失败:', e);
    return null;
  }
};

// 保存当前选中的应用 ID 到 localStorage
const saveCurrentAppId = (appId) => {
  try {
    if (appId) {
      localStorage.setItem('aicoder_current_app_id', appId.toString());
    } else {
      localStorage.removeItem('aicoder_current_app_id');
    }
  } catch (e) {
    console.error('保存当前应用 ID 失败:', e);
  }
};

// 从 localStorage 加载工作流执行状态
const loadWorkflowExecuted = () => {
  try {
    const appId = loadCurrentAppId();
    console.log('[loadWorkflowExecuted] 加载 appId:', appId);
    if (!appId) return false;
    const saved = localStorage.getItem(`aicoder_workflow_executed_${appId}`);
    console.log('[loadWorkflowExecuted] localStorage 中的值:', saved, 'key:', `aicoder_workflow_executed_${appId}`);
    const result = saved === 'true';
    console.log('[loadWorkflowExecuted] 返回结果:', result);
    return result;
  } catch (e) {
    console.error('加载工作流执行状态失败:', e);
    return false;
  }
};

// 保存工作流执行状态到 localStorage
const saveWorkflowExecuted = (executed) => {
  try {
    const appId = loadCurrentAppId();
    if (!appId) return;
    localStorage.setItem(`aicoder_workflow_executed_${appId}`, executed.toString());
  } catch (e) {
    console.error('保存工作流执行状态失败:', e);
  }
};

// 使用用户 store
const userStore = useUserStore();
const isLoggedIn = userStore.isLoggedIn;
const logout = userStore.logout;
const refreshAppList = userStore.refreshAppList;
const apps = userStore.apps;

// 加载部署链接
const loadDeployUrls = () => {
  try {
    const saved = localStorage.getItem('aicoder_deploy_urls');
    return saved ? JSON.parse(saved) : {};
  } catch (e) {
    console.error('加载部署链接失败:', e);
    return {};
  }
};

// 保存部署链接
const saveDeployUrls = (urls) => {
  try {
    localStorage.setItem('aicoder_deploy_urls', JSON.stringify(urls));
  } catch (e) {
    console.error('保存部署链接失败:', e);
  }
};

// 保存对话历史
const saveMessages = (appId, messages) => {
  try {
    localStorage.setItem(`aicoder_messages_${appId}`, JSON.stringify(messages));
  } catch (e) {
    console.error('保存对话历史失败:', e);
  }
};

// 加载对话历史
const loadMessages = (appId) => {
  try {
    const saved = localStorage.getItem(`aicoder_messages_${appId}`);
    return saved ? JSON.parse(saved) : [];
  } catch (e) {
    console.error('加载对话历史失败:', e);
    return [];
  }
};

const prompt = ref('');
const messages = ref([]);
const loading = ref(false);
const showLogin = ref(false);
const showRegister = ref(false);
const showAppList = ref(false);
const showCreateAppModal = ref(false);
const currentAppId = ref(loadCurrentAppId());  // 初始化时从 localStorage 加载
const currentApp = ref(null);
const deploying = ref(false);
const downloading = ref(false);
const workflowLoading = ref(false);
const workflowMessages = ref([]);
const workflowAbortController = ref(null);
const workflowProgress = ref(0);
const workflowTotalSteps = ref(5);
const currentWorkflowNode = ref('');
const workflowNodes = ref([]);
const workflowExecuted = ref(false);  // 初始化时为 false，在 onMounted 中加载
const firstMessageSent = ref(false);
const chatMode = ref(false);
const previewUrl = ref('');
const deployUrls = ref(loadDeployUrls());

const loginForm = reactive({
  userAccount: '',
  userPassword: ''
});

const registerForm = reactive({
  userAccount: '',
  userPassword: '',
  checkPassword: ''
});

// 监听消息变化并保存
watch(messages, (newMessages) => {
  if (currentAppId.value) {
    saveMessages(currentAppId.value, newMessages);
  }
}, { deep: true });

const handleLoginSuccess = async () => {
  console.log('登录成功，开始刷新应用列表并显示');
  console.log('当前 isLoggedIn 值:', isLoggedIn.value);
  showLogin.value = false;
  await refreshAppList();
  // 自动显示应用列表
  showAppList.value = true;
  console.log('已设置 showAppList 为 true，当前值:', showAppList.value);
  console.log('当前 isLoggedIn 值:', isLoggedIn.value);
  console.log('当前 apps 列表:', apps.value);
};

const handleRegisterSuccess = () => {
  showRegister.value = false;
  showLogin.value = true;
};

const handleLogin = async () => {
  console.log('开始登录，账号:', loginForm.userAccount);
  try {
    console.log('调用 userStore.login...');
    const success = await userStore.login(loginForm.userAccount, loginForm.userPassword);
    console.log('登录结果:', success);
    if (success) {
      console.log('登录成功');
      handleLoginSuccess();
    } else {
      console.log('登录失败');
      alert('登录失败：账号或密码错误');
    }
  } catch (error) {
    console.error('登录异常:', error);
    alert('登录失败：' + error.message);
  }
};

const handleRegister = async () => {
  if (registerForm.userPassword !== registerForm.checkPassword) {
    alert('两次输入的密码不一致');
    return;
  }
  try {
    const data = await userApi.register(registerForm.userAccount, registerForm.userPassword, registerForm.checkPassword);
    if (data.code === 0) {
      handleRegisterSuccess();
    } else {
      alert('注册失败：' + data.message);
    }
  } catch (error) {
    alert('注册失败：' + error.message);
  }
};

const handleLogout = async () => {
  await logout();
  messages.value = [];
  currentAppId.value = null;
  saveCurrentAppId(null);  // 清除持久化的 appId
  alert('登出成功');
};

const handleCreateAppSuccess = async () => {
  await refreshAppList();
  alert('应用创建成功！请从应用列表中选择该应用开始生成代码');
};

const formatTime = (time) => {
  if (!time) return '';
  const date = new Date(time);
  return date.toLocaleString();
};

// 选择应用 - 关键修复：保存到 localStorage
const selectApp = (appId) => {
  currentAppId.value = appId;
  saveCurrentAppId(appId);  // 保存到 localStorage，实现持久化
  
  const app = apps.value.find(app => app.id === appId);
  if (app) {
    currentApp.value = app;
  }
  
  messages.value = loadMessages(appId);
  prompt.value = '';
  workflowMessages.value = [];
  workflowProgress.value = 0;
  currentWorkflowNode.value = '';
  workflowNodes.value = [];
  // 关键修复：不要立即重置 workflowExecuted，而是从 localStorage 加载真实状态
  // 这样工作流执行完成后，重新打开应用会显示发送消息的界面
  workflowExecuted.value = loadWorkflowExecuted();
  console.log('[selectApp] 加载 workflowExecuted 状态:', workflowExecuted.value, 'appId:', appId);
  firstMessageSent.value = false;
  chatMode.value = false;
  previewUrl.value = '';
};

const handleEnterKey = () => {
  if (!workflowExecuted.value) {
    executeWorkflow();
  } else {
    sendMessage();
  }
};

const getNodeStatusIcon = (status) => {
  switch (status) {
    case 'running': return '⏳';
    case 'completed': return '✅';
    case 'error': return '❌';
    default: return '⚪';
  }
};

// 部署应用 - 关键修复：显示确认对话框
const deployApp = async () => {
  if (!isLoggedIn.value) {
    alert('请先登录后再部署应用！');
    showLogin.value = true;
    return;
  }

  if (!currentAppId.value) {
    alert('部署失败：请先选择应用！');
    return;
  }

  // 显示当前部署的应用信息，要求确认
  const appName = currentApp.value?.appName || '未知应用';
  if (!confirm(`确定要部署应用"${appName}"吗？(ID: ${currentAppId.value})`)) {
    return;
  }

  deploying.value = true;
  try {
    console.log('部署应用，appId:', currentAppId.value);
    console.log('当前应用信息:', currentApp.value);
    const data = await appApi.deployApp(currentAppId.value);
    if (data.code === 0) {
      deployUrls.value[currentAppId.value] = data.data;
      saveDeployUrls(deployUrls.value);
      previewUrl.value = data.data;  // 设置预览 URL
      console.log('部署成功，URL:', data.data);
      console.log('previewUrl.value:', previewUrl.value);
      alert(`部署成功！\n\n访问地址：${data.data}\n\n可以点击"预览页面"按钮访问应用`);
      await refreshAppList();
    } else {
      if (data.message.includes('应用代码路径不存在')) {
        alert('部署失败：应用暂无执行工作流，没有生成代码，请先执行工作流生成代码');
      } else if (data.message.includes('未登录')) {
        alert('部署失败：请先登录后再部署应用！');
        showLogin.value = true;
      } else {
        alert('部署失败：' + (data.message || '未知错误'));
      }
    }
  } catch (error) {
    if (error.message.includes('未登录')) {
      sessionStorage.removeItem('isLoggedIn');
      window.dispatchEvent(new CustomEvent('show-login'));
    } else {
      alert('部署失败：' + error.message);
    }
  } finally {
    deploying.value = false;
  }
};

// 下载代码
const downloadCode = async () => {
  if (!currentAppId.value) {
    alert('请先选择应用！');
    return;
  }

  downloading.value = true;
  try {
    console.log('下载代码，appId:', currentAppId.value);
    const response = await appApi.downloadApp(currentAppId.value);
    const blob = await response.blob();
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    let filename = currentAppId.value + '.zip';
    if (currentApp.value) {
      filename = currentApp.value.appName + '.zip';
    }
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    window.URL.revokeObjectURL(url);
    document.body.removeChild(a);
    alert('下载成功！');
  } catch (error) {
    console.error('下载失败:', error);
    alert('下载失败：' + error.message);
  } finally {
    downloading.value = false;
  }
};

// 打开预览
const openPreview = () => {
  if (previewUrl.value) {
    window.open(previewUrl.value, '_blank');
  }
};

// 发送消息
const sendMessage = async () => {
  if (!prompt.value.trim()) return;
  
  const userMessage = {
    role: 'user',
    content: prompt.value,
    time: new Date().toLocaleTimeString()
  };
  
  messages.value.push(userMessage);
  const userInput = prompt.value;
  prompt.value = '';
  loading.value = true;

  try {
    if (!firstMessageSent.value) {
      firstMessageSent.value = true;
      chatMode.value = true;
    }

    const isModification = messages.value.filter(m => m.role === 'user').length > 1;
    console.log('发送代码' + (isModification ? '修改' : '生成') + '请求，appId:', currentAppId.value, 'prompt:', userInput);
    
    // 已移除纯聊天检测逻辑，所有消息都发送到后端处理
    // 这样可以确保用户的修改请求能够正确到达后端 AI
    console.log('直接发送请求到后端，appId:', currentAppId.value);
    
    workflowAbortController.value = new AbortController();
    const body = isModification
      ? await appApi.modifyCode(currentAppId.value, userInput, workflowAbortController.value.signal)
      : await appApi.generateCode(currentAppId.value, userInput, workflowAbortController.value.signal);
    
    const reader = body.getReader();
    const decoder = new TextDecoder();
    
    let fullCode = '';
    const aiMessage = {
      role: 'ai',
      content: '',
      code: '',
      time: new Date().toLocaleTimeString()
    };
    messages.value.push(aiMessage);
    const aiMessageIndex = messages.value.length - 1;

    while (true) {
      const { done, value } = await reader.read();
      if (done) break;

      const chunk = decoder.decode(value, { stream: true });
      const lines = chunk.split('\n');
      
      for (const line of lines) {
        const trimmedLine = line.trim();
        if (trimmedLine.startsWith('data:')) {
          try {
            // 处理 data: 后面的内容（去掉 'data:' 前缀和空格）
            const dataStr = trimmedLine.substring(5).trim();
            if (dataStr) {
              const data = JSON.parse(dataStr);
              console.log('收到 SSE 数据:', data);
              
              // 优先处理 content 字段
              if (data.content) {
                aiMessage.content += data.content;
              }
              // 处理 code 字段（用于代码生成）
              if (data.code) {
                fullCode += data.code;
                aiMessage.code = fullCode;
              }
              // 处理工具调用消息（如果有 name 字段，说明是工具调用）
              if (data.name) {
                // 工具调用消息，添加友好的提示信息
                const toolName = data.name;
                if (toolName === 'writeFile' || toolName === 'modifyFile') {
                  aiMessage.content += `\n\n✅ 已修改文件：${data.arguments?.relativeFilePath || '未知文件'}`;
                } else if (toolName === 'readFile') {
                  aiMessage.content += `\n\n📖 已读取文件：${data.arguments?.relativeFilePath || '未知文件'}`;
                } else if (toolName === 'readDir') {
                  aiMessage.content += `\n\n📁 已读取目录：${data.arguments?.relativeDirPath || '项目根目录'}`;
                } else if (toolName === 'deleteFile') {
                  aiMessage.content += `\n\n🗑️  已删除文件：${data.arguments?.relativeFilePath || '未知文件'}`;
                } else if (toolName === 'exit') {
                  aiMessage.content += `\n\n✨ 代码修改完成！`;
                } else {
                  // 其他工具调用，显示通用提示
                  aiMessage.content += `\n\n🔧 正在执行：${toolName}...`;
                }
              }
              
              // 如果没有 content 也没有 name，但有其他字段，可能是工具调用的原始数据
              if (!data.content && !data.name && Object.keys(data).length > 0) {
                console.log('收到工具调用数据:', data);
                // 尝试从 arguments 中提取文件名
                if (data.arguments?.relativeFilePath) {
                  aiMessage.content += `\n\n📝 操作文件：${data.arguments.relativeFilePath}`;
                }
              }
            }
          } catch (e) {
            // 忽略解析错误，但记录日志
            console.log('SSE 数据解析错误:', e, '原始数据:', trimmedLine);
          }
        }
      }
      
      // 如果流结束时还没有任何内容，但有工具调用，说明工具执行成功但没有 AI 回复
      // 这是 LangChain4j 框架的特性：工具执行结果不会通过流返回
      if (aiMessage.content.trim() === '' && aiMessage.code?.trim() === '') {
        console.log('检测到工具调用但没有 AI 回复，添加友好提示');
        aiMessage.content = '✅ 代码修改已完成！\n\n请按照以下步骤操作：\n1. 点击底部的"部署应用"按钮\n2. 等待部署完成后，点击"预览页面"查看最新效果';
      }
      
      messages.value[aiMessageIndex] = { ...aiMessage };
    }

    if (currentAppId.value) {
      saveMessages(currentAppId.value, messages.value);
    }
    
    // 提示用户重新部署来预览修改效果
    console.log('检查是否需要提示部署：currentApp =', currentApp.value);
    console.log('deployKey =', currentApp?.value?.deployKey);
    
    if (currentApp?.value?.deployKey) {
      console.log('应用已部署过，准备弹出提示框');
      setTimeout(() => {
        const needRedeploy = confirm('代码已修改完成！是否需要重新部署来预览最新效果？\n\n点击"确定"立即部署，或点击"取消"稍后手动部署。');
        if (needRedeploy) {
          deployApp();
        }
      }, 1000);
    } else {
      console.log('应用未部署过，不显示提示');
    }
  } catch (error) {
    if (error.name === 'AbortError') {
      console.log('生成代码被取消');
      if (messages.value.length > 0) {
        messages.value.pop();
      }
    } else {
      console.error('生成代码失败:', error);
      alert('生成代码失败：' + error.message);
    }
  } finally {
    loading.value = false;
    workflowAbortController.value = null;
  }
};

// 执行工作流 - 关键修复：不再自动创建应用，强制用户选择
const executeWorkflow = async () => {
  if (!prompt.value.trim()) {
    alert('请输入工作流提示词');
    return;
  }

  // 关键修复：如果没有选中应用，提示用户选择，而不是自动创建
  if (!currentAppId.value) {
    alert('请先选择应用！\n\n1. 点击"应用列表"按钮\n2. 选择要生成代码的应用\n3. 然后再执行工作流');
    showAppList.value = true;
    return;
  }

  workflowLoading.value = true;
  workflowMessages.value = [];
  workflowProgress.value = 0;
  currentWorkflowNode.value = '';
  workflowNodes.value = [];
  
  workflowAbortController.value = new AbortController();

  try {
    console.log('执行工作流，appId:', currentAppId.value, 'prompt:', prompt.value);
    const body = await workflowApi.executeWorkflowWithSse(prompt.value, currentAppId.value, workflowAbortController.value.signal);
    const reader = body.getReader();
    const decoder = new TextDecoder();
    
    // 添加超时机制（10 分钟，确保 Logo 生成有充足时间）
    const timeoutPromise = new Promise((_, reject) => {
      setTimeout(() => reject(new Error('工作流执行超时，请刷新页面重试')), 10 * 60 * 1000);
    });
    
    const readStream = async () => {
      let lastEventTime = Date.now();
      const maxIdleTime = 3000; // 3 秒无数据就认为流结束
      
      while (true) {
        try {
          const { done, value } = await reader.read();
          
          if (done) {
            console.log('流读取完成');
            // 即使没有收到 workflow_completed 事件，也要更新进度为 100%
            workflowProgress.value = 100;
            break;
          }
          
          lastEventTime = Date.now();
          const chunk = decoder.decode(value, { stream: true });
          console.log('收到工作流数据:', chunk);
          
          // 按行分割并处理每个 SSE 事件
          const lines = chunk.split('\n');
          let currentEvent = null;
          let currentData = '';
          
          for (const line of lines) {
            const trimmedLine = line.trim();
            
            // 跳过空行（事件分隔符）
            if (trimmedLine === '') {
              if (currentEvent && currentData) {
                processSseEvent(currentEvent, currentData);
                currentEvent = null;
                currentData = '';
              }
              continue;
            }
            
            // 解析 event 行
            if (trimmedLine.startsWith('event:')) {
              currentEvent = trimmedLine.substring(6).trim();
            } 
            // 解析 data 行
            else if (trimmedLine.startsWith('data:')) {
              currentData = trimmedLine.substring(5).trim();
              // 如果有 event 和 data，立即处理
              if (currentEvent && currentData) {
                processSseEvent(currentEvent, currentData);
                currentEvent = null;
                currentData = '';
              }
            }
          }
          
          // 处理剩余的事件
          if (currentEvent && currentData) {
            processSseEvent(currentEvent, currentData);
          }
        } catch (err) {
          console.error('读取流时出错:', err);
          throw err;
        }
      }
    };
    
    await Promise.race([readStream(), timeoutPromise]);

    alert('工作流执行完成！');
    workflowExecuted.value = true;
    // 关键修复：保存到 localStorage，这样刷新页面后状态不会丢失
    saveWorkflowExecuted(true);
    console.log('[executeWorkflow] 工作流执行完成，保存 workflowExecuted 状态为 true, appId:', currentAppId.value);
    workflowMessages.value = [];
    workflowProgress.value = 0;
    currentWorkflowNode.value = '';
    workflowNodes.value = [];
    await refreshAppList();
  } catch (error) {
    if (error.name === 'AbortError') {
      console.log('工作流执行被取消');
    } else {
      console.error('工作流执行失败:', error);
      alert('工作流执行失败：' + error.message);
    }
  } finally {
    // 无论成功还是失败，都要重置状态
    workflowLoading.value = false;
    workflowAbortController.value = null;
  }
};

// 处理 SSE 事件
const processSseEvent = (event, data) => {
  // 过滤掉 ping 事件
  if (event === 'ping') {
    return;
  }
  
  try {
    const parsedData = JSON.parse(data);
    let messageContent = '';
    
    switch (event) {
      case 'workflow_start':
        messageContent = `开始执行：${parsedData.message || '代码生成工作流'}`;
        currentWorkflowNode.value = '准备中...';
        workflowNodes.value = [
          { id: 'preparing', name: '准备中', status: 'running',
            startTime: new Date().toLocaleTimeString(),
            endTime: '',
            result: ''
          }
        ];
        break;
      case 'step_completed':
        console.log('收到 step_completed 事件:', parsedData);
        const stepName = parsedData.currentStep || `步骤${parsedData.stepNumber || ''}`;
        messageContent = `步骤完成：${stepName}`;
        const completedNode = workflowNodes.value.find(node => node.status === 'running');
        if (completedNode) {
          completedNode.status = 'completed';
          completedNode.endTime = new Date().toLocaleTimeString();
          completedNode.result = '完成';
        }
        currentWorkflowNode.value = '';
        break;
      case 'workflow_completed':
        console.log('收到 workflow_completed 事件:', parsedData);
        messageContent = `工作流完成：${parsedData.message}`;
        workflowProgress.value = 100;
        currentWorkflowNode.value = '';
        
        // 关键修复：先保存 appId，再保存 workflowExecuted
        if (parsedData.appId) {
          currentAppId.value = parsedData.appId;
          saveCurrentAppId(parsedData.appId);  // 先保存到 localStorage
          console.log('工作流完成，保存 appId:', parsedData.appId);
        }
        
        workflowExecuted.value = true;  // 设置工作流已执行标志
        saveWorkflowExecuted(true);  // 再保存到 localStorage（此时 appId 已存在）
        console.log('workflowExecuted 已设置为 true，当前值:', workflowExecuted.value, 'appId:', currentAppId.value);
        
        // 刷新应用列表并查找当前应用
        refreshAppList().then(() => {
          const app = apps.value.find(app => app.id === parsedData.appId);
          if (app) {
            currentApp.value = app;
          }
        });
        
        workflowNodes.value.forEach(node => {
          if (node.status === 'running') {
            node.status = 'completed';
            node.endTime = new Date().toLocaleTimeString();
          }
        });
        break;
      case 'workflow_error':
        messageContent = `工作流错误：${parsedData.message}`;
        if (parsedData.error) {
          messageContent += `\n错误详情：${parsedData.error}`;
        }
        currentWorkflowNode.value = '';
        workflowNodes.value.forEach(node => {
          if (node.status === 'running') {
            node.status = 'error';
            node.endTime = new Date().toLocaleTimeString();
            node.result = parsedData.message;
          }
        });
        break;
      default:
        // 忽略未知事件，不显示
        return;
    }
    
    workflowMessages.value.push({
      time: new Date().toLocaleTimeString(),
      content: messageContent
    });
    
    const workflowContainer = document.querySelector('.workflow-messages');
    if (workflowContainer) {
      workflowContainer.scrollTo({
        top: workflowContainer.scrollHeight,
        behavior: 'smooth'
      });
    }
  } catch (error) {
    console.error('解析 SSE 事件失败:', error);
    workflowMessages.value.push({
      time: new Date().toLocaleTimeString(),
      content: `原始数据：${data}`
    });
  }
};

// 初始化
onMounted(() => {
  if (isLoggedIn.value) {
    // 先刷新应用列表，等待完成后再加载应用信息
    refreshAppList().then(() => {
      // 如果 localStorage 中有 appId，加载对应的应用信息
      if (currentAppId.value) {
        // 修复：使用 == 而不是 === 进行类型转换比较
        const app = apps.value.find(app => app.id == currentAppId.value);
        if (app) {
          currentApp.value = app;
          console.log('加载应用信息成功:', app);
          messages.value = loadMessages(currentAppId.value);
          // 关键修复：重新加载工作流执行状态
          workflowExecuted.value = loadWorkflowExecuted();
          console.log('页面刷新后加载 workflowExecuted 状态:', workflowExecuted.value, 'appId:', currentAppId.value);
        } else {
          console.warn('未找到应用，appId:', currentAppId.value, '应用列表:', apps.value);
        }
      }
    });
  }
});
</script>

<style scoped>
.app {
  min-height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 100%);
  color: #fff;
}

.header {
  background: rgba(255, 255, 255, 0.05);
  padding: 1.5rem 2rem;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header h1 {
  margin: 0;
  font-size: 1.8rem;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.header p {
  margin: 0;
  color: rgba(255, 255, 255, 0.7);
  font-size: 0.9rem;
}

.header-actions {
  display: flex;
  gap: 1rem;
}

.main {
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem;
}

.card {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  padding: 2rem;
  border: 1px solid rgba(255, 255, 255, 0.1);
  margin-bottom: 2rem;
}

.app-info-section {
  margin-bottom: 2rem;
  padding-bottom: 1.5rem;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.app-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.app-basic-info h2 {
  margin: 0 0 0.5rem 0;
  color: #646cff;
}

.app-meta {
  display: flex;
  gap: 1.5rem;
}

.app-meta p {
  margin: 0;
  color: rgba(255, 255, 255, 0.6);
  font-size: 0.85rem;
}

.app-cover {
  width: 120px;
  height: 80px;
  border-radius: 8px;
  overflow: hidden;
}

.app-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.workflow-section {
  background: rgba(102, 126, 234, 0.05);
  border-radius: 8px;
  padding: 1.5rem;
  margin-bottom: 2rem;
  border: 1px solid rgba(102, 126, 234, 0.2);
}

.workflow-section h3 {
  margin: 0 0 1rem 0;
  color: #667eea;
  font-size: 1.1rem;
}

.workflow-section h4 {
  margin: 1rem 0 0.5rem 0;
  color: rgba(255, 255, 255, 0.8);
  font-size: 0.95rem;
}

.current-workflow-node {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.75rem;
  background: rgba(102, 126, 234, 0.1);
  border-radius: 6px;
  margin-bottom: 1rem;
}

.current-node-indicator {
  color: #667eea;
  font-size: 1.2rem;
  animation: pulse 1.5s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.current-node-text {
  color: rgba(255, 255, 255, 0.9);
}

.node-label {
  color: rgba(255, 255, 255, 0.6);
  margin-right: 0.5rem;
}

.workflow-progress-container {
  display: flex;
  align-items: center;
  gap: 1rem;
  margin-bottom: 1rem;
}

.workflow-progress-bar {
  flex: 1;
  height: 8px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
  overflow: hidden;
}

.workflow-progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  transition: width 0.3s ease;
}

.workflow-progress-text {
  color: #667eea;
  font-weight: bold;
  min-width: 50px;
  text-align: right;
}

.workflow-nodes-list {
  margin-bottom: 1rem;
}

.nodes-container {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.workflow-node-item {
  display: flex;
  align-items: flex-start;
  gap: 0.75rem;
  padding: 0.75rem;
  background: rgba(255, 255, 255, 0.03);
  border-radius: 6px;
  border: 1px solid rgba(255, 255, 255, 0.05);
}

.workflow-node-item.running {
  border-color: rgba(102, 126, 234, 0.3);
  background: rgba(102, 126, 234, 0.05);
}

.workflow-node-item.completed {
  border-color: rgba(34, 197, 94, 0.3);
  background: rgba(34, 197, 94, 0.05);
}

.workflow-node-item.error {
  border-color: rgba(239, 68, 68, 0.3);
  background: rgba(239, 68, 68, 0.05);
}

.node-status-indicator {
  font-size: 1.1rem;
  min-width: 24px;
}

.node-status-indicator.running {
  animation: pulse 1.5s infinite;
}

.node-info {
  flex: 1;
}

.node-name {
  color: rgba(255, 255, 255, 0.9);
  font-weight: 500;
  margin-bottom: 0.25rem;
}

.node-time {
  color: rgba(255, 255, 255, 0.5);
  font-size: 0.8rem;
  margin-bottom: 0.25rem;
}

.node-result {
  color: rgba(255, 255, 255, 0.6);
  font-size: 0.85rem;
}

.workflow-messages {
  max-height: 200px;
  overflow-y: auto;
  padding: 0.75rem;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 6px;
}

.workflow-message {
  padding: 0.5rem 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
  font-size: 0.85rem;
}

.workflow-message:last-child {
  border-bottom: none;
}

.workflow-message-time {
  color: rgba(255, 255, 255, 0.4);
  font-size: 0.75rem;
  margin-bottom: 0.25rem;
}

.workflow-message-content {
  color: rgba(255, 255, 255, 0.8);
}

.chat-history {
  max-height: 500px;
  overflow-y: auto;
  margin-bottom: 2rem;
  padding: 1rem;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 8px;
}

.empty-chat {
  text-align: center;
  padding: 3rem 1rem;
  color: rgba(255, 255, 255, 0.5);
}

.message {
  display: flex;
  gap: 1rem;
  margin-bottom: 1.5rem;
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.85rem;
  font-weight: bold;
  flex-shrink: 0;
}

.message.user .message-avatar {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.message.ai .message-avatar {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.message-content {
  max-width: 70%;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  padding: 1rem;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.message.user .message-content {
  background: rgba(102, 126, 234, 0.15);
  border-color: rgba(102, 126, 234, 0.3);
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
  font-size: 0.8rem;
}

.message-role {
  font-weight: bold;
  color: #646cff;
}

.message-time {
  color: rgba(255, 255, 255, 0.5);
}

.message-body {
  color: rgba(255, 255, 255, 0.9);
  line-height: 1.6;
  white-space: pre-wrap;
}

.loading-message {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 1rem;
  color: rgba(255, 255, 255, 0.6);
}

.loading-dots {
  display: flex;
  gap: 0.25rem;
}

.loading-dots span {
  width: 6px;
  height: 6px;
  background: #646cff;
  border-radius: 50%;
  animation: bounce 1.4s infinite ease-in-out;
}

.loading-dots span:nth-child(1) { animation-delay: -0.32s; }
.loading-dots span:nth-child(2) { animation-delay: -0.16s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0); }
  40% { transform: scale(1); }
}

.chat-input {
  margin-top: 2rem;
}

.input-hint {
  margin-bottom: 0.75rem;
  padding: 0.75rem;
  background: rgba(102, 126, 234, 0.1);
  border-radius: 6px;
  border: 1px solid rgba(102, 126, 234, 0.2);
}

.input-hint p {
  margin: 0;
  color: rgba(255, 255, 255, 0.7);
  font-size: 0.9rem;
}

.input-wrapper {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  overflow: hidden;
}

.input-wrapper textarea {
  width: 100%;
  background: transparent;
  border: none;
  color: #fff;
  padding: 1rem;
  font-size: 1rem;
  font-family: inherit;
  resize: none;
  outline: none;
}

.input-wrapper textarea:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.75rem 1rem;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(0, 0, 0, 0.2);
}

.action-buttons {
  display: flex;
  gap: 0.75rem;
}

.hint-text {
  color: rgba(255, 255, 255, 0.4);
  font-size: 0.8rem;
}

.action-section {
  margin-top: 2rem;
  padding-top: 1.5rem;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.action-buttons-row {
  display: flex;
  gap: 1rem;
  flex-wrap: wrap;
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

.primary-button:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.primary-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  transform: none;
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

.secondary-button:hover:not(:disabled) {
  background: rgba(100, 108, 255, 0.1);
}

.secondary-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal {
  background: #1a1a2e;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  padding: 2rem;
  min-width: 400px;
  max-width: 500px;
}

.modal h2 {
  margin: 0 0 1.5rem 0;
  color: #646cff;
  text-align: center;
}

.modal input {
  width: 100%;
  padding: 0.75rem;
  margin-bottom: 1rem;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 6px;
  color: #fff;
  font-size: 1rem;
}

.modal button {
  width: 100%;
  margin-bottom: 0.5rem;
}

.app-actions {
  display: flex;
  gap: 1rem;
  margin-top: 1.5rem;
}

.empty-apps {
  text-align: center;
  padding: 2rem;
  color: rgba(255, 255, 255, 0.7);
}
</style>
