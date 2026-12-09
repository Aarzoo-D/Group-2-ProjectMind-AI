import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import {
  Cpu, LayoutGrid, Plus, Wrench, FileText, GitBranch,
  LogOut, Menu, Settings
} from 'lucide-react';

export default function Sidebar({ onOpenSettings }) {
  const [collapsed, setCollapsed] = useState(false);
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const isActive = (path) => location.pathname === path;

  const getInitials = (name) => {
    if (!name) return 'AR';
    return name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
  };

  return (
    <aside className={`sidebar ${collapsed ? 'collapsed' : ''}`}>
      <div>
        <div className="sidebar-logo">
          <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', textDecoration: 'none', overflow: 'hidden' }}>
            <div className="logo-icon-wrap" style={{ flexShrink: 0 }}>
              <Cpu size={18} color="#818cf8" />
            </div>
            {!collapsed && (
              <span style={{ fontSize: '1.15rem', fontWeight: 700, color: '#fff', whiteSpace: 'nowrap' }}>
                ProjectMind<span className="text-gradient">AI</span>
              </span>
            )}
          </Link>
          <button
            className="btn-ghost"
            onClick={() => setCollapsed(!collapsed)}
            style={{ padding: '6px', color: 'var(--text-muted)' }}
            title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          >
            <Menu size={16} />
          </button>
        </div>

        <nav className="sidebar-nav">
          <Link to="/dashboard" className={`nav-item ${isActive('/dashboard') ? 'active' : ''}`}>
            <LayoutGrid size={18} style={{ flexShrink: 0 }} />
            {!collapsed && <span>Dashboard & Projects</span>}
          </Link>
          <Link to="/dashboard/new" className={`nav-item ${isActive('/dashboard/new') ? 'active' : ''}`}>
            <Plus size={18} style={{ flexShrink: 0 }} />
            {!collapsed && <span>AI Analyzer</span>}
          </Link>
          <Link to="/ai-tools" className={`nav-item ${isActive('/ai-tools') ? 'active' : ''}`}>
            <Wrench size={18} style={{ flexShrink: 0 }} />
            {!collapsed && <span>AI Tools (15)</span>}
          </Link>
          <Link to="/srs-generator" className={`nav-item ${isActive('/srs-generator') ? 'active' : ''}`}>
            <FileText size={18} style={{ flexShrink: 0 }} />
            {!collapsed && <span>SRS & Doc Studio</span>}
          </Link>
          <Link to="/traceability" className={`nav-item ${isActive('/traceability') ? 'active' : ''}`}>
            <GitBranch size={18} style={{ flexShrink: 0 }} />
            {!collapsed && <span>Traceability & Reports</span>}
          </Link>
          {onOpenSettings && (
            <button
              type="button"
              className="nav-item"
              onClick={onOpenSettings}
              style={{ background: 'none', border: 'none', width: '100%', textAlign: 'left', cursor: 'pointer' }}
            >
              <Settings size={18} style={{ flexShrink: 0 }} />
              {!collapsed && <span>Settings & Profile</span>}
            </button>
          )}
        </nav>
      </div>

      <div className="sidebar-footer">
        <div
          onClick={onOpenSettings || (() => navigate('/dashboard'))}
          style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', overflow: 'hidden', cursor: 'pointer' }}
          title="Profile & Settings"
        >
          <div style={{
            width: '38px', height: '38px', borderRadius: '50%',
            background: 'linear-gradient(135deg, #6366f1 0%, #8b5cf6 50%, #06b6d4 100%)',
            color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center',
            fontWeight: 700, fontSize: '0.85rem', flexShrink: 0
          }}>
            {getInitials(user?.name)}
          </div>
          {!collapsed && (
            <div style={{ display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
              <span style={{ fontSize: '0.875rem', fontWeight: 600, color: '#fff', whiteSpace: 'nowrap', textOverflow: 'ellipsis', overflow: 'hidden' }}>
                {user?.name || 'Architect'}
              </span>
              <span className="text-xs text-muted" style={{ whiteSpace: 'nowrap', textOverflow: 'ellipsis', overflow: 'hidden' }}>
                {user?.email || ''}
              </span>
            </div>
          )}
        </div>

        {!collapsed && (
          <button
            onClick={() => { logout(); navigate('/login'); }}
            className="btn-ghost full-width"
            style={{ justifyContent: 'flex-start', color: 'var(--error)', padding: '0.5rem 0.6rem' }}
          >
            <LogOut size={16} />
            <span>Sign Out</span>
          </button>
        )}
      </div>
    </aside>
  );
}

