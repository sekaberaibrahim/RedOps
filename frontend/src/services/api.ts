export interface HealthResponse {
  status: string;
  database: 'connected' | 'unavailable';
  timestamp: string;
}

export async function getHealth(): Promise<HealthResponse> {
  const response = await fetch('/api/v1/health');
  if (!response.ok) throw new Error(`Health request failed with status ${response.status}`);
  return response.json();
}
