const baseHeaders = () => {
  const tenantId = localStorage.getItem('redopsTenantId') ?? '';
  const token = localStorage.getItem('redopsAccessToken') ?? '';
  return {
    'Content-Type': 'application/json',
    'X-Tenant-ID': tenantId,
    ...(token ? {'Authorization': `Bearer ${token}`} : {}),
  };
};

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, init);
  if (!response.ok) {
    if (response.status === 401 || response.status === 403) {
      localStorage.removeItem('redopsAccessToken');
      localStorage.removeItem('redopsTenantId');
      window.dispatchEvent(new Event('redops-auth-expired'));
    }
    const body = await response.text();
    throw new Error(body || `Request failed with status ${response.status}`);
  }
  return response.json();
}

export interface Asset { id: string; name: string; asset_type: string; value: string; criticality: string; status: string }
export interface Finding { id: string; reference_number: string; title: string; severity: string; status: string }
export interface Engagement { id: string; name: string; status: string; owner?: string }

export const enterpriseApi = {
  tenants: () => request<Array<{id: string; name: string; slug: string}>>('/api/v1/tenants'),
  createTenant: (body: unknown) => request<{id: string}>('/api/v1/tenants', {
    method: 'POST', headers: baseHeaders(), body: JSON.stringify(body),
  }),
  assets: () => request<Asset[]>('/api/v1/assets', { headers: baseHeaders() }),
  createAsset: (body: unknown) => request<{id: string}>('/api/v1/assets', {
    method: 'POST', headers: baseHeaders(), body: JSON.stringify(body),
  }),
  findings: () => request<Finding[]>('/api/v1/findings', { headers: baseHeaders() }),
  createFinding: (body: unknown) => request<{id: string}>('/api/v1/findings', {
    method: 'POST', headers: baseHeaders(), body: JSON.stringify(body),
  }),
  engagements: () => request<Engagement[]>('/api/v1/engagements', { headers: baseHeaders() }),
  createEngagement: (body: unknown) => request<{id: string}>('/api/v1/engagements', {
    method: 'POST', headers: baseHeaders(), body: JSON.stringify(body),
  }),
  executiveSummary: () => request<Record<string, number>>('/api/v1/reports/executive-summary', { headers: baseHeaders() }),
  login: (email: string, password: string) => request<{accessToken: string; tenantId: string; expiresAt: string}>('/api/v1/auth/login', {
    method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({email, password}),
  }),
  logout: (token: string) => request<{status: string}>('/api/v1/auth/logout', {
    method: 'POST', headers: {'Authorization': `Bearer ${token}`},
  }),
};
