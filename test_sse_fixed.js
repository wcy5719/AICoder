// 测试SSE连接的简单脚本
const http = require('http');

console.log('开始测试SSE连接...');

const prompt = 'appId: 1, prompt: 创建一个简单的Hello World页面';
const encodedPrompt = encodeURIComponent(prompt);

const options = {
  hostname: 'localhost',
  port: 8123,
  path: `/api/workflow/execute-sse?prompt=${encodedPrompt}`,
  method: 'GET',
  headers: {
    'Accept': 'text/event-stream'
  }
};

const req = http.request(options, (res) => {
  console.log('状态码:', res.statusCode);
  console.log('响应头:', res.headers);
  
  if (res.statusCode !== 200) {
    console.error('连接失败，状态码:', res.statusCode);
    return;
  }
  
  console.log('SSE连接成功，开始接收事件...');
  
  let buffer = '';
  
  res.on('data', (chunk) => {
    buffer += chunk.toString();
    
    // 处理SSE事件
    const lines = buffer.split('\n');
    buffer = lines.pop(); // 保留最后一行（可能不完整）
    
    for (const line of lines) {
      if (line.trim()) {
        console.log('收到数据:', line);
      }
    }
  });
  
  res.on('end', () => {
    console.log('SSE连接关闭');
  });
  
  res.on('error', (error) => {
    console.error('SSE连接错误:', error);
  });
});

req.on('error', (error) => {
  console.error('请求错误:', error);
});

// 设置5秒超时
req.setTimeout(5000, () => {
  console.log('测试完成，关闭连接');
  req.destroy();
});

req.end();
