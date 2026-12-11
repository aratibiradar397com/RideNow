
const configuredBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim();

export const API_BASE_URL = (
  configuredBaseUrl || 'http://localhost:8081/api/v1'
).replace(/\/+$/, '');

const TOKEN_KEY = 'ridenow.access-token';

export function getAccessToken() {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function saveAccessToken(token) {
  if (!token) throw new Error('The server did not return an access token.');
  sessionStorage.setItem(TOKEN_KEY, token);
}

export function clearAccessToken() {
  sessionStorage.removeItem(TOKEN_KEY);
}

export class ApiError extends Error {
  constructor(message, { status = 0, code = 'NETWORK_ERROR', details = null } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

export async function apiRequest(
  path,
  { method = 'GET', body, headers = {}, signal } = {}
) {
  let response;

  const token = getAccessToken();

  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      signal,
      headers: {
        Accept: 'application/json',
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...headers
      },
      ...(body === undefined ? {} : { body: JSON.stringify(body) })
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw error;
    }

    throw new ApiError('The RideNow API could not be reached.', {
      code: 'NETWORK_ERROR',
      details: error
    });
  }

  const contentType = response.headers.get('content-type') || '';
  let payload = null;

  if (response.status !== 204 && contentType.includes('application/json')) {
    try {
      payload = await response.json();
    } catch (error) {
      throw new ApiError('The API returned invalid JSON.', {
        status: response.status,
        code: 'INVALID_RESPONSE',
        details: error
      });
    }
  }

  if (!response.ok) {
    throw new ApiError(
      payload?.message || `RideNow API request failed (${response.status}).`,
      {
        status: response.status,
        code: payload?.code || 'HTTP_ERROR',
        details: payload?.details ?? null
      }
    );
  }

  return payload;
}
