import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axios';
import Sidebar from '../components/Sidebar';
import { GitBranch, Download, Loader2, AlertCircle, Search } from 'lucide-react';

export default function TraceabilityMatrix() {
  const [projects, setProjects] = useState([]);
  const [selectedProjectId, setSelectedProjectId] = useState('');
  const [rows, setRows] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true);
        const res = await api.get('/projects');
        const list = (res.data || []).filter(p => p.status === 'COMPLETED');
        setProjects(list);
        if (list.length > 0) setSelectedProjectId(String(list[0].id));
      } catch (err) {
        setError('Failed to load projects.');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  useEffect(() => {
    if (!selectedProjectId) return;
    const loadMatrix = async () => {
      try {
        setLoading(true);
        const res = await api.get(`/projects/${selectedProjectId}/tools/TRACEABILITY_MATRIX`);
        setRows(res.data?.data || []);
      } catch (err) {
        setError('Failed to load traceability matrix.');
      } finally {
        setLoading(false);
      }
    };
    loadMatrix();
  }, [selectedProjectId]);

  const filtered = rows.filter(r => {
    const q = search.toLowerCase();
    return (
      (r.reqId || '').toLowerCase().includes(q) ||
      (r.description || '').toLowerCase().includes(q) ||
      (r.module || '').toLowerCase().includes(q) ||
      (r.actor || '').toLowerCase().includes(q)
    );
  });

  const exportCsv = () => {
    const headers = ['Req ID', 'Type', 'Priority', 'Status', 'Module', 'Actor', 'Source', 'Description'];
    const csvRows = [headers.join(',')];
    filtered.forEach(r => {
      const vals = [r.reqId, r.type, r.priority, r.status, r.module, r.actor, r.source, `"${(r.description || '').replace(/"/g, '""')}"`];
      csvRows.push(vals.join(','));
    });
    const blob = new Blob([csvRows.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `Traceability_Matrix_Project_${selectedProjectId}.csv`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  return (
    <div className="dashboard-layout">
      <Sidebar />
      <main className="dashboard-content">
        <header className="dashboard-header">
          <div>
            <div className="flex-gap-2 mb-2">
              <span className="badge badge-ai"><GitBranch size={12} /> Requirement Traceability & Reports</span>
            </div>
            <h1 style={{ fontSize: '2rem' }}>Requirement Traceability Matrix</h1>
            <p>Track end-to-end mapping between requirements, system modules, actors, priorities, and approval status.</p>
          </div>
          {rows.length > 0 && (
            <button className="btn-primary" onClick={exportCsv}>
              <Download size={16} /> Export CSV
            </button>
          )}
        </header>

        {error && <div className="error-message mb-4">{error}</div>}

        {loading ? (
          <div style={{ textAlign: 'center', padding: '4rem' }}>
            <Loader2 size={36} className="spin" color="#818cf8" style={{ margin: '0 auto 1rem' }} />
            <p className="text-secondary">Loading traceability matrix...</p>
          </div>
        ) : projects.length === 0 ? (
          <div className="card" style={{ textAlign: 'center', padding: '4rem 2rem' }}>
            <AlertCircle size={40} color="#818cf8" style={{ margin: '0 auto 1rem' }} />
            <h3 style={{ color: '#fff', marginBottom: '0.5rem' }}>No Analyzed Projects</h3>
            <p className="text-secondary mb-4">Analyze a project first to view its traceability matrix.</p>
            <Link to="/dashboard/new" className="btn-primary">Create New Analysis</Link>
          </div>
        ) : (
          <div className="card">
            <div style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem', flexWrap: 'wrap' }}>
              <select value={selectedProjectId} onChange={(e) => setSelectedProjectId(e.target.value)} style={{ maxWidth: '320px' }}>
                {projects.map(p => (
                  <option key={p.id} value={p.id}>{p.name}</option>
                ))}
              </select>
              <div style={{ position: 'relative', flex: 1, minWidth: '240px' }}>
                <Search size={16} style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
                <input
                  type="text"
                  placeholder="Search by ID, module, actor, or requirement..."
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  style={{ paddingLeft: '2.4rem' }}
                />
              </div>
            </div>

            <div style={{ overflowX: 'auto' }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.875rem' }}>
                <thead>
                  <tr style={{ borderBottom: '1px solid var(--border-subtle)', textAlign: 'left', color: 'var(--text-muted)' }}>
                    <th style={{ padding: '0.75rem' }}>ID</th>
                    <th style={{ padding: '0.75rem' }}>Type</th>
                    <th style={{ padding: '0.75rem' }}>Requirement</th>
                    <th style={{ padding: '0.75rem' }}>Module</th>
                    <th style={{ padding: '0.75rem' }}>Actor</th>
                    <th style={{ padding: '0.75rem' }}>Priority</th>
                    <th style={{ padding: '0.75rem' }}>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((r, i) => (
                    <tr key={i} style={{ borderBottom: '1px solid rgba(255,255,255,0.05)' }}>
                      <td style={{ padding: '0.75rem', fontWeight: 700, color: '#818cf8' }}>{r.reqId}</td>
                      <td style={{ padding: '0.75rem' }}>{r.type}</td>
                      <td style={{ padding: '0.75rem', color: '#e2e8f0', maxWidth: '380px' }}>{r.description}</td>
                      <td style={{ padding: '0.75rem', color: '#38bdf8' }}>{r.module}</td>
                      <td style={{ padding: '0.75rem' }}>{r.actor}</td>
                      <td style={{ padding: '0.75rem' }}><span className="badge badge-info">{r.priority}</span></td>
                      <td style={{ padding: '0.75rem' }}><span className="badge badge-ai">{r.status}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}

