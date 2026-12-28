/** The server answered with an error. If there was no answer at all, `fetch` throws a `TypeError` instead. */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

/** Sends a request and returns the JSON body. Use `request<void>` for endpoints that answer 204. */
export async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const res = await fetch(path, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  if (!res.ok) {
    // The backend returns RFC 9457 problem details:
    // { status, title, detail, errors?: [{ field, message }] }
    const body = await res.json().catch(() => ({}));
    const fieldError = body.errors?.[0];
    const msg =
      (fieldError && `${fieldError.field} ${fieldError.message}`) ||
      body.detail ||
      `Request failed (${res.status})`;
    throw new ApiError(res.status, msg);
  }
  if (res.status === 204) {
    return undefined as T;
  }
  return res.json() as Promise<T>;
}
