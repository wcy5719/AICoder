<template>
  <div class="stream-code-editor">
    <div class="code-header">
      <h3>生成结果</h3>
      <div class="code-header-actions">
        <button @click="copyCode" class="icon-button" title="复制代码" :disabled="!code">
          📋
        </button>
        <button @click="toggleCodeExpand" class="icon-button" title="展开/折叠">
          {{ codeExpanded ? '📑' : '📄' }}
        </button>
      </div>
    </div>
    <div class="code-editor-container">
      <div class="code-line-numbers" ref="lineNumbersRef">
        <div v-for="i in lineCount" :key="i" class="line-number">{{ i }}</div>
      </div>
      <pre class="code-content" :class="{ 'code-collapsed': !codeExpanded }" v-html="highlightedCode" ref="codeContentRef"></pre>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted } from 'vue';

const props = defineProps({
  code: {
    type: String,
    default: ''
  }
});

const codeExpanded = ref(true);
const lineNumbersRef = ref(null);
const codeContentRef = ref(null);

// 计算行数
const lineCount = computed(() => {
  if (!props.code) return 1;
  return props.code.split('\n').length;
});

// 代码语法高亮处理
const highlightedCode = computed(() => {
  if (!props.code) return '';
  // 简单的语法高亮处理
  return props.code
    .replace(/(function|const|let|var|if|else|for|while|return|import|export|class|extends|async|await|try|catch|finally|switch|case|default)/g, '<span style="color: #646cff;">$1</span>')
    .replace(/(\/\*[\s\S]*?\*\/|\/\/.*$)/gm, '<span style="color: #6a9955;">$1</span>')
    .replace(/("[^"]*"|'[^']*')/g, '<span style="color: #ce9178;">$1</span>')
    .replace(/(\d+)/g, '<span style="color: #b5cea8;">$1</span>')
    .replace(/(\{ | \} |\[ | \] |\( | \))/g, '<span style="color: #d4d4d4;">$1</span>');
});

// 同步行号区域和代码内容区域的高度
const syncHeights = async () => {
  await nextTick();
  if (codeContentRef.value && lineNumbersRef.value) {
    const codeHeight = codeContentRef.value.scrollHeight;
    lineNumbersRef.value.style.height = `${codeHeight}px`;
  }
};

// 监听代码变化
watch(() => props.code, syncHeights);

// 监听展开/折叠状态变化
watch(codeExpanded, syncHeights);

// 组件挂载后同步高度
onMounted(async () => {
  await syncHeights();
});

// 复制代码
const copyCode = () => {
  if (!props.code) return;
  navigator.clipboard.writeText(props.code)
    .then(() => alert('代码已复制到剪贴板'))
    .catch(err => console.error('复制失败:', err));
};

// 切换代码展开/折叠
const toggleCodeExpand = () => {
  codeExpanded.value = !codeExpanded.value;
};
</script>

<style scoped>
.stream-code-editor {
  margin-top: 1rem;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.8rem 1rem;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 8px 8px 0 0;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-bottom: none;
}

.code-header h3 {
  margin: 0;
  color: #646cff;
  font-size: 1rem;
  font-weight: 600;
}

.code-header-actions {
  display: flex;
  gap: 0.5rem;
}

.icon-button {
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 4px;
  padding: 0.4rem;
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 0.9rem;
}

.icon-button:hover {
  background: rgba(255, 255, 255, 0.2);
  transform: translateY(-1px);
}

.icon-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.code-editor-container {
  display: flex;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 0 0 8px 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  overflow: hidden;
  position: relative;
  min-height: 40px;
}

.code-line-numbers {
  background: rgba(0, 0, 0, 0.4);
  padding: 0.8rem 0.5rem;
  text-align: right;
  border-right: 1px solid rgba(255, 255, 255, 0.1);
  user-select: none;
  overflow: hidden;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  overflow-y: auto;
}

.code-line-numbers::-webkit-scrollbar {
  width: 4px;
}

.code-line-numbers::-webkit-scrollbar-track {
  background: rgba(0, 0, 0, 0.2);
}

.code-line-numbers::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.3);
  border-radius: 2px;
}

.line-number {
  color: rgba(255, 255, 255, 0.5);
  font-family: 'Courier New', Courier, monospace;
  font-size: 0.85rem;
  line-height: 1.4;
  padding: 0 0.5rem;
  white-space: nowrap;
  margin: 0;
  min-height: 16px;
}

.code-content {
  flex: 1;
  padding: 0.8rem;
  margin: 0;
  overflow-x: auto;
  max-height: 400px;
  overflow-y: auto;
  font-family: 'Courier New', Courier, monospace;
  font-size: 0.85rem;
  line-height: 1.4;
  color: #ffffff;
  min-width: 0;
  word-wrap: break-word;
  white-space: pre-wrap;
  word-break: break-all;
  box-sizing: border-box;
  position: relative;
  height: fit-content;
  min-height: 1.4rem;
}

/* 确保代码容器与内容高度匹配 */
.code-editor-container {
  display: flex;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 0 0 8px 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  overflow: hidden;
  position: relative;
  min-height: 40px;
  align-items: flex-start;
}

.code-content.code-collapsed {
  max-height: 200px;
}

.code-content::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

.code-content::-webkit-scrollbar-track {
  background: rgba(0, 0, 0, 0.2);
}

.code-content::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.3);
  border-radius: 4px;
}

.code-content::-webkit-scrollbar-thumb:hover {
  background: rgba(255, 255, 255, 0.5);
}
</style>