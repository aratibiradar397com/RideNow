
import { apiRequest, saveAccessToken, clearAccessToken } from './apiClient.js';

function saveAuthentication(response) {
  if (!response?.accessToken) {
    throw new Error('The server did not return a valid access token.');
  }

  saveAccessToken(response.accessToken);
  return response;
}

export const authService = {
  register: async (customer, password, options) => {
    const response = await apiRequest('/auth/register', {
      ...options,
      method: 'POST',
      body: {
        fullName: customer.fullName,
        email: customer.email,
        phoneNumber: customer.phoneNumber,
        password
      }
    });

    return saveAuthentication(response);
  },

  signIn: async (email, password, options) => {
    const response = await apiRequest('/auth/login', {
      ...options,
      method: 'POST',
      body: { email, password }
    });

    return saveAuthentication(response);
  },

  signOut: async (options) => {
    try {
      await apiRequest('/auth/logout', {
        ...options,
        method: 'POST'
      });
    } finally {
      clearAccessToken();
    }
  },

  getProfile: (options) => apiRequest('/customers/me', options)
};
