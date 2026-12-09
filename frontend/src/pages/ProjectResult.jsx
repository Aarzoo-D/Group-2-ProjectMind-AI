import React, { useEffect, useState, useRef } from 'react';
import { useParams, Link } from 'react-router-dom';
import api from '../api/axios';
import mermaid from 'mermaid';
import html2pdf from 'html2pdf.js';
import { 
  LayoutDashboard, ListChecks, Users, Boxes, Database, 
  Layers, GitMerge, Lightbulb, FileText, Download, 
  Plus, Edit2, Trash2, Maximize2, RefreshCw, Check, X, 
  Cpu, ChevronLeft, Sparkles, Code, Printer, ZoomIn, ZoomOut, RotateCcw, AlertCircle,
  Copy, CheckCheck, ShieldCheck, ArrowRight, Share2, Workflow, Server
} from 'lucide-react';

export default function ProjectResult() {
  const { id } = useParams();
  const [project, setProject] = useState(null);
  const [data, setData] = useState(null);
  const [activeTab, setActiveTab] = useState('overview');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Editing state modals
  const [editingItem, setEditingItem] = useState(null); // { type: 'requirement'|'actor'|'module'|'dbEntity'|'arch', item: object }
  const [isAddingReq, setIsAddingReq] = useState(false);

  useEffect(() => {
    mermaid.initialize({
      startOnLoad: false,
      theme: 'dark',
      securityLevel: 'loose',
      fontFamily: 'JetBrains Mono, Inter, monospace'
    });
  }, []);

  const fetchFullAnalysis = async () => {
    try {
      setLoading(true);
      setError('');
      const projRes = await api.get(`/projects/${id}/full`);
      setProject(projRes.data.project);
      setData(projRes.data.analysis);
    } catch (err) {
      console.error('Failed to load project analysis', err);
      setError(err.response?.data?.message || 'Failed to load project architecture blueprint.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchFullAnalysis();
  }, [id]);

  if (loading) {
    return (
      <div className="dashboard-layout flex-center" style={{ minHeight: '100vh', flexDirection: 'column' }}>
        <div style={{ textAlign: 'center' }}>
          <Sparkles className="spin mb-4" size={44} color="#818cf8" style={{ margin: '0 auto 1.5rem' }} />
          <h2 style={{ fontSize: '1.75rem', color: '#fff' }}>Loading Architecture Studio...</h2>
          <p className="text-secondary mt-2">Synthesizing requirements, diagrams, and database models...</p>
        </div>
      </div>
    );
  }

  if (error || !project || !data) {
    return (
      <div className="dashboard-layout flex-center" style={{ minHeight: '100vh' }}>
        <div className="card" style={{ textAlign: 'center', padding: '3.5rem 2rem', maxWidth: '520px' }}>
          <AlertCircle size={44} color="var(--error)" style={{ margin: '0 auto 1rem' }} />
          <h3 style={{ color: '#fff', marginBottom: '0.5rem' }}>Project Blueprint Not Found</h3>
          <p className="text-secondary mb-6">{error || 'The requested project analysis could not be retrieved from the database.'}</p>
          <Link to="/dashboard" className="btn-primary">Return to Dashboard</Link>
        </div>
      </div>
    );
  }

  const handleExportPDF = () => {
    const element = document.getElementById('report-content');
    if (!element) return;
    
    const opt = {
      margin:       0.4,
      filename:     `${(project.name || 'Specification').replace(/\s+/g, '_')}_Blueprint.pdf`,
      image:        { type: 'jpeg', quality: 0.98 },
      html2canvas:  { scale: 2, useCORS: true },
      jsPDF:        { unit: 'in', format: 'letter', orientation: 'portrait' }
    };
    
    html2pdf().set(opt).from(element).save();
  };

  const renderTab = () => {
    switch (activeTab) {
      case 'overview': 
        return <OverviewTab data={data} project={project} setActiveTab={setActiveTab} />;
      case 'requirements': 
        return <RequirementsTab reqs={data.requirements || []} projectId={id} refreshData={fetchFullAnalysis} setEditingItem={setEditingItem} setIsAddingReq={setIsAddingReq} />;
      case 'actors': 
        return <ActorsTab actors={data.actors || []} useCases={data.useCases || []} projectId={id} refreshData={fetchFullAnalysis} setEditingItem={setEditingItem} />;
      case 'modules': 
        return <ModulesTab modules={data.modules || []} projectId={id} refreshData={fetchFullAnalysis} setEditingItem={setEditingItem} />;
      case 'database': 
        return <DatabaseTab dbEntities={data.dbEntities || []} projectId={id} refreshData={fetchFullAnalysis} setEditingItem={setEditingItem} />;
      case 'architecture': 
        return <ArchitectureTab options={data.architectureOptions || []} projectId={id} refreshData={fetchFullAnalysis} setEditingItem={setEditingItem} />;
      case 'diagrams': 
        return <DiagramsTab diagrams={data.diagrams || []} projectId={id} refreshData={fetchFullAnalysis} project={project} />;
      case 'insights': 
        return <InsightsTab insights={data.insights} />;
      case 'report': 
        return <ReportTab project={project} data={data} handleExportPDF={handleExportPDF} />;
      default: 
        return null;
    }
  };

  return (
    <div className="dashboard-layout">
      {/* Sidebar Workspace Navigation */}
      <aside className="sidebar">
        <div>
          <div className="sidebar-logo">
            <Link to="/dashboard" style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', textDecoration: 'none' }}>
              <ChevronLeft size={18} color="var(--text-secondary)" />
              <div className="logo-icon-wrap">
                <Cpu size={18} color="#818cf8" />
              </div>
              <span style={{ fontSize: '1.05rem', fontWeight: 700, color: '#fff' }}>Workspace</span>
            </Link>
          </div>

          <nav className="sidebar-nav">
            <button className={`nav-item ${activeTab === 'overview' ? 'active' : ''}`} onClick={() => setActiveTab('overview')}>
              <LayoutDashboard size={18} />
              <span>Overview</span>
            </button>
            <button className={`nav-item ${activeTab === 'requirements' ? 'active' : ''}`} onClick={() => setActiveTab('requirements')}>
              <ListChecks size={18} />
              <span>Requirements ({data.requirements?.length || 0})</span>
            </button>
            <button className={`nav-item ${activeTab === 'actors' ? 'active' : ''}`} onClick={() => setActiveTab('actors')}>
              <Users size={18} />
              <span>Actors ({data.actors?.length || 0})</span>
            </button>
            <button className={`nav-item ${activeTab === 'modules' ? 'active' : ''}`} onClick={() => setActiveTab('modules')}>
              <Boxes size={18} />
              <span>Modules ({data.modules?.length || 0})</span>
            </button>
            <button className={`nav-item ${activeTab === 'database' ? 'active' : ''}`} onClick={() => setActiveTab('database')}>
              <Database size={18} />
              <span>Database Schema ({data.dbEntities?.length || 0})</span>
            </button>
            <button className={`nav-item ${activeTab === 'architecture' ? 'active' : ''}`} onClick={() => setActiveTab('architecture')}>
              <Layers size={18} />
              <span>Architecture (6)</span>
            </button>
            <button className={`nav-item ${activeTab === 'diagrams' ? 'active' : ''}`} onClick={() => setActiveTab('diagrams')}>
              <GitMerge size={18} />
              <span>Diagram Studio (11)</span>
            </button>
            <button className={`nav-item ${activeTab === 'insights' ? 'active' : ''}`} onClick={() => setActiveTab('insights')}>
              <Lightbulb size={18} />
              <span>Insights & Risks</span>
            </button>
            <button className={`nav-item ${activeTab === 'report' ? 'active' : ''}`} onClick={() => setActiveTab('report')}>
              <FileText size={18} />
              <span>Final Report</span>
            </button>
          </nav>
        </div>

        <div className="sidebar-footer">
          <Link to="/dashboard" className="btn-ghost full-width" style={{ justifyContent: 'flex-start' }}>
            <ChevronLeft size={16} /> Back to Dashboard
          </Link>
        </div>
      </aside>

      {/* Main Analysis Studio Container */}
      <main className="dashboard-content">
        <header className="dashboard-header">
          <div>
            <div className="flex-gap-2 mb-2">
              <span className="badge badge-ai" style={{ fontSize: '0.75rem' }}>
                {project.domain || 'Software Specification'}
              </span>
              <span className={`badge ${project.status === 'COMPLETED' ? 'badge-success' : 'badge-warning'}`}>
                {project.status}
              </span>
            </div>
            <h1 style={{ fontSize: '1.95rem' }}>{project.name}</h1>
            <p className="text-secondary">{project.description || 'Full architectural blueprint and engineering specification.'}</p>
          </div>

          <div className="flex-gap-2">
            <button className="btn-secondary" onClick={() => window.print()} title="Print specification preview">
              <Printer size={16} />
              <span>Print Preview</span>
            </button>
            <button className="btn-primary" onClick={handleExportPDF}>
              <Download size={16} />
              <span>Export PDF Blueprint</span>
            </button>
          </div>
        </header>

        {/* Dynamic Tab Body */}
        <div className="tab-container">
          {renderTab()}
        </div>
      </main>

      {/* Edit Item Modal */}
      {editingItem && (
        <EditModal 
          editingItem={editingItem} 
          setEditingItem={setEditingItem} 
          projectId={id} 
          refreshData={fetchFullAnalysis} 
        />
      )}

      {/* Add Requirement Modal */}
      {isAddingReq && (
        <AddRequirementModal 
          projectId={id} 
          setIsAddingReq={setIsAddingReq} 
          refreshData={fetchFullAnalysis} 
        />
      )}
    </div>
  );
}

/* ==================== 1. OVERVIEW TAB ==================== */

function OverviewTab({ data, project, setActiveTab }) {
  const techStack = data.insights?.techStackJson 
    ? (typeof data.insights.techStackJson === 'string' ? JSON.parse(data.insights.techStackJson || '[]') : data.insights.techStackJson)
    : [];

  return (
    <div>
      {/* Metric Cards */}
      <div className="stats-grid mb-6">
        <div className="stat-card" style={{ cursor: 'pointer' }} onClick={() => setActiveTab('requirements')}>
          <div className="flex-between">
            <span className="text-xs text-muted font-mono">REQUIREMENTS</span>
            <ListChecks size={18} color="#818cf8" />
          </div>
          <div className="stat-card-val text-accent">{data.requirements?.length || 0}</div>
          <p className="text-xs text-secondary">FR & NFR Extracted</p>
        </div>

        <div className="stat-card" style={{ cursor: 'pointer' }} onClick={() => setActiveTab('actors')}>
          <div className="flex-between">
            <span className="text-xs text-muted font-mono">SYSTEM ACTORS</span>
            <Users size={18} color="#06b6d4" />
          </div>
          <div className="stat-card-val" style={{ color: '#06b6d4' }}>{data.actors?.length || 0}</div>
          <p className="text-xs text-secondary">Personas & Operations</p>
        </div>

        <div className="stat-card" style={{ cursor: 'pointer' }} onClick={() => setActiveTab('modules')}>
          <div className="flex-between">
            <span className="text-xs text-muted font-mono">MODULES</span>
            <Boxes size={18} color="#34d399" />
          </div>
          <div className="stat-card-val" style={{ color: '#34d399' }}>{data.modules?.length || 0}</div>
          <p className="text-xs text-secondary">Decoupled Boundaries</p>
        </div>

        <div className="stat-card" style={{ cursor: 'pointer' }} onClick={() => setActiveTab('database')}>
          <div className="flex-between">
            <span className="text-xs text-muted font-mono">DB ENTITIES</span>
            <Database size={18} color="#f59e0b" />
          </div>
          <div className="stat-card-val" style={{ color: '#f59e0b' }}>{data.dbEntities?.length || 0}</div>
          <p className="text-xs text-secondary">Normalized Tables</p>
        </div>

        <div className="stat-card" style={{ cursor: 'pointer' }} onClick={() => setActiveTab('diagrams')}>
          <div className="flex-between">
            <span className="text-xs text-muted font-mono">UML DIAGRAMS</span>
            <GitMerge size={18} color="#c084fc" />
          </div>
          <div className="stat-card-val" style={{ color: '#c084fc' }}>{data.diagrams?.length || 11}</div>
          <p className="text-xs text-secondary">Interactive Mermaid Models</p>
        </div>
      </div>

      {/* Project Overview Card */}
      <div className="card mb-6">
        <h3 className="mb-2" style={{ fontSize: '1.25rem', color: '#fff' }}>System Executive Summary</h3>
        <p className="text-secondary" style={{ lineHeight: '1.7' }}>
          {project.description || 'This software architecture blueprint was generated through automated multi-stage parsing of raw functional and technical specifications.'}
        </p>
      </div>

      {/* Recommended Architecture Spotlight */}
      {data.architectureOptions?.[0] && (
        <div className="card mb-6 card-glow">
          <div className="flex-between mb-2">
            <div className="flex-gap-2">
              <Server size={20} color="#818cf8" />
              <h3 style={{ color: '#fff', fontSize: '1.2rem' }}>Recommended Pattern: {data.architectureOptions[0].type}</h3>
            </div>
            <span className="badge badge-success">Top Architectural Match</span>
          </div>
          <p className="text-secondary text-sm mb-4" style={{ lineHeight: '1.6' }}>
            {data.architectureOptions[0].description}
          </p>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: '1rem', background: 'rgba(7, 11, 22, 0.7)', padding: '1rem', borderRadius: 'var(--radius-md)' }}>
            <div>
              <span className="text-xs text-muted block font-mono">COMPLEXITY</span>
              <strong style={{ color: '#fff' }}>{data.architectureOptions[0].complexity}</strong>
            </div>
            <div>
              <span className="text-xs text-muted block font-mono">SCALABILITY</span>
              <strong style={{ color: '#fff' }}>{data.architectureOptions[0].scalability}</strong>
            </div>
            <div>
              <span className="text-xs text-muted block font-mono">DEPLOYMENT</span>
              <strong style={{ color: '#fff' }}>{data.architectureOptions[0].deployment}</strong>
            </div>
          </div>
        </div>
      )}

      {/* Suggested Technology Stack */}
      {techStack.length > 0 && (
        <div className="card mb-6">
          <h3 className="mb-3" style={{ fontSize: '1.15rem', color: '#fff' }}>Synthesized Technology Stack</h3>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.65rem' }}>
            {techStack.map((tech, i) => (
              <span key={i} className="badge badge-ai" style={{ fontSize: '0.85rem', padding: '0.45rem 0.95rem' }}>
                {tech}
              </span>
            ))}
          </div>
        </div>
      )}

      {/* Quick Action Navigation */}
      <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap' }}>
        <button className="btn-secondary" onClick={() => setActiveTab('requirements')}>
          <ListChecks size={16} /> Explore Requirements
        </button>
        <button className="btn-secondary" onClick={() => setActiveTab('architecture')}>
          <Layers size={16} /> Compare 6 Architecture Patterns
        </button>
        <button className="btn-secondary" onClick={() => setActiveTab('diagrams')}>
          <GitMerge size={16} /> Open Diagram Studio
        </button>
        <button className="btn-secondary" onClick={() => setActiveTab('report')}>
          <FileText size={16} /> View Final Blueprint Report
        </button>
      </div>
    </div>
  );
}

