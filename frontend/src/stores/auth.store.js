import { defineStore } from 'pinia';
import axios from 'axios';

const API_URL = '/api/auth/';

export const useAuthStore = defineStore('auth', {
    state: () => ({
        user: JSON.parse(localStorage.getItem('user')),
        token: localStorage.getItem('token'),
        status: {
            loggedIn: !!localStorage.getItem('token')
        }
    }),

    actions: {
        async login(user) {
            try {
                const response = await axios.post(API_URL + 'signin', {
                    email: user.email,
                    password: user.password
                });

                if (response.data.token) {
                    localStorage.setItem('user', JSON.stringify(response.data));
                    localStorage.setItem('token', response.data.token);
                    this.user = response.data;
                    this.token = response.data.token;
                    this.status.loggedIn = true;
                }

                return response.data;
            } catch (error) {
                this.logout();
                throw error;
            }
        },

        logout() {
            localStorage.removeItem('user');
            localStorage.removeItem('token');
            this.user = null;
            this.token = null;
            this.status.loggedIn = false;
        },

        async register(user) {
            return axios.post(API_URL + 'signup', {
                name: user.name,
                email: user.email,
                password: user.password
            });
        }
    },

    getters: {
        isLoggedIn: (state) => state.status.loggedIn,
        currentUser: (state) => state.user
    }
});

