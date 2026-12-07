import { useEffect, useState } from 'react';
import { enterpriseApi, type Asset, type Engagement, type Finding } from './services/enterpriseApi';

const navigation = ['Overview', 'Attack Surface', 'Asset Inventory', 'Reconnaissance', 'Security Scanning',
  'Vulnerabilities', 'Engagements', 'Findings', 'Risk Intelligence', 'Compliance', 'Evidence', 'Reports'];

export default function App() {
  const [active, setActive] = useState('Overview');
  const [tenants, setTenants] = useState<Array<{id: string; name: string; slug: string}>>([]);
  const [tenantId, setTenantId] = useState(localStorage.getItem('redopsTenantId') ?? '');
  const [assets, setAssets] = useState<Asset[]>([]);
  const [findings, setFindings] = useState<Finding[]>([]);
  const [engagements, setEngagements] = useState<Engagement[]>([]);
  const [summary, setSummary] = useState<Record<string, number>>({});
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    enterpriseApi.tenants().then(setTenants).catch((reason: Error) => setError(reason.message));
  }, []);

  useEffect(() => {
    if (!tenantId) return;
    localStorage.setItem('redopsTenantId', tenantId);
    Promise.all([
      enterpriseApi.assets(), enterpriseApi.findings(), enterpriseApi.engagements(), enterpriseApi.executiveSummary(),
    ]).then(([assetRows, findingRows, engagementRows, summaryRows]) => {
      setAssets(assetRows); setFindings(findingRows); setEngagements(engagementRows); setSummary(summaryRows); setError(null);
    }).catch((reason: Error) => setError(reason.message));
  }, [tenantId]);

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
          <select value={tenantId} onChange={event => setTenantId(event.target.value)} aria-label="Organisation">
            <option value="">Select organisation</option>
            {tenants.map(tenant => <option key={tenant.id} value={tenant.id}>{tenant.name}</option>)}
          </select>
        </header>

        <div className="content">
          {error && <div className="error-state" role="alert">{error}</div>}
          {active === 'Overview' && <>
            <section className="metric-grid">
              <article><p>Registered assets</p><strong>{summary.assets ?? '—'}</strong></article>
              <article><p>Findings</p><strong>{summary.findings ?? '—'}</strong></article>
              <article><p>Critical findings</p><strong>{summary.criticalFindings ?? '—'}</strong></article>
              <article><p>Approved engagements</p><strong>{summary.approvedEngagements ?? '—'}</strong></article>
            </section>
          </>}
          {active === 'Asset Inventory' && <DataTable title="Assets" rows={assets.map(asset => [asset.name, asset.asset_type, asset.value, asset.criticality, asset.status])} headers={['Name', 'Type', 'Value', 'Criticality', 'Status']} />}
          {active === 'Findings' && <DataTable title="Findings" rows={findings.map(finding => [finding.reference_number, finding.title, finding.severity, finding.status])} headers={['Reference', 'Title', 'Severity', 'Status']} />}
          {active === 'Engagements' && <DataTable title="Engagements" rows={engagements.map(item => [item.name, item.status, item.owner ?? 'Unassigned'])} headers={['Name', 'Status', 'Owner']} />}
          {!['Overview', 'Asset Inventory', 'Findings', 'Engagements'].includes(active) && <section className="empty-state"><h2>{active}</h2><p>This enterprise module is available for incremental implementation. No sample operational data is displayed.</p></section>}
        </div>
      </section>
    </main>
  );
}

function DataTable({title, rows, headers}: {title: string; rows: string[][]; headers: string[]}) {
  return <section className="table-card"><div className="table-heading"><h2>{title}</h2><span>{rows.length} records</span></div>{rows.length === 0 ? <div className="empty-row">No records found.</div> : <table><thead><tr>{headers.map(header => <th key={header}>{header}</th>)}</tr></thead><tbody>{rows.map((row, index) => <tr key={index}>{row.map((cell, cellIndex) => <td key={cellIndex}>{cell}</td>)}</tr>)}</tbody></table>}</section>;
}
