import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axios';
import Sidebar from '../components/Sidebar';
import {
  Wrench, Sparkles, CheckCircle2, AlertTriangle, Copy, ShieldCheck,
  TestTube2, BookOpen, CheckSquare, Clock, Map, Layers, Database,
  Server, GitBranch, FileText, Loader2, AlertCircle
} from 'lucide-react';

const TOOLS = [
  { id: 'QUALITY_ANALYZER', name: 'Requirement Quality Analyzer', desc: 'Evaluate clarity, testability, and module mapping', icon: ShieldCheck },
  { id: 'DUPLICATE_DETECTOR', name: 'Duplicate Requirement Detector', desc: 'Detect semantically overlapping requirements', icon: Copy },
  { id: 'COMPLETENESS_CHECKER', name: 'Requirement Completeness Checker', desc: 'Audit coverage across FR, NFR, actors, DB, diagrams', icon: CheckCircle2 },
  { id: 'RISK_ANALYZER', name: 'Project Risk Analyzer', desc: 'Identify technical, scope, and domain risks', icon: AlertTriangle },
  { id: 'TEST_CASE_GENERATOR', name: 'Test Case Generator', desc: 'Generate QA test cases from functional requirements', icon: TestTube2 },
  { id: 'USER_STORY_GENERATOR', name: 'User Story Generator', desc: 'Convert requirements into Agile user stories', icon: BookOpen },
  { id: 'ACCEPTANCE_CRITERIA_GENERATOR', name: 'Acceptance Criteria Generator', desc: 'Produce Given/When/Then criteria per requirement', icon: CheckSquare },
  { id: 'ESTIMATION_ASSISTANT', name: 'Project Estimation Assistant', desc: 'Estimate story points and delivery timeline', icon: Clock },
  { id: 'ROADMAP_GENERATOR', name: 'Development Roadmap Generator', desc: 'Generate phased sprint & milestone roadmap', icon: Map },
  { id: 'TECH_STACK_RECOMMENDER', name: 'Technology Stack Recommender', desc: 'Domain-tailored frontend, backend, DB & cloud stack', icon: Layers },
  { id: 'DB_SCHEMA_DESIGNER', name: 'Database Schema Designer', desc: 'Inspect normalized tables, PKs, FKs & attributes', icon: Database },
  { id: 'API_SPEC_GENERATOR', name: 'API Specification Generator', desc: 'Generate REST endpoints from domain entities', icon: Server },
  { id: 'ARCHITECTURE_RECOMMENDER', name: 'Architecture Recommendation Tool', desc: 'Compare architectural patterns & trade-offs', icon: Sparkles },
  { id: 'TRACEABILITY_MATRIX', name: 'Requirement Traceability Matrix', desc: 'Map requirements to modules, actors & status', icon: GitBranch },
  { id: 'DOCUMENTATION_ASSISTANT', name: 'Project Documentation Assistant', desc: 'Executive blueprint summary & artifact counts', icon: FileText }
];

