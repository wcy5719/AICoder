<template>
  <div class="code-result">
    <div class="code-header">
      <h3>生成结果</h3>
      <div class="code-header-actions">
        <button @click="copyCode" class="icon-button" title="复制代码">
          📋
        </button>
        <button @click="toggleCodeExpand" class="icon-button" title="展开/折叠">
          {{ codeExpanded ? '📑' : '📄' }}
        </button>
      </div>
    </div>
    <div class="code-editor">
      <div class="code-line-numbers">
        <div v-for="i in code.split('\n').length" :key="i" class="line-number">{{ i }}</div>
      </div>
      <pre class="code-content" :class="{ 'code-collapsed': !codeExpanded }" v-html="highlightCode(code)"></pre>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';

const props = defineProps({
  code: {
    type: String,
    default: ''
  }
});

const codeExpanded = ref(true);

// 代码语法高亮处理
const highlightCode = (code) => {
  if (!code) return '';
  // 简单的语法高亮处理
  return code
    .replace(/(function|const|let|var|if|else|for|while|return|import|export|class|extends|async|await|try|catch|finally|switch|case|default)/g, '<span style="color: #646cff;">$1</span>')
    .replace(/(\/\*[\s\S]*?\*\/|\/\/.*$)/gm, '<span style="color: #6a9955;">$1</span>')
    .replace(/("[^"]*"|'[^']*')/g, '<span style="color: #ce9178;">$1</span>')
    .replace(/(\d+)/g, '<span style="color: #b5cea8;">$1</span>')
    .replace(/(\{ | \} |\[ | \] |\( | \))/g, '<span style="color: #d4d4d4;">$1</span>');
};

// 复制代码
const copyCode = () => {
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
.code-result {
  margin-top: 1.5rem;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 1rem;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 8px 8px 0 0;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-bottom: none;
}

.code-header h3 {
  margin: 0;
  color: #646cff;
  font-size: 1.2rem;
}

.code-header-actions {
  display: flex;
  gap: 0.5rem;
}

.icon-button {
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 4px;
  padding: 0.5rem;
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 1rem;
}

.icon-button:hover {
  background: rgba(255, 255, 255, 0.2);
  transform: translateY(-1px);
}

.code-editor {
  display: flex;
  background: rgba(0, 0, 0, 0.3);
  border-radius: 0 0 8px 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  overflow: hidden;
  position: relative;
  align-items: flex-start;
}

.code-line-numbers {
  background: rgba(0, 0, 0, 0.4);
  padding: 1rem 0.5rem;
  text-align: right;
  border-right: 1px solid rgba(255, 255, 255, 0.1);
  user-select: none;
  overflow: hidden;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.line-number {
  color: rgba(255, 255, 255, 0.5);
  font-family: 'Courier New', Courier, monospace;
  font-size: 0.9rem;
  line-height: 1.4;
  padding: 0 0.5rem;
  white-space: nowrap;
  margin: 0;
}

.code-content {
  flex: 1;
  padding: 1rem;
  margin: 0;
  overflow-x: auto;
  max-height: 500px;
  overflow-y: auto;
  font-family: 'Courier New', Courier, monospace;
  font-size: 0.9rem;
  line-height: 1.4;
  color: #ffffff;
  min-width: 0; /* 确保flex子元素能够正确收缩 */
  word-wrap: break-word; /* 长行自动换行 */
  white-space: pre-wrap; /* 保留空白但允许换行 */
  word-break: break-all; /* 单词过长时强制换行 */
  box-sizing: border-box;
  position: relative;
  flex-shrink: 1;
  flex-grow: 1;
  min-height: 0;
}

.code-content::after {
  content: '';
  display: block;
  height: 1px;
  width: 100%;
  margin-top: -1px;
  visibility: hidden;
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
