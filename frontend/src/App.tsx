import { useEffect, useState } from 'react';
import LoginPage from './pages/LoginPage';
import { enterpriseApi, type Asset, type Engagement, type Finding } from './services/enterpriseApi';

const navigation = ['Overview', 'Attack Surface', 'Asset Inventory', 'Reconnaissance', 'Security Scanning',
  'Vulnerabilities', 'Engagements', 'Findings', 'Risk Intelligence', 'Compliance', 'Evidence', 'Reports'];

export default function App() {
  const [accessToken, setAccessToken] = useState(localStorage.getItem('redopsAccessToken') ?? '');
  const [active, setActive] = useState('Overview');
  const [tenants, setTenants] = useState<Array<{id: string; name: string; slug: string}>>([]);
  const [tenantId, setTenantId] = useState(localStorage.getItem('redopsTenantId') ?? '');
  const [assets, setAssets] = useState<Asset[]>([]);
  const [findings, setFindings] = useState<Finding[]>([]);
  const [engagements, setEngagements] = useState<Engagement[]>([]);
  const [summary, setSummary] = useState<Record<string, number>>({});
  const [error, setError] = useState<string | null>(null);

  async function login(email: string, password: string) {
    const response = await enterpriseApi.login(email, password);
    localStorage.setItem('redopsAccessToken', response.accessToken);
    localStorage.setItem('redopsTenantId', response.tenantId);
    setTenantId(response.tenantId);
    setAccessToken(response.accessToken);
  }

  async function logout() {
    if (accessToken) {
      try { await enterpriseApi.logout(accessToken); } catch {}
    }
    localStorage.removeItem('redopsAccessToken');
    localStorage.removeItem('redopsTenantId');
    setAccessToken('');
    setTenantId('');
  }

  async function createAsset() {
    const name = window.prompt('Asset name');
    if (!name) return;
    const value = window.prompt('Asset value (IP, domain or application)');
    if (!value) return;
    const assetType = window.prompt('Asset type: IP, DOMAIN, HOST, APPLICATION, CLOUD or NETWORK', 'NETWORK') ?? 'NETWORK';
    try {
      await enterpriseApi.createAsset({name, value, assetType, criticality: 'MEDIUM', owner: '', tags: ''});
      setAssets(await enterpriseApi.assets());
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Could not create asset');
    }
  }

  async function createEngagement() {
    const name = window.prompt('Engagement name');
    if (!name) return;
    const owner = window.prompt('Engagement owner') ?? '';
    try {
      await enterpriseApi.createEngagement({name, owner, objectives: '', rulesOfEngagement: '', startsAt: null, endsAt: null});
      setEngagements(await enterpriseApi.engagements());
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Could not create engagement');
    }
  }

  useEffect(() => {
    if (!accessToken) return;
    enterpriseApi.tenants().then(setTenants).catch((reason: Error) => setError(reason.message));
  }, [accessToken]);

  useEffect(() => {
    if (!accessToken || !tenantId) return;
    localStorage.setItem('redopsTenantId', tenantId);
    Promise.all([
      enterpriseApi.assets(), enterpriseApi.findings(), enterpriseApi.engagements(), enterpriseApi.executiveSummary(),
    ]).then(([assetRows, findingRows, engagementRows, summaryRows]) => {
      setAssets(assetRows); setFindings(findingRows); setEngagements(engagementRows); setSummary(summaryRows); setError(null);
    }).catch((reason: Error) => setError(reason.message));
  }, [accessToken, tenantId]);

  useEffect(() => {
    const handleAuthExpired = () => {
      setAccessToken('');
      setTenantId('');
      setError(null);
    };
    window.addEventListener('redops-auth-expired', handleAuthExpired);
    return () => window.removeEventListener('redops-auth-expired', handleAuthExpired);
  }, []);

  if (!accessToken) return <LoginPage onLogin={login} />;

  return (
    <main className="shell">
      <aside className="sidebar">
        <div className="brand"><div className="brand-mark">R</div><div><strong>RedOps</strong><span>Enterprise</span></div></div>
        <nav aria-label="Primary navigation">
          {navigation.map(item => <button key={item} className={active === item ? 'nav-active' : ''} onClick={() => setActive(item)}>{item}</button>)}
        </nav>
      </aside>
      <section className="workspace">
        <header className="topbar">
          <div><p className="eyebrow">Security Operations</p><h1>{active}</h1></div>
          <div className="topbar-actions">
            <select value={tenantId} onChange={event => setTenantId(event.target.value)} aria-label="Organisation">
              <option value="">Select organisation</option>
              {tenants.map(tenant => <option key={tenant.id} value={tenant.id}>{tenant.name}</option>)}
            </select>
            <button className="secondary-button" onClick={logout}>Sign out</button>
          </div>
        </header>
        <div className="content">
          {error && <div className="error-state" role="alert">{error}</div>}
          {active === 'Overview' && <section className="metric-grid">
            <article><p>Registered assets</p><strong>{summary.assets ?? '—'}</strong></article>
            <article><p>Findings</p><strong>{summary.findings ?? '—'}</strong></article>
            <article><p>Critical findings</p><strong>{summary.criticalFindings ?? '—'}</strong></article>
            <article><p>Approved engagements</p><strong>{summary.approvedEngagements ?? '—'}</strong></article>
          </section>}
          {active === 'Asset Inventory' && <><button className="primary-button action-button" onClick={createAsset}>Register asset</button><DataTable title="Assets" rows={assets.map(asset => [asset.name, asset.asset_type, asset.value, asset.criticality, asset.status])} headers={['Name', 'Type', 'Value', 'Criticality', 'Status']} /></>}
          {active === 'Findings' && <DataTable title="Findings" rows={findings.map(finding => [finding.reference_number, finding.title, finding.severity, finding.status])} headers={['Reference', 'Title', 'Severity', 'Status']} />}
          {active === 'Engagements' && <><button className="primary-button action-button" onClick={createEngagement}>Create engagement</button><DataTable title="Engagements" rows={engagements.map(item => [item.name, item.status, item.owner ?? 'Unassigned'])} headers={['Name', 'Status', 'Owner']} /></>}
          {!['Overview', 'Asset Inventory', 'Findings', 'Engagements'].includes(active) && <section className="empty-state"><h2>{active}</h2><p>This module is available for incremental implementation. No sample operational data is displayed.</p></section>}
        </div>
      </section>
    </main>
  );
}

function DataTable({title, rows, headers}: {title: string; rows: string[][]; headers: string[]}) {
  return <section className="table-card"><div className="table-heading"><h2>{title}</h2><span>{rows.length} records</span></div>{rows.length === 0 ? <div className="empty-row">No records found.</div> : <table><thead><tr>{headers.map(header => <th key={header}>{header}</th>)}</tr></thead><tbody>{rows.map((row, index) => <tr key={index}>{row.map((cell, cellIndex) => <td key={cellIndex}>{cell}</td>)}</tr>)}</tbody></table>}</section>;
}
