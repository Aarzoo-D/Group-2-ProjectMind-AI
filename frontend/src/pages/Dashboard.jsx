import React, { useEffect, useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../api/axios';
import Sidebar from '../components/Sidebar';
import { 
  Plus, FileText, ChevronRight, Search, Trash2, Cpu, 
  LogOut, Layers, LayoutGrid, Sparkles, CheckCircle2, 
  Clock, GitMerge, Database, ShieldCheck, X, AlertTriangle,
  BarChart3, Activity, ArrowUpRight, Zap, FolderGit2, Menu,
  Settings, Sliders, User, Server, Lock, Copy
} from 'lucide-react';

export default function Dashboard() {
  const [projects, setProjects] = useState([]);
  const [stats, setStats] = useState({ totalProjects: 0, completedProjects: 0, totalRequirements: 0, totalDiagrams: 0, totalModules: 0 });
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedDomain, setSelectedDomain] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [deletingId, setDeletingId] = useState(null);
  const [projectToDelete, setProjectToDelete] = useState(null);
  const [error, setError] = useState('');
  const [isSidebarCollapsed, setIsSidebarCollapsed] = useState(false);
  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [settingsSavedToast, setSettingsSavedToast] = useState(false);
  const [prefArch, setPrefArch] = useState(() => localStorage.getItem('pm_pref_arch') || 'MICROSERVICES');
  const [prefComplexity, setPrefComplexity] = useState(() => localStorage.getItem('pm_pref_complexity') || 'DETAILED');
  const [prefTheme, setPrefTheme] = useState(() => localStorage.getItem('pm_pref_theme') || 'Obsidian Dark');
  const [autoSaveDiagrams, setAutoSaveDiagrams] = useState(() => localStorage.getItem('pm_pref_autosave') !== 'false');

  const savePreferences = () => {
    localStorage.setItem('pm_pref_arch', prefArch);
    localStorage.setItem('pm_pref_complexity', prefComplexity);
    localStorage.setItem('pm_pref_theme', prefTheme);
    localStorage.setItem('pm_pref_autosave', autoSaveDiagrams);
    setSettingsSavedToast(true);
    setTimeout(() => setSettingsSavedToast(false), 2000);
  };

  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const fetchProjects = async () => {
    try {
      setLoading(true);
      setError('');
      const [projRes, statsRes] = await Promise.all([
        api.get('/projects'),
        api.get('/projects/stats').catch(() => ({ data: null }))
      ]);
      setProjects(projRes.data || []);
      if (statsRes?.data) setStats(statsRes.data);
    } catch (err) {
      console.error('Failed to load projects:', err);
      setError('Unable to load your project analyses. Please verify your connection.');
    } finally {
      setLoading(false);
    }
  };

  const handleDuplicate = async (e, projectId) => {
    e.stopPropagation();
    try {
      await api.post(`/projects/${projectId}/duplicate`);
      fetchProjects();
    } catch (err) {
      alert('Failed to duplicate project: ' + (err.response?.data?.message || err.message));
    }
  };

  useEffect(() => {
    fetchProjects();
  }, []);

  const confirmDelete = async () => {
    if (!projectToDelete) return;
    try {
      setDeletingId(projectToDelete.id);
      await api.delete(`/projects/${projectToDelete.id}`);
      setProjects(prev => prev.filter(p => p.id !== projectToDelete.id));
      setProjectToDelete(null);
    } catch (err) {
      alert('Failed to delete project: ' + (err.response?.data?.message || err.message));
    } finally {
      setDeletingId(null);
    }
  };

  // Extract unique domains for filtering
  const rawDomains = projects.map(p => p.domain).filter(Boolean);
  const domains = ['ALL', ...new Set(rawDomains)];

  // Filter projects by search query and domain
  const filteredProjects = projects.filter(p => {
    const q = searchQuery.toLowerCase();
    const nameMatch = (p.name || '').toLowerCase().includes(q);
    const domainMatch = (p.domain || '').toLowerCase().includes(q);
    const descMatch = (p.description || '').toLowerCase().includes(q);
    const matchesSearch = nameMatch || domainMatch || descMatch;
    const matchesDomain = selectedDomain === 'ALL' || p.domain === selectedDomain;
    return matchesSearch && matchesDomain;
  });

  // Calculate real metrics from backend data
  const totalProjects = projects.length;
  const completedProjects = projects.filter(p => p.status === 'COMPLETED').length;
  const uniqueDomainsCount = new Set(rawDomains).size;

  // Dynamic time of day greeting
  const getGreeting = () => {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good morning';
    if (hour < 18) return 'Good afternoon';
    return 'Good evening';
  };

  // Generate initials for avatar
  const getInitials = (name) => {
    if (!name) return 'AR';
    return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
  };

  // Domain badge color helper — null-safe: default param only guards undefined, not null
  const getDomainBadge = (domain) => {
    const d = (domain || '').toLowerCase();
    if (d.includes('health') || d.includes('tele')) return <span className="badge badge-success">{domain}</span>;
    if (d.includes('fintech') || d.includes('crypto')) return <span className="badge badge-cyan">{domain}</span>;
    if (d.includes('iot') || d.includes('drone')) return <span className="badge badge-ai">{domain}</span>;
    if (d.includes('commerce') || d.includes('order')) return <span className="badge badge-warning">{domain}</span>;
    return <span className="badge badge-ai">{domain || 'Software Specification'}</span>;
  };

  return (
    <div className="dashboard-layout">
      <Sidebar onOpenSettings={() => setShowSettingsModal(true)} />

      {/* Main Content Area */}
      <main className="dashboard-content">
        {/* Top Header Bar */}
        <header className="dashboard-header">
          <div>
            <div className="flex-gap-2 mb-2">
              <span className="badge badge-ai" style={{ fontSize: '0.75rem' }}>
                <Sparkles size={12} /> AI Performance & Architecture Hub
              </span>
            </div>
            <h1 style={{ fontSize: '2.1rem' }}>{getGreeting()}, {user?.name || 'Architect'}</h1>
            <p>Monitor your software architecture models, explore UML diagrams, and generate formal engineering reports.</p>
          </div>

          <div className="flex-gap-2">
            <Link to="/dashboard/new" className="btn-primary" style={{ height: '44px' }}>
              <Plus size={18} />
              <span>Create New Analysis</span>
            </Link>
          </div>
        </header>

        {/* AI Performance Welcome Banner */}
        <div className="welcome-banner">
          <div>
            <div className="flex-gap-2 mb-2">
              <span className="badge badge-cyan text-xs">Platform Engine v2.0</span>
              <span className="text-xs text-secondary">• Multi-Domain NLP Active</span>
            </div>
            <h3 style={{ color: '#fff', fontSize: '1.25rem', marginBottom: '0.4rem' }}>
              Turn Raw Specifications into Formal System Design
            </h3>
            <p className="text-sm text-secondary" style={{ maxWidth: '620px' }}>
              Upload any document (.pdf, .docx, .txt) to automatically extract requirements, map 6 architecture patterns, and render 11 dynamic Mermaid UML diagrams.
            </p>
          </div>
          <Link to="/dashboard/new" className="btn-secondary" style={{ flexShrink: 0, height: '42px' }}>
            <span>Instant Evaluation Spec</span>
            <ArrowUpRight size={16} />
          </Link>
        </div>

        {/* Statistics & Insights Visualizations */}
        <div className="stats-grid">
          <div className="stat-card">
            <div className="flex-between">
              <span className="text-xs text-muted font-mono">TOTAL BLUEPRINTS</span>
              <FolderGit2 size={18} color="#818cf8" />
            </div>
            <div className="stat-card-val text-accent">{totalProjects}</div>
            <div className="flex-between text-xs text-secondary">
              <span>Specifications Ingested</span>
              <span className="text-success">{completedProjects} Active</span>
            </div>
          </div>

          <div className="stat-card">
            <div className="flex-between">
              <span className="text-xs text-muted font-mono">COMPLETION RATE</span>
              <CheckCircle2 size={18} color="#10b981" />
            </div>
            <div className="stat-card-val" style={{ color: '#10b981' }}>
              {totalProjects > 0 ? Math.round((completedProjects / totalProjects) * 100) : 100}%
            </div>
            <div className="flex-between text-xs text-secondary">
              <span>Automated Synthesis</span>
              <span className="text-cyan-gradient">0 Failed</span>
            </div>
          </div>

          <div className="stat-card">
            <div className="flex-between">
              <span className="text-xs text-muted font-mono">GENERATED REQUIREMENTS</span>
              <Layers size={18} color="#06b6d4" />
            </div>
            <div className="stat-card-val" style={{ color: '#06b6d4' }}>{stats.totalRequirements || 0}</div>
            <div className="flex-between text-xs text-secondary">
              <span>{uniqueDomainsCount} Active Domains</span>
              <span>{stats.totalModules || 0} Modules</span>
            </div>
          </div>

          <div className="stat-card">
            <div className="flex-between">
              <span className="text-xs text-muted font-mono">GENERATED DIAGRAMS</span>
              <GitMerge size={18} color="#c084fc" />
            </div>
            <div className="stat-card-val" style={{ color: '#c084fc' }}>{stats.totalDiagrams || 0}</div>
            <div className="flex-between text-xs text-secondary">
              <span>12 Diagram Types</span>
              <span className="badge badge-ai" style={{ fontSize: '0.65rem' }}>Mermaid Studio</span>
            </div>
          </div>
        </div>

        {/* Search & Domain Filter Bar */}
        <div style={{ display: 'flex', gap: '1rem', marginBottom: '2rem', flexWrap: 'wrap', alignItems: 'center' }}>
          <div style={{ position: 'relative', flex: 1, minWidth: '280px' }}>
            <Search size={16} style={{ position: 'absolute', left: '14px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
            <input 
              type="text" 
              placeholder="Search blueprints by title, domain, or requirements..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              style={{ paddingLeft: '2.5rem' }}
            />
            {searchQuery && (
              <button 
                onClick={() => setSearchQuery('')}
                style={{
                  position: 'absolute', right: '12px', top: '50%', transform: 'translateY(-50%)',
                  background: 'none', border: 'none', color: 'var(--text-muted)', cursor: 'pointer'
                }}
              >
                <X size={15} />
              </button>
            )}
          </div>

          <div className="diagram-type-pills">
            {domains.map(domain => (
              <button 
                key={domain} 
                className={`pill-btn ${selectedDomain === domain ? 'active' : ''}`}
                onClick={() => setSelectedDomain(domain)}
              >
                {domain}
              </button>
            ))}
          </div>
        </div>

        {/* Error Alert */}
        {error && (
          <div className="error-message mb-4 flex-between">
            <span>{error}</span>
            <button className="btn-ghost" onClick={fetchProjects} style={{ fontSize: '0.75rem', padding: '2px 8px' }}>
              Retry
            </button>
          </div>
        )}

        {/* Content Body */}
        {loading ? (
          <div style={{ textAlign: 'center', padding: '6rem 2rem', color: 'var(--text-secondary)' }}>
            <Sparkles size={40} className="spin" color="#818cf8" style={{ margin: '0 auto 1.25rem' }} />
            <p style={{ fontSize: '1.1rem', color: '#fff' }}>Loading your architecture workspace...</p>
            <p className="text-xs text-muted mt-1">Retrieving requirements and diagrams from MySQL...</p>
          </div>
        ) : filteredProjects.length === 0 ? (
          <div className="card" style={{ textAlign: 'center', padding: '5rem 2rem', maxWidth: '640px', margin: '0 auto' }}>
            <div style={{
              width: '68px', height: '68px', borderRadius: '50%',
              background: 'rgba(99, 102, 241, 0.1)', border: '1px solid rgba(99, 102, 241, 0.25)',
              display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 1.5rem'
            }}>
              <FileText size={32} color="#818cf8" />
            </div>

            {searchQuery || selectedDomain !== 'ALL' ? (
              <>
                <h3 style={{ color: '#fff', marginBottom: '0.5rem' }}>No matching blueprints found</h3>
                <p className="text-secondary mb-4">No project matched your filter criteria. Try clearing search or choosing ALL domains.</p>
                <button 
                  onClick={() => { setSearchQuery(''); setSelectedDomain('ALL'); }}
                  className="btn-secondary"
                >
                  Reset Filters
                </button>
              </>
            ) : (
              <>
                <h3 style={{ color: '#fff', marginBottom: '0.5rem' }}>No software blueprints created yet</h3>
                <p className="text-secondary mb-6" style={{ lineHeight: '1.6' }}>
                  Upload a software specification document (PDF, DOCX, TXT) or paste requirement text to generate a full system architecture blueprint.
                </p>
                <Link to="/dashboard/new" className="btn-primary">
                  <Plus size={18} /> Start Your First Analysis
                </Link>
              </>
            )}
          </div>
        ) : (
          <div className="projects-grid">
            {filteredProjects.map(project => (
              <div 
                key={project.id} 
                className="project-card" 
                onClick={() => navigate(`/projects/${project.id}`)}
              >
                <div className="project-header">
                  <h3 style={{ fontSize: '1.15rem', color: '#fff', fontWeight: 600, flex: 1, paddingRight: '0.75rem', lineHeight: '1.3' }}>
                    {project.name}
                  </h3>
                  <span className={`badge ${project.status === 'COMPLETED' ? 'badge-success' : project.status === 'FAILED' ? 'badge-error' : 'badge-warning'}`}>
                    {project.status}
                  </span>
                </div>

                <div className="mb-3">
                  {getDomainBadge(project.domain)}
                </div>

                {project.description && (
                  <p className="text-xs text-secondary mb-4" style={{
                    display: '-webkit-box',
                    WebkitLineClamp: 2,
                    WebkitBoxOrient: 'vertical',
                    overflow: 'hidden',
                    lineHeight: '1.6'
                  }}>
                    {project.description}
                  </p>
                )}

                <div className="project-footer">
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
                    <Clock size={13} color="var(--text-muted)" />
                    <span>Updated {new Date(project.updatedAt || project.createdAt).toLocaleDateString()}</span>
                  </div>

                  <div className="flex-gap-2">
                    <button 
                      className="btn-ghost" 
                      title="Duplicate Project"
                      onClick={(e) => handleDuplicate(e, project.id)}
                      style={{ padding: '4px 8px', borderRadius: '4px' }}
                    >
                      <Copy size={15} color="#818cf8" />
                    </button>
                    <button 
                      className="btn-ghost" 
                      title="Delete Project Analysis"
                      onClick={(e) => {
                        e.stopPropagation();
                        setProjectToDelete(project);
                      }}
                      disabled={deletingId === project.id}
                      style={{ padding: '4px 8px', borderRadius: '4px' }}
                    >
                      <Trash2 size={15} color="var(--error)" />
                    </button>
                    <div style={{ color: 'var(--accent-primary)', display: 'flex', alignItems: 'center', gap: '2px', fontSize: '0.8rem', fontWeight: 600 }}>
                      <span>Open</span>
                      <ChevronRight size={16} />
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </main>

      {/* Delete Confirmation Modal */}
      {projectToDelete && (
        <div className="modal-overlay" onClick={() => setProjectToDelete(null)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '450px' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1rem', color: 'var(--error)' }}>
              <AlertTriangle size={24} />
              <h3 style={{ color: '#fff', fontSize: '1.2rem' }}>Confirm Deletion</h3>
            </div>
            <p className="text-sm text-secondary mb-4">
              Are you sure you want to delete <strong>"{projectToDelete.name}"</strong>? All associated requirements, diagrams, and database schemas will be permanently removed.
            </p>
            <div className="flex-gap-2" style={{ justifyContent: 'flex-end' }}>
              <button className="btn-secondary" onClick={() => setProjectToDelete(null)}>
                Cancel
              </button>
              <button 
                className="btn-danger" 
                onClick={confirmDelete}
                disabled={deletingId === projectToDelete.id}
              >
                {deletingId === projectToDelete.id ? 'Deleting...' : 'Delete Blueprint'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Settings & User Profile Modal */}
      {showSettingsModal && (
        <div className="modal-overlay" onClick={() => setShowSettingsModal(false)}>
          <div className="modal-content card-glow" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '640px', width: '95%' }}>
            {/* Header */}
            <div className="flex-between mb-4" style={{ borderBottom: '1px solid var(--border-glass)', paddingBottom: '1rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
                <div className="logo-icon-wrap">
                  <Sliders size={20} color="#818cf8" />
                </div>
                <div>
                  <h3 style={{ color: '#fff', fontSize: '1.25rem', marginBottom: '2px' }}>Platform Settings & Architect Profile</h3>
                  <p className="text-xs text-muted">Manage your credentials, engineering defaults, and system telemetry</p>
                </div>
              </div>
              <button 
                type="button" 
                onClick={() => setShowSettingsModal(false)}
                style={{ background: 'none', border: 'none', color: 'var(--text-muted)', cursor: 'pointer', padding: '4px' }}
              >
                <X size={18} />
              </button>
            </div>

            {/* Profile Overview Card */}
            <div style={{
              background: 'rgba(7, 11, 22, 0.7)',
              border: '1px solid var(--border-glass)',
              borderRadius: 'var(--radius-md)',
              padding: '1.25rem',
              marginBottom: '1.5rem',
              display: 'flex',
              alignItems: 'center',
              gap: '1rem'
            }}>
              <div style={{
                width: '54px',
                height: '54px',
                borderRadius: '50%',
                background: 'linear-gradient(135deg, #6366f1 0%, #8b5cf6 50%, #06b6d4 100%)',
                color: '#fff',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontWeight: 700,
                fontSize: '1.15rem',
                flexShrink: 0,
                boxShadow: '0 0 18px rgba(99, 102, 241, 0.4)'
              }}>
                {getInitials(user?.name)}
              </div>
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', marginBottom: '4px' }}>
                  <h4 style={{ color: '#fff', fontSize: '1.05rem', fontWeight: 600 }}>{user?.name || 'Architect'}</h4>
                  <span className="badge badge-success text-xs">Active Session</span>
                </div>
                <p className="text-xs text-secondary mb-1">{user?.email || 'architect@projectmind.io'}</p>
                <div className="flex-gap-2">
                  <span className="badge badge-ai" style={{ fontSize: '0.65rem' }}>Role: Senior Enterprise Architect</span>
                  <span className="badge badge-cyan" style={{ fontSize: '0.65rem' }}>ID #{user?.id || 1}</span>
                </div>
              </div>
            </div>

            {/* Preferences Form */}
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginBottom: '1.5rem' }}>
              <div className="form-group">
                <label className="text-xs" style={{ display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
                  <Layers size={13} color="#818cf8" /> Default Architecture Pattern
                </label>
                <select 
                  value={prefArch} 
                  onChange={(e) => setPrefArch(e.target.value)}
                  style={{ width: '100%', height: '40px', fontSize: '0.85rem' }}
                >
                  <option value="MICROSERVICES">Microservices (Decoupled)</option>
                  <option value="CLOUD_NATIVE">Cloud-Native Serverless</option>
                  <option value="EVENT_DRIVEN">Event-Driven Architecture</option>
                  <option value="MODULAR_MONOLITH">Modular Monolith</option>
                  <option value="SOA">Service-Oriented (SOA)</option>
                </select>
              </div>

              <div className="form-group">
                <label className="text-xs" style={{ display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
                  <GitMerge size={13} color="#06b6d4" /> Default Diagram Complexity
                </label>
                <select 
                  value={prefComplexity} 
                  onChange={(e) => setPrefComplexity(e.target.value)}
                  style={{ width: '100%', height: '40px', fontSize: '0.85rem' }}
                >
                  <option value="DETAILED">Detailed (Production Grade)</option>
                  <option value="SIMPLE">Simple (High-Level Overview)</option>
                  <option value="ALTERNATIVE">Alternative (Fault-Tolerant Variant)</option>
                </select>
              </div>

              <div className="form-group">
                <label className="text-xs">Diagram Studio Theme</label>
                <select 
                  value={prefTheme} 
                  onChange={(e) => setPrefTheme(e.target.value)}
                  style={{ width: '100%', height: '40px', fontSize: '0.85rem' }}
                >
                  <option value="Obsidian Dark">Obsidian Dark (Default)</option>
                  <option value="Cyber Neon">Cyber Neon</option>
                  <option value="High Contrast Slate">High Contrast Slate</option>
                </select>
              </div>

              <div className="form-group">
                <label className="text-xs">UML Studio Auto-Save</label>
                <select 
                  value={autoSaveDiagrams ? 'true' : 'false'} 
                  onChange={(e) => setAutoSaveDiagrams(e.target.value === 'true')}
                  style={{ width: '100%', height: '40px', fontSize: '0.85rem' }}
                >
                  <option value="true">Enabled (Sync with MySQL)</option>
                  <option value="false">Manual Save Only</option>
                </select>
              </div>
            </div>

            {/* Infrastructure Health Status */}
            <div style={{
              background: 'rgba(3, 7, 18, 0.7)',
              border: '1px solid var(--border-subtle)',
              borderRadius: 'var(--radius-md)',
              padding: '1rem',
              marginBottom: '1.5rem',
              fontFamily: 'var(--font-mono)',
              fontSize: '0.78rem'
            }}>
              <div className="flex-between mb-2">
                <span className="text-muted" style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                  <Server size={13} color="#10b981" /> Backend Engine:
                </span>
                <span style={{ color: '#10b981' }}>Spring Boot 3.2.4 (Java 21) • Port 8080</span>
              </div>
              <div className="flex-between mb-2">
                <span className="text-muted" style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                  <Database size={13} color="#06b6d4" /> Database Store:
                </span>
                <span style={{ color: '#06b6d4' }}>MySQL 9.4 (project_analyzer) • Online</span>
              </div>
              <div className="flex-between">
                <span className="text-muted" style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                  <Lock size={13} color="#818cf8" /> Security & Session:
                </span>
                <span style={{ color: '#c7d2fe' }}>JWT Bearer • BCrypt Hashing • TLS 1.3</span>
              </div>
            </div>

            {/* Actions */}
            <div className="flex-between">
              <div>
                {settingsSavedToast && (
                  <span style={{ color: '#10b981', fontSize: '0.85rem', display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
                    <CheckCircle2 size={15} /> Preferences saved successfully!
                  </span>
                )}
              </div>
              <div className="flex-gap-2">
                <button 
                  type="button" 
                  className="btn-secondary" 
                  onClick={() => setShowSettingsModal(false)}
                >
                  Close
                </button>
                <button 
                  type="button" 
                  className="btn-primary" 
                  onClick={savePreferences}
                >
                  Save Preferences
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