export default function AiTools() {
  const [projects, setProjects] = useState([]);
  const [selectedProjectId, setSelectedProjectId] = useState('');
  const [selectedTool, setSelectedTool] = useState(TOOLS[0].id);
  const [result, setResult] = useState(null);
  const [loadingProjects, setLoadingProjects] = useState(true);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    const loadProjects = async () => {
      try {
        setLoadingProjects(true);
        const res = await api.get('/projects');
        const list = (res.data || []).filter(p => p.status === 'COMPLETED');
        setProjects(list);
        if (list.length > 0) setSelectedProjectId(String(list[0].id));
      } catch (err) {
        setError('Failed to load your projects.');
      } finally {
        setLoadingProjects(false);
      }
    };
    loadProjects();
  }, []);

  const executeTool = async (toolId = selectedTool, projectId = selectedProjectId) => {
    if (!projectId) return;
    setSelectedTool(toolId);
    setRunning(true);
    setError('');
    try {
      const res = await api.get(`/projects/${projectId}/tools/${toolId}`);
      setResult(res.data);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to execute AI tool.');
      setResult(null);
    } finally {
      setRunning(false);
    }
  };

  useEffect(() => {
    if (selectedProjectId) {
      executeTool(selectedTool, selectedProjectId);
    }
  }, [selectedProjectId]);

  return (
    <div className="dashboard-layout">
      <Sidebar />
      <main className="dashboard-content">
        <header className="dashboard-header">
          <div>
            <div className="flex-gap-2 mb-2">
              <span className="badge badge-ai"><Wrench size={12} /> 15 Software Engineering AI Tools</span>
            </div>
            <h1 style={{ fontSize: '2rem' }}>AI Engineering Tools Suite</h1>
            <p>Run automated quality audits, test case generation, user stories, API specs, and roadmaps on your analyzed projects.</p>
          </div>

          {projects.length > 0 && (
            <div style={{ minWidth: '280px' }}>
              <label className="text-xs text-muted block mb-1">Target Analyzed Project</label>
              <select
                value={selectedProjectId}
                onChange={(e) => setSelectedProjectId(e.target.value)}
                style={{ width: '100%' }}
              >
                {projects.map(p => (
                  <option key={p.id} value={p.id}>{p.name} ({p.domain || 'Software'})</option>
                ))}
              </select>
            </div>
          )}
        </header>

        {loadingProjects ? (
          <div style={{ textAlign: 'center', padding: '4rem' }}>
            <Loader2 size={36} className="spin" color="#818cf8" style={{ margin: '0 auto 1rem' }} />
            <p className="text-secondary">Loading analyzed projects...</p>
          </div>
        ) : projects.length === 0 ? (
          <div className="card" style={{ textAlign: 'center', padding: '4rem 2rem' }}>
            <AlertCircle size={40} color="#818cf8" style={{ margin: '0 auto 1rem' }} />
            <h3 style={{ color: '#fff', marginBottom: '0.5rem' }}>No Analyzed Projects Available</h3>
            <p className="text-secondary mb-4">Run an AI analysis on a project first to unlock all 15 engineering tools.</p>
            <Link to="/dashboard/new" className="btn-primary">Create New Analysis</Link>
          </div>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: '320px 1fr', gap: '1.5rem', alignItems: 'start' }}>
            {/* Tool Selector */}
            <div className="card" style={{ padding: '1rem', display: 'flex', flexDirection: 'column', gap: '0.4rem' }}>
              <h4 className="text-xs text-muted font-mono mb-2" style={{ paddingLeft: '0.5rem' }}>SELECT AI TOOL</h4>
              {TOOLS.map(t => {
                const Icon = t.icon;
                const active = selectedTool === t.id;
                return (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => executeTool(t.id, selectedProjectId)}
                    style={{
                      display: 'flex', alignItems: 'center', gap: '0.75rem',
                      padding: '0.7rem 0.85rem', borderRadius: 'var(--radius-md)',
                      border: active ? '1px solid rgba(99,102,241,0.5)' : '1px solid transparent',
                      background: active ? 'rgba(99,102,241,0.16)' : 'transparent',
                      color: active ? '#fff' : 'var(--text-secondary)',
                      cursor: 'pointer', textAlign: 'left'
                    }}
                  >
                    <Icon size={16} color={active ? '#818cf8' : 'var(--text-muted)'} style={{ flexShrink: 0 }} />
                    <div style={{ overflow: 'hidden' }}>
                      <div style={{ fontSize: '0.85rem', fontWeight: 600, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{t.name}</div>
                    </div>
                  </button>
                );
              })}
            </div>

            {/* Tool Output Panel */}
            <div className="card card-glow" style={{ minHeight: '420px' }}>
              {error && <div className="error-message mb-4">{error}</div>}
              {running ? (
                <div style={{ textAlign: 'center', padding: '4rem' }}>
                  <Loader2 size={32} className="spin" color="#818cf8" style={{ margin: '0 auto 1rem' }} />
                  <p className="text-secondary">Running {TOOLS.find(t => t.id === selectedTool)?.name}...</p>
                </div>
              ) : result ? (
                <div>
                  <div className="flex-between mb-4" style={{ borderBottom: '1px solid var(--border-subtle)', paddingBottom: '1rem' }}>
                    <div>
                      <h3 style={{ color: '#fff', fontSize: '1.25rem' }}>{TOOLS.find(t => t.id === result.toolId)?.name}</h3>
                      <p className="text-xs text-muted">{result.projectName} • {result.domain || 'General'}</p>
                    </div>
                    <Link to={`/projects/${result.projectId}`} className="btn-secondary" style={{ fontSize: '0.8rem' }}>
                      Open Full Blueprint
                    </Link>
                  </div>
                  <ToolOutputRenderer toolId={result.toolId} data={result.data} />
                </div>
              ) : null}
            </div>
          </div>
        )}
      </main>
    </div>
  );
}

function ToolOutputRenderer({ toolId, data }) {
  if (!data) return null;

  if (Array.isArray(data)) {
    if (data.length === 0) return <p className="text-secondary">No items generated for this project.</p>;
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
        {data.map((item, idx) => (
          <div key={idx} style={{ background: 'rgba(7,11,22,0.7)', border: '1px solid var(--border-subtle)', borderRadius: 'var(--radius-md)', padding: '1rem' }}>
            {Object.entries(item).map(([k, v]) => (
              <div key={k} style={{ marginBottom: '0.35rem', fontSize: '0.85rem' }}>
                <strong style={{ color: '#818cf8', textTransform: 'capitalize' }}>{k.replace(/([A-Z])/g, ' $1')}: </strong>
                <span style={{ color: '#e2e8f0' }}>
                  {Array.isArray(v) ? v.join(' | ') : typeof v === 'object' && v !== null ? JSON.stringify(v) : String(v)}
                </span>
              </div>
            ))}
          </div>
        ))}
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
      {Object.entries(data).map(([key, val]) => (
        <div key={key} style={{ background: 'rgba(7,11,22,0.7)', border: '1px solid var(--border-subtle)', borderRadius: 'var(--radius-md)', padding: '1rem' }}>
          <div className="text-xs font-mono text-muted mb-2" style={{ textTransform: 'uppercase' }}>
            {key.replace(/([A-Z])/g, ' $1')}
          </div>
          {Array.isArray(val) ? (
            val.length === 0 ? <span className="text-secondary text-sm">None detected</span> : (
              <ul style={{ margin: 0, paddingLeft: '1.2rem', color: '#e2e8f0', fontSize: '0.875rem', lineHeight: 1.7 }}>
                {val.map((entry, i) => (
                  <li key={i}>
                    {typeof entry === 'object' && entry !== null
                      ? Object.entries(entry).map(([ek, ev]) => `${ek}: ${Array.isArray(ev) ? ev.join(', ') : ev}`).join(' • ')
                      : String(entry)}
                  </li>
                ))}
              </ul>
            )
          ) : typeof val === 'object' && val !== null ? (
            <pre style={{ margin: 0, color: '#c7d2fe', fontSize: '0.82rem', overflowX: 'auto' }}>{JSON.stringify(val, null, 2)}</pre>
          ) : (
            <div style={{ fontSize: '1.1rem', fontWeight: 600, color: '#fff' }}>{String(val)}</div>
          )}
        </div>
      ))}
    </div>
  );
}

