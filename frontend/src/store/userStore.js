// 用户状态管理
import { ref } from 'vue';
import { userApi, appApi } from '../services/api';

const isLoggedIn = ref(sessionStorage.getItem('isLoggedIn') === 'true');
const userInfo = ref(null);
const apps = ref([]);

// 登录
const login = async (userAccount, userPassword) => {
  try {
    const data = await userApi.login(userAccount, userPassword);
    if (data.code === 0) {
      sessionStorage.setItem('isLoggedIn', 'true');
      isLoggedIn.value = true;
      userInfo.value = data.data;
      await getAppList();
      return true;
    }
    return false;
  } catch (error) {
    console.error('登录失败:', error);
    throw error;
  }
};

// 注册
const register = async (userAccount, userPassword, checkPassword) => {
  try {
    const data = await userApi.register(userAccount, userPassword, checkPassword);
    return data.code === 0;
  } catch (error) {
    console.error('注册失败:', error);
    throw error;
  }
};

// 登出
const logout = async () => {
  try {
    const data = await userApi.logout();
    if (data.code === 0) {
      sessionStorage.removeItem('isLoggedIn');
      isLoggedIn.value = false;
      userInfo.value = null;
      apps.value = [];
      return true;
    }
    return false;
  } catch (error) {
    console.error('登出失败:', error);
    return false;
  }
};

// 获取应用列表
const getAppList = async () => {
  try {
    const data = await appApi.getAppList();
    if (data.code === 0) {
      apps.value = data.data;
    }
  } catch (error) {
    console.error('获取应用列表失败:', error);
  }
};

// 刷新应用列表
const refreshAppList = async () => {
  await getAppList();
};

export const useUserStore = () => {
  return {
    isLoggedIn,
    userInfo,
    apps,
    login,
    register,
    logout,
    getAppList,
    refreshAppList
  };
};
