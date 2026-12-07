// Thin wrapper around fetch. All backend calls go through here so that
// auth headers and error handling can be added in one place later.
export async function apiGet<T>(path: string): Promise<T> {
  const response = await fetch(`/api${path}`)
  if (!response.ok) {
    throw new Error(`GET /api${path} failed: ${response.status}`)
  }
  return response.json() as Promise<T>
}
