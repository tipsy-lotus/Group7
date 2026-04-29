import axios, {
  type AxiosRequestConfig,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios';
import router from '@/router';

interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

const service = axios.create({
  baseURL: 'http://localhost:8080/api',
  timeout: 10000,
});

service.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = localStorage.getItem('token');

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
  },
  (error) => Promise.reject(error),
);

service.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response) {
      const message = error.response.data?.message as string | undefined;

      switch (error.response.status) {
        case 401:
          alert('登录已过期，请重新登录');
          localStorage.removeItem('token');
          localStorage.removeItem('username');
          localStorage.removeItem('userId');
          void router.push('/login');
          break;
        case 403:
          alert(message || '您没有权限执行此操作');
          break;
        case 404:
          alert(message || '请求的资源不存在');
          break;
        case 409:
          alert(message || '请求冲突');
          break;
        default:
          alert(message || `请求失败（${error.response.status}）`);
      }
    } else {
      alert('网络异常，请检查后端服务或本地网络');
    }

    return Promise.reject(error);
  },
);

const unwrapResponse = <T>(response: AxiosResponse<ApiResponse<T>>) => {
  const res = response.data;

  if (res.code === 0) {
    return res.data;
  }

  if (res.code === 401) {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('userId');
    void router.push('/login');
  }

  throw new Error(res.message || '请求失败');
};

const http = {
  async get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
    const response = await service.get<ApiResponse<T>>(url, config);
    return unwrapResponse(response);
  },
  async post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
    const response = await service.post<ApiResponse<T>>(url, data, config);
    return unwrapResponse(response);
  },
  async put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
    const response = await service.put<ApiResponse<T>>(url, data, config);
    return unwrapResponse(response);
  },
  async delete<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
    const response = await service.delete<ApiResponse<T>>(url, config);
    return unwrapResponse(response);
  },
};

export default http;