/* ==================== 2. REQUIREMENTS TAB ==================== */

function RequirementsTab({ reqs = [], projectId, refreshData, setEditingItem, setIsAddingReq }) {
  const [filterType, setFilterType] = useState('ALL');
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [priorityFilter, setPriorityFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [moduleFilter, setModuleFilter] = useState('ALL');
  const [reqSearch, setReqSearch] = useState('');

  const handleStatusChange = async (req, newStatus) => {
    try {
      await api.put(`/projects/${projectId}/requirements/${req.id}`, { ...req, status: newStatus });
      refreshData();
    } catch (err) {
      alert('Failed to update status: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleDelete = async (reqId) => {
    if (!window.confirm('Delete this requirement from the architecture model?')) return;
    try {
      await api.delete(`/projects/${projectId}/requirements/${reqId}`);
      refreshData();
    } catch (err) {
      alert('Error deleting requirement: ' + (err.response?.data?.message || err.message));
    }
  };

  const uniqueModules = ['ALL', ...new Set(reqs.map(r => r.relatedModule).filter(Boolean))];

  const filteredReqs = reqs.filter(r => {
    const matchesType = filterType === 'ALL' || r.type === filterType;
    const matchesPriority = priorityFilter === 'ALL' || (r.priority || '').toUpperCase() === priorityFilter;
    const reqSource = (r.source || 'EXTRACTED').toUpperCase();
    const matchesSource = sourceFilter === 'ALL' || reqSource === sourceFilter;
    const matchesStatus = statusFilter === 'ALL' || (r.status || 'DRAFT').toUpperCase() === statusFilter;
    const matchesModule = moduleFilter === 'ALL' || r.relatedModule === moduleFilter;
    const q = reqSearch.toLowerCase();
    const matchesSearch = !q || (r.description || '').toLowerCase().includes(q) || (r.relatedModule || '').toLowerCase().includes(q) || (r.relatedActor || '').toLowerCase().includes(q);
    return matchesType && matchesPriority && matchesSource && matchesStatus && matchesModule && matchesSearch;
  });

  const extractedCount = reqs.filter(r => (r.source || 'EXTRACTED').toUpperCase() === 'EXTRACTED').length;
  const inferredCount = reqs.filter(r => (r.source || '').toUpperCase() === 'AI_INFERRED').length;
  const recommendedCount = reqs.filter(r => (r.source || '').toUpperCase() === 'AI_RECOMMENDED').length;

  return (
    <div>
      <div className="flex-between mb-4" style={{ flexWrap: 'wrap', gap: '1rem' }}>
        <div style={{ display: 'flex', gap: '0.65rem', flexWrap: 'wrap', alignItems: 'center' }}>
          {/* Functional / Non-Functional Type Filter */}
          <div className="diagram-type-pills">
            <button className={`pill-btn ${filterType === 'ALL' ? 'active' : ''}`} onClick={() => setFilterType('ALL')}>
              All ({reqs.length})
            </button>
            <button className={`pill-btn ${filterType === 'FUNCTIONAL' ? 'active' : ''}`} onClick={() => setFilterType('FUNCTIONAL')}>
              Functional ({reqs.filter(r => r.type === 'FUNCTIONAL').length})
            </button>
            <button className={`pill-btn ${filterType === 'NON_FUNCTIONAL' ? 'active' : ''}`} onClick={() => setFilterType('NON_FUNCTIONAL')}>
              Non-Functional ({reqs.filter(r => r.type === 'NON_FUNCTIONAL').length})
            </button>
          </div>

          {/* Three-Tier Provenance Filter */}
          <div className="diagram-type-pills">
            <button className={`pill-btn ${sourceFilter === 'ALL' ? 'active' : ''}`} onClick={() => setSourceFilter('ALL')}>
              All Sources
            </button>
            <button className={`pill-btn ${sourceFilter === 'EXTRACTED' ? 'active' : ''}`} onClick={() => setSourceFilter('EXTRACTED')} title="Directly extracted from user input">
              User Specified ({extractedCount})
            </button>
            <button className={`pill-btn ${sourceFilter === 'AI_INFERRED' ? 'active' : ''}`} onClick={() => setSourceFilter('AI_INFERRED')} title="Inferred domain requirements">
              AI Inferred ({inferredCount})
            </button>
            <button className={`pill-btn ${sourceFilter === 'AI_RECOMMENDED' ? 'active' : ''}`} onClick={() => setSourceFilter('AI_RECOMMENDED')} title="AI architectural best-practice recommendations">
              AI Recommendations ({recommendedCount})
            </button>
          </div>

          <select 
            value={priorityFilter} 
            onChange={e => setPriorityFilter(e.target.value)}
            style={{
              background: 'var(--bg-surface)',
              border: '1px solid var(--border-subtle)',
              color: '#fff',
              padding: '0.45rem 0.85rem',
              borderRadius: 'var(--radius-pill)',
              fontSize: '0.85rem',
              width: 'auto'
            }}
          >
            <option value="ALL">All Priorities</option>
            <option value="HIGH">High Priority</option>
            <option value="MEDIUM">Medium Priority</option>
            <option value="LOW">Low Priority</option>
          </select>

          <select 
            value={statusFilter} 
            onChange={e => setStatusFilter(e.target.value)}
            style={{
              background: 'var(--bg-surface)',
              border: '1px solid var(--border-subtle)',
              color: '#fff',
              padding: '0.45rem 0.85rem',
              borderRadius: 'var(--radius-pill)',
              fontSize: '0.85rem',
              width: 'auto'
            }}
          >
            <option value="ALL">All Statuses</option>
            <option value="DRAFT">Draft</option>
            <option value="PROPOSED">Proposed</option>
            <option value="APPROVED">Approved</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="COMPLETED">Completed</option>
            <option value="REJECTED">Rejected</option>
          </select>

          <select 
            value={moduleFilter} 
            onChange={e => setModuleFilter(e.target.value)}
            style={{
              background: 'var(--bg-surface)',
              border: '1px solid var(--border-subtle)',
              color: '#fff',
              padding: '0.45rem 0.85rem',
              borderRadius: 'var(--radius-pill)',
              fontSize: '0.85rem',
              width: 'auto'
            }}
          >
            {uniqueModules.map(m => (
              <option key={m} value={m}>{m === 'ALL' ? 'All Modules' : m}</option>
            ))}
          </select>

          <input
            type="text"
            placeholder="Search requirements..."
            value={reqSearch}
            onChange={e => setReqSearch(e.target.value)}
            style={{ width: '210px', padding: '0.45rem 0.85rem', fontSize: '0.85rem' }}
          />
        </div>

        <button className="btn-primary" onClick={() => setIsAddingReq(true)}>
          <Plus size={16} /> Add Custom Requirement
        </button>
      </div>

      <div className="req-grid">
        {filteredReqs.map((r, i) => {
          const reqSource = (r.source || 'EXTRACTED').toUpperCase();
          const confidencePct = r.confidenceScore ? Math.round(r.confidenceScore * 100) : 95;

          return (
            <div key={r.id || i} className={`req-card priority-${(r.priority || 'medium').toLowerCase()}`}>
              <div className="req-header">
                <div className="flex-gap-2" style={{ flexWrap: 'wrap', alignItems: 'center' }}>
                  <span className="font-mono text-accent" style={{ fontWeight: 700 }}>
                    {r.type === 'FUNCTIONAL' ? `FR-${i + 1}` : `NFR-${i + 1}`}
                  </span>
                  
                  <span className={`badge ${r.priority === 'HIGH' ? 'badge-error' : r.priority === 'LOW' ? 'badge-success' : 'badge-warning'}`}>
                    {r.priority || 'MEDIUM'}
                  </span>

                  {/* Provenance Badge */}
                  {r.isUserEdited ? (
                    <span className="badge badge-edited">User Edited</span>
                  ) : reqSource === 'EXTRACTED' ? (
                    <span className="badge" style={{ background: 'rgba(16, 185, 129, 0.15)', color: '#34d399', border: '1px solid rgba(16, 185, 129, 0.3)' }}>
                      User Specified
                    </span>
                  ) : reqSource === 'AI_INFERRED' ? (
                    <span className="badge badge-ai" style={{ background: 'rgba(99, 102, 241, 0.15)', color: '#818cf8', border: '1px solid rgba(99, 102, 241, 0.3)' }}>
                      AI Inferred
                    </span>
                  ) : (
                    <span className="badge" style={{ background: 'rgba(245, 158, 11, 0.15)', color: '#fbbf24', border: '1px solid rgba(245, 158, 11, 0.3)' }}>
                      AI Recommendation
                    </span>
                  )}

                  {/* Quality & Traceability Metadata */}
                  <span className="text-xs font-mono" style={{ background: 'rgba(255,255,255,0.05)', padding: '2px 6px', borderRadius: '4px', color: 'var(--text-secondary)' }}>
                    {confidencePct}% conf
                  </span>

                  {r.category && r.category !== 'CORE_ACTION' && (
                    <span className="badge" style={{ background: 'rgba(6, 182, 212, 0.12)', color: '#22d3ee', fontSize: '0.72rem' }}>
                      {r.category}
                    </span>
                  )}
                </div>

                <div className="flex-gap-2">
                  <select
                    value={r.status || 'DRAFT'}
                    onChange={(e) => handleStatusChange(r, e.target.value)}
                    style={{
                      background: 'rgba(13,18,36,0.9)',
                      border: '1px solid var(--border-subtle)',
                      color: '#c7d2fe',
                      fontSize: '0.72rem',
                      padding: '2px 6px',
                      borderRadius: '6px',
                      width: 'auto'
                    }}
                    title="Requirement Status"
                  >
                    <option value="DRAFT">Draft</option>
                    <option value="PROPOSED">Proposed</option>
                    <option value="APPROVED">Approved</option>
                    <option value="IN_PROGRESS">In Progress</option>
                    <option value="COMPLETED">Completed</option>
                    <option value="REJECTED">Rejected</option>
                  </select>
                  <button className="btn-ghost" title="Edit Requirement" onClick={() => setEditingItem({ type: 'requirement', item: r })}>
                    <Edit2 size={15} />
                  </button>
                  <button className="btn-ghost" title="Delete Requirement" onClick={() => handleDelete(r.id)}>
                    <Trash2 size={15} color="var(--error)" />
                  </button>
                </div>
              </div>

              <p style={{ color: '#fff', fontSize: '0.95rem', lineHeight: '1.6', margin: '0.65rem 0' }}>{r.description}</p>

              {(r.relatedModule || r.relatedActor) && (
                <div className="mt-3 flex-between text-xs text-muted" style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: '0.65rem', flexWrap: 'wrap', gap: '0.5rem' }}>
                  {r.relatedModule && (
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.35rem' }}>
                      <strong style={{ color: 'var(--text-secondary)' }}>Module:</strong> 
                      <span className="text-accent" style={{ background: 'rgba(129, 140, 248, 0.1)', padding: '2px 8px', borderRadius: '4px' }}>
                        {r.relatedModule}
                      </span>
                    </span>
                  )}
                  {r.relatedActor && (
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.35rem' }}>
                      <strong style={{ color: 'var(--text-secondary)' }}>Actor:</strong> 
                      <span style={{ color: '#38bdf8', background: 'rgba(56, 189, 248, 0.1)', padding: '2px 8px', borderRadius: '4px' }}>
                        {r.relatedActor}
                      </span>
                    </span>
                  )}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ==================== 3. ACTORS TAB ==================== */

function ActorsTab({ actors = [], useCases = [], projectId, refreshData, setEditingItem }) {
  const handleDelete = async (actorId) => {
    if (!window.confirm('Delete this actor and unlink associated use cases?')) return;
    try {
      await api.delete(`/projects/${projectId}/actors/${actorId}`);
      refreshData();
    } catch (err) {
      alert('Error deleting actor: ' + (err.response?.data?.message || err.message));
    }
  };

  return (
    <div>
      <div className="flex-between mb-4">
        <div>
          <h3 style={{ fontSize: '1.25rem', color: '#fff' }}>System Actors & Mapped Use Cases</h3>
          <p className="text-secondary text-sm">Identified user personas, external systems, and their specific operational responsibilities.</p>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(340px, 1fr))', gap: '1.5rem' }}>
        {actors.map((a, i) => {
          const associatedCases = useCases.filter(u => u.actor?.id === a.id || u.actorName === a.name);

          return (
            <div key={a.id || i} className="card">
              <div className="flex-between mb-2">
                <div className="flex-gap-2">
                  <h3 style={{ color: '#fff', fontSize: '1.2rem' }}>{a.name}</h3>
                  {a.isUserEdited ? <span className="badge badge-edited">Edited</span> : <span className="badge badge-ai">AI</span>}
                </div>
                <div className="flex-gap-2">
                  <button className="btn-ghost" onClick={() => setEditingItem({ type: 'actor', item: a })} title="Edit Actor">
                    <Edit2 size={15} />
                  </button>
                  <button className="btn-ghost" onClick={() => handleDelete(a.id)} title="Delete Actor">
                    <Trash2 size={15} color="var(--error)" />
                  </button>
                </div>
              </div>

              <p className="text-secondary text-sm mb-4" style={{ lineHeight: '1.6' }}>{a.description}</p>

              <h4 className="text-xs text-muted mb-2 font-mono">ASSOCIATED USE CASES:</h4>
              {associatedCases.length > 0 ? (
                <ul style={{ listStyle: 'inside disc', fontSize: '0.85rem', color: '#fff', display: 'flex', flexDirection: 'column', gap: '0.35rem' }}>
                  {associatedCases.map((u, j) => (
                    <li key={j}>{u.title}</li>
                  ))}
                </ul>
              ) : (
                <p className="text-xs text-muted">Primary system actor; operations mapped to core modules.</p>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ==================== 4. MODULES TAB ==================== */

function ModulesTab({ modules = [], projectId, refreshData, setEditingItem }) {
  const handleDelete = async (modId) => {
    if (!window.confirm('Delete this system module?')) return;
    try {
      await api.delete(`/projects/${projectId}/modules/${modId}`);
      refreshData();
    } catch (err) {
      alert('Error deleting module: ' + (err.response?.data?.message || err.message));
    }
  };

  return (
    <div>
      <div className="flex-between mb-4">
        <div>
          <h3 style={{ fontSize: '1.25rem', color: '#fff' }}>Decomposed System Modules</h3>
          <p className="text-secondary text-sm">Decoupled functional components and services providing distinct domain boundaries.</p>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(340px, 1fr))', gap: '1.5rem' }}>
        {modules.map((m, i) => {
          let featureList = [];
          try {
            featureList = typeof m.features === 'string' ? JSON.parse(m.features || '[]') : (m.features || []);
          } catch (e) {
            featureList = m.features ? [m.features] : [];
          }

          return (
            <div key={m.id || i} className="card">
              <div className="flex-between mb-2">
                <div className="flex-gap-2">
                  <h3 style={{ color: '#fff', fontSize: '1.2rem' }}>{m.name}</h3>
                  {m.isUserEdited ? <span className="badge badge-edited">Edited</span> : <span className="badge badge-ai">AI</span>}
                </div>
                <div className="flex-gap-2">
                  <button className="btn-ghost" onClick={() => setEditingItem({ type: 'module', item: m })} title="Edit Module">
                    <Edit2 size={15} />
                  </button>
                  <button className="btn-ghost" onClick={() => handleDelete(m.id)} title="Delete Module">
                    <Trash2 size={15} color="var(--error)" />
                  </button>
                </div>
              </div>

              <p className="text-secondary text-sm mb-4" style={{ lineHeight: '1.6' }}>{m.purpose}</p>

              {featureList.length > 0 && (
                <>
                  <h4 className="text-xs text-muted mb-2 font-mono">RESPONSIBILITIES & FEATURES:</h4>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.45rem' }}>
                    {featureList.map((f, j) => (
                      <span key={j} className="badge badge-info" style={{ fontSize: '0.8rem' }}>{f}</span>
                    ))}
                  </div>
                </>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ==================== 5. DATABASE TAB ==================== */

function DatabaseTab({ dbEntities = [], projectId, refreshData, setEditingItem }) {
  const handleDelete = async (entId) => {
    if (!window.confirm('Delete this database entity schema?')) return;
    try {
      await api.delete(`/projects/${projectId}/db-entities/${entId}`);
      refreshData();
    } catch (err) {
      alert('Error deleting entity: ' + (err.response?.data?.message || err.message));
    }
  };

  return (
    <div>
      <div className="flex-between mb-4">
        <div>
          <h3 style={{ fontSize: '1.25rem', color: '#fff' }}>Relational Database Entities</h3>
          <p className="text-secondary text-sm">Normalized tables, primary keys, and data attributes synthesized from specifications.</p>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(360px, 1fr))', gap: '1.5rem' }}>
        {dbEntities.map((e, i) => {
          let attrList = [];
          try {
            attrList = typeof e.attributesJson === 'string' ? JSON.parse(e.attributesJson || '[]') : (e.attributesJson || []);
          } catch (err) {
            attrList = e.attributesJson ? [e.attributesJson] : [];
          }

          return (
            <div key={e.id || i} className="card">
              <div className="flex-between mb-2">
                <div className="flex-gap-2">
                  <h3 className="font-mono text-accent" style={{ fontSize: '1.2rem', fontWeight: 700 }}>{e.name.toUpperCase()}</h3>
                  {e.isUserEdited ? <span className="badge badge-edited">Edited</span> : <span className="badge badge-ai">AI</span>}
                </div>
                <div className="flex-gap-2">
                  <button className="btn-ghost" onClick={() => setEditingItem({ type: 'dbEntity', item: e })} title="Edit Entity">
                    <Edit2 size={15} />
                  </button>
                  <button className="btn-ghost" onClick={() => handleDelete(e.id)} title="Delete Entity">
                    <Trash2 size={15} color="var(--error)" />
                  </button>
                </div>
              </div>

              <p className="text-secondary text-sm mb-4" style={{ lineHeight: '1.6' }}>{e.description}</p>

              <h4 className="text-xs text-muted mb-2 font-mono">ATTRIBUTES & DATA TYPES:</h4>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.45rem' }}>
                {attrList.map((attr, j) => (
                  <div key={j} style={{
                    background: 'rgba(7, 11, 22, 0.7)',
                    padding: '0.5rem 0.85rem',
                    borderRadius: 'var(--radius-sm)',
                    fontSize: '0.85rem',
                    fontFamily: 'var(--font-mono)',
                    border: '1px solid var(--border-subtle)',
                    color: '#c7d2fe'
                  }}>
                    {attr}
                  </div>
                ))}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ==================== 6. ARCHITECTURE TAB ==================== */

function ArchitectureTab({ options = [], projectId, refreshData, setEditingItem }) {
  return (
    <div>
      <div className="flex-between mb-4">
        <div>
          <h3 style={{ fontSize: '1.25rem', color: '#fff' }}>6-Pattern Architecture Explorer</h3>
          <p className="text-secondary text-sm">Compare complexity, scalability, and deployment trade-offs across major industry patterns.</p>
        </div>
      </div>

      <div className="arch-grid">
        {options.map((opt, i) => {
          const isRecommended = (opt.type || '').toLowerCase().includes('microservice') || 
                                (opt.type || '').toLowerCase().includes('cloud-native') ||
                                i === 0;

          return (
            <div key={opt.id || i} className={`arch-card ${isRecommended ? 'recommended' : ''}`}>
              <div className="flex-between mb-2">
                <h3 style={{ color: '#fff', fontSize: '1.25rem' }}>{opt.type}</h3>
                {isRecommended && <span className="badge badge-success">Recommended Pattern</span>}
              </div>

              <p className="text-secondary text-sm mb-4" style={{ lineHeight: '1.6' }}>{opt.description}</p>

              <div style={{
                display: 'grid',
                gridTemplateColumns: '1fr 1fr 1fr',
                gap: '0.5rem',
                background: 'rgba(7, 11, 22, 0.7)',
                padding: '0.85rem',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.75rem',
                marginBottom: '1.25rem',
                border: '1px solid var(--border-subtle)'
              }}>
                <div>
                  <span className="text-muted block font-mono">Complexity</span>
                  <strong style={{ color: '#fff' }}>{opt.complexity || 'Moderate'}</strong>
                </div>
                <div>
                  <span className="text-muted block font-mono">Scalability</span>
                  <strong style={{ color: '#fff' }}>{opt.scalability || 'High'}</strong>
                </div>
                <div>
                  <span className="text-muted block font-mono">Deployment</span>
                  <strong style={{ color: '#fff' }}>{opt.deployment || 'Docker / K8s'}</strong>
                </div>
              </div>

              <div style={{ marginBottom: '0.85rem' }}>
                <h4 className="text-xs text-success mb-1 font-mono">ADVANTAGES:</h4>
                <p className="text-xs text-secondary">{opt.advantages}</p>
              </div>

              <div>
                <h4 className="text-xs text-error mb-1 font-mono">LIMITATIONS:</h4>
                <p className="text-xs text-secondary">{opt.limitations}</p>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ==================== 7. DIAGRAM STUDIO TAB ==================== */

function DiagramsTab({ diagrams = [], projectId, refreshData, project }) {
  const diagramTypes = [
    'USE_CASE', 'CLASS', 'SEQUENCE', 'ACTIVITY', 'DFD_LEVEL_0', 
    'DFD_LEVEL_1', 'ER_DIAGRAM', 'COMPONENT', 'DEPLOYMENT', 'SYSTEM_ARCHITECTURE', 'FLOWCHART', 'STATE_DIAGRAM'
  ];

  const [selectedType, setSelectedType] = useState('USE_CASE');
  const [selectedComplexity, setSelectedComplexity] = useState('DETAILED');
  const [generating, setGenerating] = useState(false);
  const [showCode, setShowCode] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState(false);
  const [svgContent, setSvgContent] = useState('');
  const [renderError, setRenderError] = useState(null);
  const [zoomLevel, setZoomLevel] = useState(1);
  const [copiedCode, setCopiedCode] = useState(false);

  // Find diagram corresponding to selectedType
  const activeDiagram = diagrams.find(d => d.diagramType?.toUpperCase() === selectedType) || {
    diagramType: selectedType,
    complexityLevel: selectedComplexity,
    mermaidCode: `graph TD\n    Client["Client / WebApp"] --> Gateway["API Gateway"]\n    Gateway --> Auth["Authentication Service"]\n    Gateway --> Core["Core Application Logic"]\n    Core --> DB[("Database Storage")]`,
    explanation: `Architectural blueprint for ${selectedType.replace(/_/g, ' ')}.`
  };

  const [mermaidCode, setMermaidCode] = useState(activeDiagram.mermaidCode);

  useEffect(() => {
    setMermaidCode(activeDiagram.mermaidCode);
  }, [selectedType, diagrams]);

  // Robust SVG rendering with mermaid.render
  useEffect(() => {
    let isCancelled = false;

    const renderDiagram = async () => {
      if (!mermaidCode || !mermaidCode.trim()) {
        setSvgContent('');
        return;
      }

      // Clean up markdown fences if present
      let clean = mermaidCode.trim();
      if (clean.startsWith('```mermaid')) {
        clean = clean.replace(/^```mermaid\s*/i, '').replace(/```\s*$/, '').trim();
      } else if (clean.startsWith('```')) {
        clean = clean.replace(/^```\s*/, '').replace(/```\s*$/, '').trim();
      }

      try {
        const id = 'svg-render-' + Math.random().toString(36).substring(2, 9);
        const { svg } = await mermaid.render(id, clean);
        if (!isCancelled) {
          setSvgContent(svg);
          setRenderError(null);
        }
      } catch (err) {
        if (!isCancelled) {
          console.warn('Mermaid rendering issue:', err);
          setRenderError(err.message || 'Diagram syntax error');
        }
      }
    };

    renderDiagram();

    return () => {
      isCancelled = true;
    };
  }, [mermaidCode, selectedType]);

  const handleRegenerate = async () => {
    setGenerating(true);
    setRenderError(null);
    try {
      const res = await api.post(`/projects/${projectId}/diagrams/generate`, {
        diagramType: selectedType,
        complexityLevel: selectedComplexity
      });
      setMermaidCode(res.data.mermaidCode);
      refreshData();
    } catch (err) {
      alert('Failed to generate diagram: ' + (err.response?.data?.message || err.message));
    } finally {
      setGenerating(false);
    }
  };

  const handleCopyCode = () => {
    navigator.clipboard.writeText(mermaidCode);
    setCopiedCode(true);
    setTimeout(() => setCopiedCode(false), 2000);
  };

  const handleDownloadSvg = () => {
    if (!svgContent) return;
    const blob = new Blob([svgContent], { type: 'image/svg+xml;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${(project?.name || 'diagram').replace(/\s+/g, '_')}_${selectedType}.svg`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const handleDownloadPng = () => {
    if (!svgContent) return;
    const svgBlob = new Blob([svgContent], { type: 'image/svg+xml;charset=utf-8' });
    const url = URL.createObjectURL(svgBlob);
    const img = new Image();
    img.onload = () => {
      const canvas = document.createElement('canvas');
      canvas.width = Math.max(img.width * 2, 1200);
      canvas.height = Math.max(img.height * 2, 800);
      const ctx = canvas.getContext('2d');
      ctx.fillStyle = '#030712';
      ctx.fillRect(0, 0, canvas.width, canvas.height);
      ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
      URL.revokeObjectURL(url);
      const pngUrl = canvas.toDataURL('image/png');
      const a = document.createElement('a');
      a.href = pngUrl;
      a.download = `${(project?.name || 'diagram').replace(/\s+/g, '_')}_${selectedType}.png`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
    };
    img.src = url;
  };

  return (
    <div className="diagram-studio">
      {/* Studio Toolbar */}
      <div className="diagram-toolbar">
        <div className="diagram-type-pills">
          {diagramTypes.map(type => (
            <button 
              key={type} 
              className={`pill-btn ${selectedType === type ? 'active' : ''}`}
              onClick={() => setSelectedType(type)}
            >
              {type.replace(/_/g, ' ')}
            </button>
          ))}
        </div>

        <div className="flex-gap-2" style={{ flexWrap: 'wrap' }}>
          <select 
            value={selectedComplexity} 
            onChange={(e) => setSelectedComplexity(e.target.value)}
            style={{
              background: 'var(--bg-deep)',
              border: '1px solid var(--border-glass)',
              color: '#fff',
              padding: '0.45rem 0.85rem',
              borderRadius: 'var(--radius-pill)',
              fontSize: '0.85rem',
              width: 'auto'
            }}
          >
            <option value="SIMPLE">SIMPLE VARIANT</option>
            <option value="DETAILED">DETAILED VARIANT</option>
            <option value="ALTERNATIVE">ALTERNATIVE VARIANT</option>
          </select>

          <button className="btn-secondary" onClick={handleRegenerate} disabled={generating}>
            {generating ? <RefreshCw className="spin" size={16} /> : <RefreshCw size={16} />}
            <span>Regenerate Variant</span>
          </button>

          <button className="btn-ghost" onClick={() => setShowCode(!showCode)}>
            <Code size={16} />
            <span>{showCode ? 'View Render' : 'Edit Mermaid Code'}</span>
          </button>

          {showCode && activeDiagram?.id && (
            <button
              className="btn-primary"
              onClick={async () => {
                try {
                  await api.put(`/projects/${projectId}/diagrams/${activeDiagram.id}`, {
                    mermaidCode,
                    complexityLevel: selectedComplexity
                  });
                  refreshData();
                } catch (err) {
                  alert('Failed to save diagram: ' + (err.response?.data?.message || err.message));
                }
              }}
              style={{ padding: '0.45rem 0.85rem', fontSize: '0.82rem' }}
            >
              <Check size={15} />
              <span>Save Code</span>
            </button>
          )}

          <button className="btn-ghost" onClick={handleDownloadSvg} title="Download SVG Vector">
            <Download size={16} />
            <span>SVG</span>
          </button>

          <button className="btn-ghost" onClick={handleDownloadPng} title="Export PNG Image">
            <Download size={16} />
            <span>PNG</span>
          </button>

          <button className="btn-ghost" onClick={handleCopyCode} title="Copy Mermaid code">
            {copiedCode ? <CheckCheck size={16} color="var(--success)" /> : <Copy size={16} />}
          </button>

          <button className="btn-ghost" onClick={() => setIsFullscreen(true)} title="Fullscreen">
            <Maximize2 size={16} />
          </button>
        </div>
      </div>

      {/* Editor or Canvas */}
      {showCode ? (
        <div className="card">
          <div className="flex-between mb-3">
            <h4 style={{ color: '#fff' }}>Interactive Mermaid.js Code Editor</h4>
            <span className="text-xs text-muted font-mono">Live synchronization</span>
          </div>
          <textarea 
            value={mermaidCode} 
            onChange={(e) => setMermaidCode(e.target.value)} 
            rows="14"
            style={{
              width: '100%',
              fontFamily: 'var(--font-mono)',
              fontSize: '0.9rem',
              background: '#040711',
              color: '#818cf8',
              padding: '1.25rem',
              borderRadius: 'var(--radius-md)',
              border: '1px solid var(--border-subtle)',
              lineHeight: '1.6'
            }}
          ></textarea>
        </div>
      ) : (
        <div className="card" style={{ padding: '1rem', position: 'relative' }}>
          {/* Zoom Controls */}
          <div style={{
            position: 'absolute',
            top: '20px',
            right: '20px',
            display: 'flex',
            gap: '0.35rem',
            zIndex: 10,
            background: 'rgba(3, 7, 18, 0.75)',
            border: '1px solid var(--border-subtle)',
            padding: '4px',
            borderRadius: 'var(--radius-md)',
            backdropFilter: 'blur(8px)'
          }}>
            <button className="btn-ghost" onClick={() => setZoomLevel(prev => Math.min(prev + 0.2, 2.5))} title="Zoom In" style={{ padding: '5px' }}>
              <ZoomIn size={16} />
            </button>
            <button className="btn-ghost" onClick={() => setZoomLevel(prev => Math.max(prev - 0.2, 0.5))} title="Zoom Out" style={{ padding: '5px' }}>
              <ZoomOut size={16} />
            </button>
            <button className="btn-ghost" onClick={() => setZoomLevel(1)} title="Reset Zoom" style={{ padding: '5px' }}>
              <RotateCcw size={16} />
            </button>
          </div>

          <div className="diagram-canvas">
            {renderError ? (
              <div style={{ textAlign: 'center', padding: '2rem', color: 'var(--error)' }}>
                <AlertCircle size={36} style={{ margin: '0 auto 0.75rem' }} />
                <p style={{ fontWeight: 600 }}>Mermaid Syntax Notice</p>
                <p className="text-xs text-muted mt-1">{renderError}</p>
                <button className="btn-secondary mt-4" onClick={() => setShowCode(true)}>
                  Inspect & Edit Code
                </button>
              </div>
            ) : svgContent ? (
              <div 
                dangerouslySetInnerHTML={{ __html: svgContent }} 
                style={{ 
                  transform: `scale(${zoomLevel})`, 
                  transformOrigin: 'center center', 
                  transition: 'transform 0.2s ease',
                  width: '100%',
                  display: 'flex',
                  justifyContent: 'center'
                }}
              />
            ) : (
              <div style={{ color: 'var(--text-secondary)' }}>Rendering dynamic diagram...</div>
            )}
          </div>
        </div>
      )}

      {/* Architectural Explanation */}
      {activeDiagram.explanation && (
        <div className="card">
          <h3 style={{ fontSize: '1.15rem', color: '#fff', marginBottom: '0.45rem' }}>Architectural Walkthrough</h3>
          <p className="text-secondary" style={{ lineHeight: '1.7' }}>{activeDiagram.explanation}</p>
        </div>
      )}

      {/* Fullscreen Modal */}
      {isFullscreen && (
        <div className="modal-overlay" onClick={() => setIsFullscreen(false)}>
          <div className="modal-content large" onClick={(e) => e.stopPropagation()}>
            <div className="flex-between mb-4">
              <h3 style={{ color: '#fff' }}>{selectedType.replace(/_/g, ' ')} Diagram - Fullscreen Studio</h3>
              <button className="btn-ghost" onClick={() => setIsFullscreen(false)}>
                <X size={20} />
              </button>
            </div>
            <div className="diagram-canvas" style={{ flex: 1, height: '100%' }}>
              {svgContent ? (
                <div dangerouslySetInnerHTML={{ __html: svgContent }} style={{ width: '100%', display: 'flex', justifyContent: 'center' }} />
              ) : (
                <div>Loading preview...</div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

/* ==================== 8. INSIGHTS TAB ==================== */

function InsightsTab({ insights }) {
  if (!insights) {
    return <div className="card text-secondary">No risk insights or tech stack recommendations found.</div>;
  }

  const parseList = (field) => {
    try {
      return typeof field === 'string' ? JSON.parse(field || '[]') : (field || []);
    } catch (e) {
      return field ? [field] : [];
    }
  };

  const adv = parseList(insights.advantagesJson);
  const lim = parseList(insights.limitationsJson);
  const risks = parseList(insights.risksJson);
  const scope = parseList(insights.futureScopeJson);
  const tech = parseList(insights.techStackJson);

  return (
    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: '1.5rem' }}>
      {tech.length > 0 && (
        <div className="card" style={{ gridColumn: '1 / -1' }}>
          <h3 className="mb-3" style={{ fontSize: '1.2rem', color: '#fff' }}>Suggested Technology Stack</h3>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.65rem' }}>
            {tech.map((t, i) => (
              <span key={i} className="badge badge-ai" style={{ fontSize: '0.88rem', padding: '0.45rem 0.95rem' }}>
                {t}
              </span>
            ))}
          </div>
        </div>
      )}

      <div className="card">
        <h3 className="text-success mb-3" style={{ fontSize: '1.2rem' }}>Core Architectural Advantages</h3>
        <ul style={{ listStyle: 'inside disc', color: 'var(--text-secondary)', display: 'flex', flexDirection: 'column', gap: '0.55rem', lineHeight: '1.6' }}>
          {adv.map((a, i) => <li key={i}>{a}</li>)}
        </ul>
      </div>

      <div className="card">
        <h3 className="text-warning mb-3" style={{ fontSize: '1.2rem' }}>System Constraints & Limitations</h3>
        <ul style={{ listStyle: 'inside disc', color: 'var(--text-secondary)', display: 'flex', flexDirection: 'column', gap: '0.55rem', lineHeight: '1.6' }}>
          {lim.map((a, i) => <li key={i}>{a}</li>)}
        </ul>
      </div>

      <div className="card">
        <h3 className="text-error mb-3" style={{ fontSize: '1.2rem' }}>Engineering Risks & Mitigations</h3>
        <ul style={{ listStyle: 'inside disc', color: 'var(--text-secondary)', display: 'flex', flexDirection: 'column', gap: '0.55rem', lineHeight: '1.6' }}>
          {risks.map((a, i) => <li key={i}>{a}</li>)}
        </ul>
      </div>

      <div className="card">
        <h3 className="text-accent mb-3" style={{ fontSize: '1.2rem' }}>Future Expansion Roadmap</h3>
        <ul style={{ listStyle: 'inside disc', color: 'var(--text-secondary)', display: 'flex', flexDirection: 'column', gap: '0.55rem', lineHeight: '1.6' }}>
          {scope.map((a, i) => <li key={i}>{a}</li>)}
        </ul>
      </div>

      {insights.effortEstimationJson && (
        <div className="card" style={{ gridColumn: '1 / -1' }}>
          <h3 className="mb-2" style={{ fontSize: '1.2rem', color: '#fff' }}>Engineering Effort Estimation</h3>
          <p className="text-secondary" style={{ lineHeight: '1.7' }}>{insights.effortEstimationJson}</p>
        </div>
      )}
    </div>
  );
}

/* ==================== 9. REPORT TAB (PDF EXPORT) ==================== */

function ReportTab({ project, data, handleExportPDF }) {
  return (
    <div>
      <div className="flex-between mb-4">
        <div>
          <h3 style={{ fontSize: '1.25rem', color: '#fff' }}>Formal System Specification Report</h3>
          <p className="text-secondary text-sm">Downloadable executive report containing functional requirements, database schema, and architecture design.</p>
        </div>
        <button className="btn-primary" onClick={handleExportPDF}>
          <Download size={16} /> Download PDF Blueprint
        </button>
      </div>

      <div className="card" id="report-content" style={{ padding: '3.5rem', background: '#ffffff', color: '#111827', borderRadius: 'var(--radius-lg)' }}>
        <div style={{ borderBottom: '3px solid #111827', paddingBottom: '1.5rem', marginBottom: '2rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <div>
              <h1 style={{ color: '#111827', fontSize: '2.4rem', fontWeight: 800, marginBottom: '0.25rem' }}>{project.name}</h1>
              <h3 style={{ color: '#4f46e5', fontSize: '1.2rem', fontWeight: 600 }}>{project.domain || 'Software Specification'} Blueprint</h3>
            </div>
            <span style={{
              background: '#f3f4f6',
              border: '1px solid #d1d5db',
              padding: '0.35rem 0.85rem',
              borderRadius: '99px',
              fontSize: '0.75rem',
              fontWeight: 700,
              color: '#374151'
            }}>
              STATUS: {project.status}
            </span>
          </div>
          <p style={{ color: '#6b7280', fontSize: '0.85rem', marginTop: '0.75rem' }}>
            Generated via ProjectMind AI on {new Date().toLocaleDateString()}
          </p>
        </div>

        <h3 style={{ color: '#111827', fontSize: '1.3rem', marginBottom: '0.6rem', borderBottom: '1px solid #e5e7eb', paddingBottom: '0.3rem' }}>
          1. Executive Summary
        </h3>
        <p style={{ color: '#374151', lineHeight: '1.6', marginBottom: '2rem' }}>
          {project.description || 'No project overview details provided.'}
        </p>

        <h3 style={{ color: '#111827', fontSize: '1.3rem', marginBottom: '0.6rem', borderBottom: '1px solid #e5e7eb', paddingBottom: '0.3rem' }}>
          2. Functional Requirements
        </h3>
        <ul style={{ color: '#374151', marginBottom: '2rem', paddingLeft: '1.5rem', lineHeight: '1.7' }}>
          {data.requirements?.filter(r => r.type === 'FUNCTIONAL').map((r, i) => (
            <li key={i}><strong>FR-{i + 1}:</strong> {r.description}</li>
          ))}
        </ul>

        <h3 style={{ color: '#111827', fontSize: '1.3rem', marginBottom: '0.6rem', borderBottom: '1px solid #e5e7eb', paddingBottom: '0.3rem' }}>
          3. Non-Functional Requirements & Governance
        </h3>
        <ul style={{ color: '#374151', marginBottom: '2rem', paddingLeft: '1.5rem', lineHeight: '1.7' }}>
          {data.requirements?.filter(r => r.type === 'NON_FUNCTIONAL').map((r, i) => (
            <li key={i}>
              <strong>NFR-{i + 1} ({r.source === 'EXTRACTED' ? 'User Specified' : (r.source === 'AI_INFERRED' ? 'Domain Inferred' : 'AI Recommendation')}):</strong> {r.description}
            </li>
          ))}
        </ul>

        <h3 style={{ color: '#111827', fontSize: '1.3rem', marginBottom: '0.6rem', borderBottom: '1px solid #e5e7eb', paddingBottom: '0.3rem' }}>
          4. Decomposed System Modules
        </h3>
        <ul style={{ color: '#374151', marginBottom: '2rem', paddingLeft: '1.5rem', lineHeight: '1.7' }}>
          {data.modules?.map((m, i) => (
            <li key={i}><strong>{m.name}:</strong> {m.purpose}</li>
          ))}
        </ul>

        <h3 style={{ color: '#111827', fontSize: '1.3rem', marginBottom: '0.6rem', borderBottom: '1px solid #e5e7eb', paddingBottom: '0.3rem' }}>
          4. Recommended Architecture Pattern
        </h3>
        {data.architectureOptions?.[0] && (
          <div style={{ color: '#374151', marginBottom: '2rem', lineHeight: '1.6' }}>
            <p><strong>Pattern:</strong> {data.architectureOptions[0].type}</p>
            <p><strong>Rationale:</strong> {data.architectureOptions[0].description}</p>
            <p><strong>Complexity:</strong> {data.architectureOptions[0].complexity} | <strong>Scalability:</strong> {data.architectureOptions[0].scalability}</p>
          </div>
        )}

        <h3 style={{ color: '#111827', fontSize: '1.3rem', marginBottom: '0.6rem', borderBottom: '1px solid #e5e7eb', paddingBottom: '0.3rem' }}>
          5. Database Entities Schema
        </h3>
        <ul style={{ color: '#374151', marginBottom: '2rem', paddingLeft: '1.5rem', lineHeight: '1.7' }}>
          {data.dbEntities?.map((e, i) => (
            <li key={i}><strong>{e.name}:</strong> {e.description}</li>
          ))}
        </ul>
      </div>
    </div>
  );
}

/* ==================== EDIT & ADD MODALS ==================== */

function EditModal({ editingItem, setEditingItem, projectId, refreshData }) {
  const { type, item } = editingItem;
  const [formData, setFormData] = useState({ ...item });
  const [saving, setSaving] = useState(false);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (type === 'requirement') {
        await api.put(`/projects/${projectId}/requirements/${item.id}`, formData);
      } else if (type === 'actor') {
        await api.put(`/projects/${projectId}/actors/${item.id}`, formData);
      } else if (type === 'module') {
        await api.put(`/projects/${projectId}/modules/${item.id}`, formData);
      } else if (type === 'dbEntity') {
        await api.put(`/projects/${projectId}/db-entities/${item.id}`, formData);
      } else if (type === 'arch') {
        await api.put(`/projects/${projectId}/architecture/${item.id}`, formData);
      }
      refreshData();
      setEditingItem(null);
    } catch (err) {
      alert('Failed to update: ' + (err.response?.data?.message || err.message));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={() => setEditingItem(null)}>
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <div className="flex-between mb-4">
          <h3 style={{ color: '#fff' }}>Edit {type.toUpperCase()}</h3>
          <button className="btn-ghost" onClick={() => setEditingItem(null)}><X size={18} /></button>
        </div>

        <form onSubmit={handleSave}>
          {type === 'requirement' && (
            <>
              <div className="form-group">
                <label>Requirement Text</label>
                <textarea 
                  value={formData.description || ''} 
                  onChange={e => setFormData({ ...formData, description: e.target.value })} 
                  rows="4" 
                  required
                ></textarea>
              </div>
              <div className="form-group">
                <label>Priority</label>
                <select value={formData.priority || 'MEDIUM'} onChange={e => setFormData({ ...formData, priority: e.target.value })}>
                  <option value="HIGH">HIGH</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="LOW">LOW</option>
                </select>
              </div>
            </>
          )}

          {type === 'actor' && (
            <>
              <div className="form-group">
                <label>Actor Name</label>
                <input type="text" value={formData.name || ''} onChange={e => setFormData({ ...formData, name: e.target.value })} required />
              </div>
              <div className="form-group">
                <label>Description</label>
                <textarea value={formData.description || ''} onChange={e => setFormData({ ...formData, description: e.target.value })} rows="3"></textarea>
              </div>
            </>
          )}

          {type === 'module' && (
            <>
              <div className="form-group">
                <label>Module Name</label>
                <input type="text" value={formData.name || ''} onChange={e => setFormData({ ...formData, name: e.target.value })} required />
              </div>
              <div className="form-group">
                <label>Purpose</label>
                <textarea value={formData.purpose || ''} onChange={e => setFormData({ ...formData, purpose: e.target.value })} rows="3"></textarea>
              </div>
            </>
          )}

          {type === 'dbEntity' && (
            <>
              <div className="form-group">
                <label>Entity Name</label>
                <input type="text" value={formData.name || ''} onChange={e => setFormData({ ...formData, name: e.target.value })} required />
              </div>
              <div className="form-group">
                <label>Description</label>
                <textarea value={formData.description || ''} onChange={e => setFormData({ ...formData, description: e.target.value })} rows="3"></textarea>
              </div>
            </>
          )}

          <div className="flex-gap-2 mt-4" style={{ justifyContent: 'flex-end' }}>
            <button type="button" className="btn-secondary" onClick={() => setEditingItem(null)}>Cancel</button>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function AddRequirementModal({ projectId, setIsAddingReq, refreshData }) {
  const [description, setDescription] = useState('');
  const [type, setType] = useState('FUNCTIONAL');
  const [priority, setPriority] = useState('HIGH');
  const [saving, setSaving] = useState(false);

  const handleAdd = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.post(`/projects/${projectId}/requirements`, { 
        description, 
        type, 
        priority, 
        source: 'EXTRACTED', 
        confidenceScore: 1.0 
      });
      refreshData();
      setIsAddingReq(false);
    } catch (err) {
      alert('Failed to add requirement: ' + (err.response?.data?.message || err.message));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={() => setIsAddingReq(false)}>
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <div className="flex-between mb-4">
          <h3 style={{ color: '#fff' }}>Add Custom Requirement</h3>
          <button className="btn-ghost" onClick={() => setIsAddingReq(false)}><X size={18} /></button>
        </div>

        <form onSubmit={handleAdd}>
          <div className="form-group">
            <label>Requirement Description</label>
            <textarea value={description} onChange={e => setDescription(e.target.value)} rows="3" required></textarea>
          </div>
          <div className="form-group">
            <label>Type</label>
            <select value={type} onChange={e => setType(e.target.value)}>
              <option value="FUNCTIONAL">FUNCTIONAL</option>
              <option value="NON_FUNCTIONAL">NON_FUNCTIONAL</option>
            </select>
          </div>
          <div className="form-group">
            <label>Priority</label>
            <select value={priority} onChange={e => setPriority(e.target.value)}>
              <option value="HIGH">HIGH</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="LOW">LOW</option>
            </select>
          </div>

          <div className="flex-gap-2 mt-4" style={{ justifyContent: 'flex-end' }}>
            <button type="button" className="btn-secondary" onClick={() => setIsAddingReq(false)}>Cancel</button>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? 'Adding...' : 'Add Requirement'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
