import axios from 'axios';

export default function setupAxios() {
    axios.interceptors.request.use(
        (config) => {
            const token = localStorage.getItem('token');
            if (token) {
                config.headers['Authorization'] = 'Bearer ' + token;
            }
            return config;
        },
        (error) => {
            return Promise.reject(error);
        }
    );

    axios.interceptors.response.use(
        (response) => {
            return response;
        },
        (error) => {
            if (error.response && error.response.status === 401) {
                // Auto logout if 401 occurs
                localStorage.removeItem('user');
                localStorage.removeItem('token');
                window.location.href = '/login'; 
            }
            return Promise.reject(error);
        }
    );
}
