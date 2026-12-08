(() => {
  const base = (window.TIXORA_CONFIG?.API_BASE_URL || "http://localhost:8080").replace(/\/+$/, "");
  const CUSTOMER_TOKEN_KEY = "tixora_customer_token";

  async function request(path, options = {}) {
    const method = (options.method || "GET").toUpperCase();
    const headers = { Accept: "application/json", ...(options.headers || {}) };
    if (options.body !== undefined && !headers["Content-Type"]) {
      headers["Content-Type"] = "application/json";
    }

    // Public auth routes must never receive a stale/expired bearer token.
    const isAuthRoute = path.startsWith("/api/auth/");
    const attachToken = options.auth !== false && !isAuthRoute;
    const tokenKey = options.tokenKey || CUSTOMER_TOKEN_KEY;
    const token = localStorage.getItem(tokenKey);
    if (attachToken && token) headers.Authorization = `Bearer ${token}`;

    let response;
    try {
      response = await fetch(base + path, {
        method,
        headers,
        body: options.body,
        mode: "cors",
        credentials: "omit"
      });
    } catch (networkError) {
      throw new Error(`Cannot connect to Tixora backend at ${base}. Check that Spring Boot is running and CORS allows this website.`);
    }

    if (response.status === 204) return null;
    const raw = await response.text();
    let data = null;
    if (raw) {
      try { data = JSON.parse(raw); }
      catch { data = raw; }
    }

    if (!response.ok) {
      let message = "";
      if (data && typeof data === "object") {
        message = data.message || data.detail || "";
        if (!message && data.messages && typeof data.messages === "object") {
          message = Object.entries(data.messages).map(([field, msg]) => `${field}: ${msg}`).join("\n");
        }
        if (!message && data.errors) {
          message = Array.isArray(data.errors) ? data.errors.join(", ") : Object.values(data.errors).join(", ");
        }
        if (!message && data.error && data.error !== "Validation Failed") message = data.error;
      } else if (typeof data === "string") {
        message = data;
      }

      if (!message) {
        message = response.status === 401 ? "Invalid email or password, or your session has expired."
          : response.status === 403 ? "You don't have permission to perform this action."
          : `Request failed (${response.status}). Please try again.`;
      }
      const error = new Error(message);
      error.status = response.status;
      error.data = data;
      throw error;
    }
    return data;
  }

  const json = value => JSON.stringify(value);
  window.TixoraAPI = {
    base,
    request,
    get: path => request(path),
    post: (path, body, options = {}) => request(path, { method: "POST", body: json(body), ...options }),
    put: (path, body, options = {}) => request(path, { method: "PUT", body: json(body), ...options }),
    del: path => request(path, { method: "DELETE" }),
    login: credentials => request("/api/auth/login", { method: "POST", body: json(credentials), auth: false }),
    register: details => request("/api/auth/register", { method: "POST", body: json(details), auth: false })
  };
})();