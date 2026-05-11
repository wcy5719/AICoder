// API服务层，封装所有后端API调用

const API_BASE_URL = '/api';

// 通用请求方法
const request = async (url, options = {}) => {
  const response = await fetch(`${API_BASE_URL}${url}`, {
    credentials: 'include',
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...options.headers
    }
  });

  if (!response.ok) {
    try {
      // 尝试解析JSON格式的错误信息
      const errorData = await response.json();
      // 检查是否是后端返回的错误格式
      if (errorData.error) {
        // 检查是否是未登录错误
        if (errorData.error.includes('未登录')) {
          // 更新登录状态为未登录
          sessionStorage.removeItem('isLoggedIn');
          // 触发登录弹窗
          window.dispatchEvent(new CustomEvent('show-login'));
        }
        throw new Error(errorData.error);
      } else if (errorData.message) {
        // 检查是否是未登录错误
        if (errorData.message.includes('未登录')) {
          // 更新登录状态为未登录
          sessionStorage.removeItem('isLoggedIn');
          // 触发登录弹窗
          window.dispatchEvent(new CustomEvent('show-login'));
        }
        throw new Error(errorData.message);
      } else {
        throw new Error(`HTTP错误: ${response.status} - ${JSON.stringify(errorData)}`);
      }
    } catch (e) {
      // 如果不是JSON格式，使用文本错误信息
      const errorText = await response.text();
      throw new Error(`HTTP错误: ${response.status} - ${errorText}`);
    }
  }

  return response.json();
};

// 用户相关API
export const userApi = {
  // 登录
  login: async (userAccount, userPassword) => {
    const data = await request('/user/login', {
      method: 'POST',
      body: JSON.stringify({ userAccount, userPassword })
    });
    return data;
  },

  // 注册
  register: async (userAccount, userPassword, checkPassword) => {
    const data = await request('/user/register', {
      method: 'POST',
      body: JSON.stringify({ userAccount, userPassword, checkPassword })
    });
    return data;
  },

  // 登出
  logout: async () => {
    const data = await request('/user/logout', {
      method: 'POST'
    });
    return data;
  }
};

// 应用相关API
export const appApi = {
  // 创建应用
  createApp: async (appName, initPrompt) => {
    const data = await request('/app/add', {
      method: 'POST',
      body: JSON.stringify({ appName, initPrompt })
    });
    return data;
  },

  // 生成代码
  generateCode: async (appId, message, signal) => {
    // 设置超时时间为30分钟，与后端保持一致
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 1800000); // 30分钟超时
    
    // 使用原始signal或controller.signal
    const finalSignal = signal || controller.signal;

    try {
      const response = await fetch(`${API_BASE_URL}/app/chat/gen/code?appId=${appId}&message=${encodeURIComponent(message)}`, {
        method: 'GET',
        headers: {
          'Accept': 'text/event-stream'
        },
        credentials: 'include',
        signal: finalSignal
      });

      if (!response.ok) {
        try {
          // 尝试解析JSON格式的错误信息
          const errorData = await response.json();
          // 检查是否是后端返回的错误格式
          if (errorData.error) {
            throw new Error(errorData.error);
          } else if (errorData.message) {
            throw new Error(errorData.message);
          } else {
            throw new Error(`HTTP错误: ${response.status} - ${JSON.stringify(errorData)}`);
          }
        } catch (e) {
          // 如果不是JSON格式，使用文本错误信息
          const errorText = await response.text();
          throw new Error(`HTTP错误: ${response.status} - ${errorText}`);
        }
      }

      // 清除超时
      clearTimeout(timeoutId);
      return response.body;
    } catch (error) {
      // 清除超时
      clearTimeout(timeoutId);
      throw error;
    }
  },

  // 修改代码 - 用于局部修改而非重新生成
  modifyCode: async (appId, message, signal) => {
    // 设置超时时间为30分钟，与后端保持一致
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 1800000); // 30分钟超时
    
    // 使用原始signal或controller.signal
    const finalSignal = signal || controller.signal;

    try {
      const response = await fetch(`${API_BASE_URL}/app/chat/modify/code?appId=${appId}&message=${encodeURIComponent(message)}`, {
        method: 'GET',
        headers: {
          'Accept': 'text/event-stream'
        },
        credentials: 'include',
        signal: finalSignal
      });

      if (!response.ok) {
        try {
          // 尝试解析JSON格式的错误信息
          const errorData = await response.json();
          // 检查是否是后端返回的错误格式
          if (errorData.error) {
            throw new Error(errorData.error);
          } else if (errorData.message) {
            throw new Error(errorData.message);
          } else {
            throw new Error(`HTTP错误: ${response.status} - ${JSON.stringify(errorData)}`);
          }
        } catch (e) {
          // 如果不是JSON格式，使用文本错误信息
          const errorText = await response.text();
          throw new Error(`HTTP错误: ${response.status} - ${errorText}`);
        }
      }

      // 清除超时
      clearTimeout(timeoutId);
      return response.body;
    } catch (error) {
      // 清除超时
      clearTimeout(timeoutId);
      throw error;
    }
  },

  // 部署应用
  deployApp: async (appId) => {
    const data = await request('/app/deploy', {
      method: 'POST',
      body: JSON.stringify({ appId })
    });
    return data;
  },

  // 下载应用
  downloadApp: async (appId) => {
    const response = await fetch(`${API_BASE_URL}/app/download/${appId}`, {
      method: 'GET',
      credentials: 'include'
    });

    if (!response.ok) {
      try {
        // 尝试解析JSON格式的错误信息
        const errorData = await response.json();
        // 检查是否是后端返回的错误格式
        if (errorData.error) {
          throw new Error(errorData.error);
        } else if (errorData.message) {
          throw new Error(errorData.message);
        } else {
          throw new Error(`HTTP错误: ${response.status} - ${JSON.stringify(errorData)}`);
        }
      } catch (e) {
        // 如果不是JSON格式，使用文本错误信息
        const errorText = await response.text();
        throw new Error(`HTTP错误: ${response.status} - ${errorText}`);
      }
    }

    return response;
  },

  // 更新应用
  updateApp: async (id, name) => {
    const data = await request('/app/update', {
      method: 'POST',
      body: JSON.stringify({ id, name })
    });
    return data;
  },

  // 获取应用列表
  getAppList: async () => {
    const data = await request('/app/list', {
      method: 'GET'
    });
    return data;
  },

  // 删除应用
  deleteApp: async (appId) => {
    const data = await request(`/app/delete/${appId}`, {
      method: 'DELETE'
    });
    return data;
  },

  // 获取应用代码
  getAppCode: async (appId) => {
    const data = await request(`/app/code/${appId}`, {
      method: 'GET'
    });
    return data;
  }
};

