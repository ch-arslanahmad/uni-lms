const TOKEN_KEY = "uni-lms.token";

export class ApiError extends Error {
  status: number;
  code?: string;

  constructor(status: number, message: string, code?: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export interface BinaryResponse {
  blob: Blob;
  contentType: string | null;
  contentDisposition: string | null;
  filename: string | null;
  headers: Headers;
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

function friendlyStatusMessage(status: number): string {
  switch (status) {
    case 400:
      return "Please check your input and try again.";
    case 401:
      return "Your session has expired or your credentials are incorrect.";
    case 403:
      return "You don't have permission to perform this action.";
    case 404:
      return "The requested item could not be found.";
    case 409:
      return "This conflicts with an existing record.";
    case 502:
    case 503:
    case 504:
      return "The server is temporarily unavailable. Please try again in a moment.";
    default:
      return status >= 500
        ? "Something went wrong on our end. Please try again."
        : "Something went wrong. Please try again.";
  }
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = getToken();
  const headers = new Headers(init.headers);

  if (token && !headers.has("Authorization")) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  const isFormData = typeof FormData !== "undefined" && init.body instanceof FormData;
  if (!isFormData && init.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  let res: Response;
  try {
    res = await fetch(path, {
      ...init,
      headers,
      credentials: "include",
    });
  } catch {
    throw new ApiError(0, "Unable to connect to the server. Please check your connection.");
  }

  if (!res.ok) {
    let message = friendlyStatusMessage(res.status);
    let code: string | undefined;
    try {
      const err = await res.json();
      if (err?.message && typeof err.message === "string") message = err.message;
      if (err?.code) code = err.code;
    } catch {
      // keep friendlyStatusMessage for non-JSON responses (e.g. 502 Bad Gateway)
    }
    throw new ApiError(res.status, message, code);
  }

  if (res.status === 204) {
    return undefined as T;
  }

  const contentType = res.headers.get("content-type") ?? "";
  if (contentType.includes("application/json")) {
    return (await res.json()) as T;
  }

  return (await res.text()) as unknown as T;
}

function filenameFromContentDisposition(value: string | null): string | null {
  if (!value) return null;

  const encoded = value.match(/(?:^|;)\s*filename\*=UTF-8''([^;]+)/i)?.[1];
  if (encoded) {
    try {
      return decodeURIComponent(encoded.replace(/^"|"$/g, ""));
    } catch {
      return encoded.replace(/^"|"$/g, "");
    }
  }

  const plain = value.match(/(?:^|;)\s*filename="?([^";]+)"?/i)?.[1];
  return plain ? plain.trim() : null;
}

async function requestBinary(path: string, init: RequestInit = {}): Promise<BinaryResponse> {
  const headers = new Headers(init.headers);

  let res: Response;
  try {
    res = await fetch(path, { ...init, headers, credentials: "include" });
  } catch {
    throw new ApiError(0, "Unable to connect to the server. Please check your connection.");
  }

  if (!res.ok) {
    let message = friendlyStatusMessage(res.status);
    let code: string | undefined;
    try {
      const err = await res.json();
      if (err?.message && typeof err.message === "string") message = err.message;
      if (err?.code) code = err.code;
    } catch {
      // Keep the friendly status message for non-JSON error responses.
    }
    throw new ApiError(res.status, message, code);
  }

  const contentDisposition = res.headers.get("content-disposition");
  return {
    blob: await res.blob(),
    contentType: res.headers.get("content-type"),
    contentDisposition,
    filename: filenameFromContentDisposition(contentDisposition),
    headers: res.headers,
  };
}

export const http = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, body?: unknown) =>
    request<T>(path, {
      method: "POST",
      body: body instanceof FormData ? body : body !== undefined ? JSON.stringify(body) : undefined,
    }),
  put: <T>(path: string, body?: unknown) =>
    request<T>(path, {
      method: "PUT",
      body: body instanceof FormData ? body : body !== undefined ? JSON.stringify(body) : undefined,
    }),
  patch: <T>(path: string, body?: unknown) =>
    request<T>(path, {
      method: "PATCH",
      body: body instanceof FormData ? body : body !== undefined ? JSON.stringify(body) : undefined,
    }),
  delete: <T = void>(path: string) => request<T>(path, { method: "DELETE" }),
  download: (path: string) => requestBinary(path),
};
