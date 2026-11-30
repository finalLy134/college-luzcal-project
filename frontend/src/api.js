export async function api(path, method = "GET", body) {
  const headers = {};
  if (method !== "GET") {
    const csrf = await fetch("/api/auth/csrf", { cache: "no-store" });
    if (!csrf.ok) throw Error("Connection unavailable");
    const token = await csrf.json();
    headers[token.headerName] = token.token;
  }
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const res = await fetch("/api" + path, {
    method,
    signal: method === "GET" ? AbortSignal.timeout(7000) : undefined,
    headers,
    cache: "no-store",
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!res.ok) {
    const info = await res.json().catch(() => ({}));
    const error = Error(
      info.message ||
        {
          401: "Sign in again",
          403: "Permission denied",
          409: "Schedule changed. Reopen the item.",
        }[res.status] ||
        "Request failed",
    );
    error.status = res.status;
    throw error;
  }
  const raw = await res.text();
  return raw ? JSON.parse(raw) : null;
}
