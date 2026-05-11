// 测试SSE连接的简单脚本
const fetch = (...args) => import('node-fetch').then(({default: fetch}) => fetch(...args));

async function testSSE() {
  console.log('开始测试SSE连接...');
  
  try {
    const response = await fetch('http://localhost:8123/api/workflow/execute-sse?prompt=appId: 1, prompt: 创建一个简单的Hello World页面', {
      method: 'GET',
      headers: {
        'Accept': 'text/event-stream'
      },
      credentials: 'include'
    });

    if (!response.ok) {
      throw new Error(`HTTP错误: ${response.status} - ${await response.text()}`);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    
    console.log('SSE连接成功，开始接收事件...');
    
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;

      const chunk = decoder.decode(value, { stream: true });
      console.log('收到SSE事件:', chunk);
    }

    console.log('SSE连接关闭');
  } catch (error) {
    console.error('测试SSE失败:', error);
  }
}

testSSE();