// 工作流相关API
export const workflowApi = {
  // 同步执行工作流
  executeWorkflow: async (prompt) => {
    const data = await request(`/workflow/execute?prompt=${encodeURIComponent(prompt)}`, {
      method: 'POST'
    });
    return data;
  },

  // 使用Flux流式执行工作流
  executeWorkflowFlux: async (prompt, signal) => {
    // 设置超时时间为10分钟
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 600000); // 10分钟超时
    
    // 使用原始signal或controller.signal
    const finalSignal = signal || controller.signal;

    try {
      const response = await fetch(`${API_BASE_URL}/workflow/execute-flux?prompt=${encodeURIComponent(prompt)}`, {
        method: 'GET',
        headers: {
          'Accept': 'text/event-stream'
        },
        credentials: 'include',
        signal: finalSignal
      });

      if (!response.ok) {
        try {
          // 尝试解析JSON格式的错误信息
          const errorData = await response.json();
          // 检查是否是后端返回的错误格式
          if (errorData.error) {
            throw new Error(errorData.error);
          } else if (errorData.message) {
            throw new Error(errorData.message);
          } else {
            throw new Error(`HTTP错误: ${response.status} - ${JSON.stringify(errorData)}`);
          }
        } catch (e) {
          // 如果不是JSON格式，使用文本错误信息
          const errorText = await response.text();
          throw new Error(`HTTP错误: ${response.status} - ${errorText}`);
        }
      }

      // 清除超时
      clearTimeout(timeoutId);
      return response.body;
    } catch (error) {
      // 清除超时
      clearTimeout(timeoutId);
      throw error;
    }
  },

  // 使用 SSE 流式执行工作流
  executeWorkflowWithSse: async (prompt, appId, signal) => {
    // 设置超时时间为 20 分钟，与后端保持一致
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 1200000); // 20 分钟超时
    
    // 使用原始 signal 或 controller.signal
    const finalSignal = signal || controller.signal;

    try {
      // 构建 URL 参数，添加 appId 参数
      // 使用 URLSearchParams 手动构建查询字符串，避免 URL 构造函数对相对路径的限制
      const params = new URLSearchParams();
      params.append('prompt', prompt);
      if (appId != null) {
        params.append('appId', appId.toString());
      }
      
      const queryString = params.toString();
      const fullUrl = `${API_BASE_URL}/workflow/execute-sse?${queryString}`;
      
      const response = await fetch(fullUrl, {
        method: 'GET',
        headers: {
          'Accept': 'text/event-stream'
        },
        credentials: 'include',
        signal: finalSignal
      });

      if (!response.ok) {
        try {
          // 尝试解析JSON格式的错误信息
          const errorData = await response.json();
          // 检查是否是后端返回的错误格式
          if (errorData.error) {
            // 检查是否是未登录错误
            if (errorData.error.includes('未登录')) {
              // 更新登录状态为未登录
              sessionStorage.removeItem('isLoggedIn');
              // 触发登录弹窗
              window.dispatchEvent(new CustomEvent('show-login'));
            }
            throw new Error(errorData.error);
          } else if (errorData.message) {
            // 检查是否是未登录错误
            if (errorData.message.includes('未登录')) {
              // 更新登录状态为未登录
              sessionStorage.removeItem('isLoggedIn');
              // 触发登录弹窗
              window.dispatchEvent(new CustomEvent('show-login'));
            }
            throw new Error(errorData.message);
          } else {
            throw new Error(`HTTP错误: ${response.status} - ${JSON.stringify(errorData)}`);
          }
        } catch (e) {
          // 如果不是JSON格式，使用文本错误信息
          try {
            const errorText = await response.text();
            // 检查是否是未登录错误
            if (errorText.includes('未登录')) {
              // 更新登录状态为未登录
              sessionStorage.removeItem('isLoggedIn');
              // 触发登录弹窗
              window.dispatchEvent(new CustomEvent('show-login'));
            }
            throw new Error(`HTTP错误: ${response.status} - ${errorText}`);
          } catch (textError) {
            // 如果读取body失败，直接抛出错误
            throw new Error(`HTTP错误: ${response.status}`);
          }
        }
      }

      // 清除超时
      clearTimeout(timeoutId);
      return response.body;
    } catch (error) {
      // 清除超时
      clearTimeout(timeoutId);
      // 检查是否是未登录错误
      if (error.message.includes('未登录')) {
        // 更新登录状态为未登录
        sessionStorage.removeItem('isLoggedIn');
        // 触发登录弹窗
        window.dispatchEvent(new CustomEvent('show-login'));
      }
      throw error;
    }
  }
};
