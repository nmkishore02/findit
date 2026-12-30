// One place for every call to the Spring Boot REST API.
//
// credentials: "include" tells the browser to send the JSESSIONID session
// cookie with each request - that is how the backend knows who is logged in.

const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080/api";

// The backend address without the /api part, e.g. http://localhost:8080
const API_ORIGIN = API_URL.replace(/\/api\/?$/, "");

// The backend sends photo addresses like "/api/items/3/image?v=ab12cd34".
// This turns one into a full URL that an <img> tag can load.
export function imageSrc(imageUrl) {
  return imageUrl ? `${API_ORIGIN}${imageUrl}` : null;
}

export class ApiError extends Error {
  constructor(message, status, fieldErrors = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status; // HTTP status code, or 0 if the server could not be reached
    this.fieldErrors = fieldErrors; // { fieldName: "message" } for validation errors
  }
}

// `body` is sent as JSON. `formData` is used for file uploads: the browser
// then sets the multipart Content-Type header by itself.
async function request(path, { method = "GET", body, formData } = {}) {
  let response;

  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      credentials: "include",
      headers: body ? { "Content-Type": "application/json" } : undefined,
      body: formData || (body ? JSON.stringify(body) : undefined),
    });
  } catch {
    throw new ApiError(
      "Couldn't reach the FindIt server. Make sure the Spring Boot backend is running.",
      0
    );
  }

  if (response.status === 204) {
    return null;
  }

  let data = null;
  try {
    data = await response.json();
  } catch {
    // The response had no JSON body.
  }

  if (!response.ok) {
    throw new ApiError(
      data?.message || `Request failed (${response.status}).`,
      response.status,
      data?.fieldErrors || {}
    );
  }

  return data;
}

function toQuery(filters = {}) {
  const params = new URLSearchParams();

  Object.entries(filters).forEach(([key, value]) => {
    const text = String(value ?? "").trim();
    if (text) params.set(key, text);
  });

  const query = params.toString();
  return query ? `?${query}` : "";
}

export const api = {
  // Authentication
  register: (data) => request("/auth/register", { method: "POST", body: data }),
  login: (data) => request("/auth/login", { method: "POST", body: data }),
  logout: () => request("/auth/logout", { method: "POST" }),
  me: () => request("/auth/me"),

  // Items
  getItems: (filters) => request(`/items${toQuery(filters)}`),
  getItem: (id) => request(`/items/${id}`),
  getMyItems: () => request("/items/mine"),
  getStats: () => request("/items/stats"),
  createItem: (data) => request("/items", { method: "POST", body: data }),
  updateItem: (id, data) => request(`/items/${id}`, { method: "PUT", body: data }),
  deleteItem: (id) => request(`/items/${id}`, { method: "DELETE" }),

  // Item photos
  uploadItemImage: (id, file) => {
    const formData = new FormData();
    formData.append("file", file);
    return request(`/items/${id}/image`, { method: "POST", formData });
  },
  deleteItemImage: (id) => request(`/items/${id}/image`, { method: "DELETE" }),
};
