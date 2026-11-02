import axios from 'axios';

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

const formRequest = axios.create({
    baseURL
});

formRequest.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('token');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => Promise.reject(error)
);

formRequest.interceptors.response.use(
    (response) => response.data,
    (error) => {
        if (error.response && error.response.status === 401) {
            localStorage.removeItem('token');
            localStorage.removeItem('refreshToken');
            localStorage.removeItem('user');
            window.location.href = '/auth/login';
        }
        return Promise.reject(error);
    }
);

export function get(url, params) {
    return formRequest.get(url, { params });
}

export function post(url, data) {
    return formRequest.post(url, data);
}

export function put(url, data) {
    return formRequest.put(url, data);
}

export function del(url) {
    return formRequest.delete(url);
}
