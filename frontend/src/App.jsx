import React, { useState } from 'react';
import { BrowserRouter as Router, Routes, Route, Link, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Login from './pages/Login';
import Signup from './pages/Signup';
import Dashboard from './pages/Dashboard';
import NewAnalysis from './pages/NewAnalysis';
import ProjectResult from './pages/ProjectResult';
import AiTools from './pages/AiTools';
import SrsGenerator from './pages/SrsGenerator';
import TraceabilityMatrix from './pages/TraceabilityMatrix';
import { 
  ArrowRight, CheckCircle2, Database, Layout, 
  GitMerge, FileText, Cpu, ShieldCheck, Zap, Layers, 
  Sparkles, Code, Play, ChevronRight, Activity, Terminal, 
  ExternalLink, Check, Server, Workflow, Download
} from 'lucide-react';

function Home() {
  const { isAuthenticated } = useAuth();
  const [activeTabPreview, setActiveTabPreview] = useState('diagram');

  return (
    <div className="landing-container">
      {/* Background Gradients & Grids */}
      <div className="bg-grid"></div>
      <div className="bg-aurora-glow"></div>
      <div className="bg-orb-secondary"></div>

      {/* Glass Header */}
      <header className="header">
        <Link to="/" className="logo">
          <div className="logo-icon-wrap">
            <Cpu size={20} color="#818cf8" />
          </div>
          <span>
            ProjectMind<span className="text-gradient">AI</span>
          </span>
        </Link>

        <nav className="nav-links">
          <a href="#how-it-works">Transformation</a>
          <a href="#capabilities">AI Engine</a>
          <a href="#architecture">Architecture Explorer</a>
          <a href="#diagrams">Diagram Studio</a>
          <a href="#domains">Domains</a>
        </nav>

        <div className="header-actions">
          {isAuthenticated ? (
            <Link to="/dashboard" className="btn-primary">
              <span>Open Dashboard</span>
              <ArrowRight size={16} />
            </Link>
          ) : (
            <>
              <Link to="/login" className="btn-ghost">Log in</Link>
              <Link to="/signup" className="btn-primary">
                <span>Start Analyzing</span>
                <ArrowRight size={16} />
              </Link>
            </>
          )}
        </div>
      </header>

      {/* Nexora-Style Hero Section */}
      <main className="hero">
        <div className="hero-pill-badge">
          <span className="hero-pulse-dot"></span>
          <span>Next-Gen SaaS AI Architecture Engine 2.0</span>
          <Sparkles size={14} color="#818cf8" />
        </div>

        <h1>
          Transform Ideas Into<br />
          <span className="text-gradient">Intelligent Software Blueprints.</span>
        </h1>

        <p>
          Analyze any software project, discover its requirements, explore architecture, generate diagrams and create professional documentation — all powered by AI.
        </p>

        <div className="hero-cta">
          <Link to={isAuthenticated ? "/dashboard/new" : "/signup"} className="btn-primary large">
            <span>Start Analyzing</span>
            <ArrowRight size={18} />
          </Link>
          <a href="#how-it-works" className="btn-secondary large">
            <span>Explore Platform</span>
          </a>
        </div>

        <div className="hero-meta-strip">
          <span className="flex-gap-1">
            <CheckCircle2 size={16} color="#10b981" /> 11 Dynamic Diagram Types
          </span>
          <span className="flex-gap-1">
            <CheckCircle2 size={16} color="#10b981" /> 6 Architecture Pattern Explorer
          </span>
          <span className="flex-gap-1">
            <CheckCircle2 size={16} color="#10b981" /> Real-Time Inline Editing
          </span>
          <span className="flex-gap-1">
            <CheckCircle2 size={16} color="#10b981" /> Production PDF Export
          </span>
        </div>
      </main>

      {/* Floating Interactive Blueprint Showcase */}
      <section className="showcase-container">
        {/* Floating Top Left Chip */}
        <div className="floating-chip floating-chip-left">
          <div style={{ width: '8px', height: '8px', borderRadius: '50%', background: '#10b981' }}></div>
          <span className="text-xs" style={{ color: '#fff', fontWeight: 600 }}>28 Requirements Parsed</span>
          <span className="badge badge-success text-xs">HIPAA Verified</span>
        </div>

        {/* Floating Bottom Right Chip */}
        <div className="floating-chip floating-chip-right">
          <Zap size={14} color="#06b6d4" />
          <span className="text-xs" style={{ color: '#fff', fontWeight: 600 }}>Architecture: Microservices (98% Match)</span>
        </div>

        <div className="showcase-frame card-glow">
          <div className="showcase-grid-content">
            {/* Left Column: Blueprint Overview */}
            <div>
              <div className="flex-between mb-3">
                <div className="flex-gap-2">
                  <span className="badge badge-ai">Healthcare & Telehealth Spec</span>
                </div>
                <span className="badge badge-success">COMPLETED</span>
              </div>

              <h3 style={{ color: '#fff', fontSize: '1.45rem', marginBottom: '0.4rem' }}>
                Cloud Telemedicine & EMR Platform
              </h3>
              <p className="text-sm text-secondary mb-4">
                Biometric patient registration, WebRTC encrypted consultations, electronic health records, and automated pharmacy fulfillment.
              </p>

              <div style={{
                display: 'grid',
                gridTemplateColumns: '1fr 1fr',
                gap: '0.85rem',
                background: 'rgba(7, 11, 22, 0.7)',
                padding: '1rem',
                borderRadius: 'var(--radius-md)',
                border: '1px solid var(--border-subtle)',
                marginBottom: '1.5rem'
              }}>
                <div>
                  <span className="text-xs text-muted block">Functional Req.</span>
                  <span className="font-mono text-accent" style={{ fontSize: '1.1rem', fontWeight: 700 }}>21 FRs</span>
                </div>
                <div>
                  <span className="text-xs text-muted block">Non-Functional Req.</span>
                  <span className="font-mono text-cyan-gradient" style={{ fontSize: '1.1rem', fontWeight: 700 }}>7 NFRs</span>
                </div>
                <div>
                  <span className="text-xs text-muted block">System Actors</span>
                  <span className="font-mono" style={{ fontSize: '1.1rem', fontWeight: 700, color: '#fff' }}>6 Actors</span>
                </div>
                <div>
                  <span className="text-xs text-muted block">Database Schema</span>
                  <span className="font-mono" style={{ fontSize: '1.1rem', fontWeight: 700, color: '#fff' }}>6 Entities</span>
                </div>
              </div>

              <div className="flex-gap-2">
                <button 
                  className={`pill-btn ${activeTabPreview === 'diagram' ? 'active' : ''}`}
                  onClick={() => setActiveTabPreview('diagram')}
                >
                  <GitMerge size={14} /> UML Diagram
                </button>
                <button 
                  className={`pill-btn ${activeTabPreview === 'arch' ? 'active' : ''}`}
                  onClick={() => setActiveTabPreview('arch')}
                >
                  <Layers size={14} /> Architecture
                </button>
                <button 
                  className={`pill-btn ${activeTabPreview === 'db' ? 'active' : ''}`}
                  onClick={() => setActiveTabPreview('db')}
                >
                  <Database size={14} /> DB Schema
                </button>
              </div>
            </div>

            {/* Right Column: Dynamic Terminal / Interactive Visualization */}
            <div style={{
              background: '#040711',
              borderRadius: 'var(--radius-lg)',
              border: '1px solid rgba(255, 255, 255, 0.1)',
              padding: '1.5rem',
              display: 'flex',
              flexDirection: 'column',
              minHeight: '340px',
              justifyContent: 'center',
              position: 'relative'
            }}>
              {/* Terminal Titlebar */}
              <div className="flex-between mb-3" style={{ borderBottom: '1px solid rgba(255,255,255,0.06)', paddingBottom: '0.65rem' }}>
                <div className="flex-gap-1">
                  <div style={{ width: '10px', height: '10px', borderRadius: '50%', background: '#ef4444' }}></div>
                  <div style={{ width: '10px', height: '10px', borderRadius: '50%', background: '#f59e0b' }}></div>
                  <div style={{ width: '10px', height: '10px', borderRadius: '50%', background: '#10b981' }}></div>
                </div>
                <span className="font-mono text-xs text-muted">studio.projectmind.ai // blueprint_v2.mermaid</span>
                <span className="badge badge-ai text-xs">Live Preview</span>
              </div>

              {activeTabPreview === 'diagram' && (
                <div>
                  <div style={{
                    fontFamily: 'var(--font-mono)',
                    fontSize: '0.85rem',
                    color: '#c7d2fe',
                    lineHeight: '1.7',
                    background: 'rgba(13, 18, 36, 0.6)',
                    padding: '1rem',
                    borderRadius: 'var(--radius-md)',
                    border: '1px solid var(--border-subtle)'
                  }}>
                    <span style={{ color: '#06b6d4' }}>graph TD;</span><br />
                    &nbsp;&nbsp;Patient["👤 Patient / WebRTC App"] --&gt; Gateway["⚡ API Gateway"];<br />
                    &nbsp;&nbsp;Gateway --&gt; Auth["🔐 OAuth2 & JWT Service"];<br />
                    &nbsp;&nbsp;Gateway --&gt; Consult["🩺 Telehealth Consultation Service"];<br />
                    &nbsp;&nbsp;Consult --&gt; Records[("🗄️ Encrypted EMR Database")];<br />
                    &nbsp;&nbsp;Consult --&gt; RxEngine["💊 Pharmacy Dispatch Queue"];
                  </div>
                  <div className="flex-between mt-3 text-xs text-muted">
                    <span>Syntax: Mermaid.js UML</span>
                    <span style={{ color: '#10b981' }}>✓ Syntactically Valid</span>
                  </div>
                </div>
              )}

              {activeTabPreview === 'arch' && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                  <div style={{ padding: '0.75rem', background: 'rgba(99, 102, 241, 0.1)', border: '1px solid rgba(99, 102, 241, 0.3)', borderRadius: 'var(--radius-md)' }}>
                    <div className="flex-between mb-1">
                      <strong style={{ color: '#fff', fontSize: '0.9rem' }}>Microservices Pattern</strong>
                      <span className="badge badge-success text-xs">Recommended</span>
                    </div>
                    <p className="text-xs text-secondary">Decoupled services for Telehealth, EMR, Billing, and Notifications allowing independent horizontal scaling.</p>
                  </div>
                  <div style={{ padding: '0.75rem', background: 'rgba(255, 255, 255, 0.02)', border: '1px solid var(--border-subtle)', borderRadius: 'var(--radius-md)' }}>
                    <div className="flex-between mb-1">
                      <strong style={{ color: '#fff', fontSize: '0.9rem' }}>Cloud-Native Serverless</strong>
                      <span className="badge badge-info text-xs">Low Idle Cost</span>
                    </div>
                    <p className="text-xs text-secondary">Event-driven lambda functions for asynchronous pharmacy notifications and PDF report generation.</p>
                  </div>
                </div>
              )}

              {activeTabPreview === 'db' && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem', fontFamily: 'var(--font-mono)', fontSize: '0.8rem' }}>
                  <div style={{ background: 'rgba(255,255,255,0.03)', padding: '0.5rem 0.75rem', borderRadius: 'var(--radius-sm)', border: '1px solid var(--border-subtle)' }}>
                    <span style={{ color: '#818cf8', fontWeight: 600 }}>TABLE PATIENT:</span> <span className="text-muted">id (PK), biometric_hash, full_name, email, created_at</span>
                  </div>
                  <div style={{ background: 'rgba(255,255,255,0.03)', padding: '0.5rem 0.75rem', borderRadius: 'var(--radius-sm)', border: '1px solid var(--border-subtle)' }}>
                    <span style={{ color: '#818cf8', fontWeight: 600 }}>TABLE CONSULTATION:</span> <span className="text-muted">id (PK), patient_id (FK), doctor_id (FK), status, room_token</span>
                  </div>
                  <div style={{ background: 'rgba(255,255,255,0.03)', padding: '0.5rem 0.75rem', borderRadius: 'var(--radius-sm)', border: '1px solid var(--border-subtle)' }}>
                    <span style={{ color: '#818cf8', fontWeight: 600 }}>TABLE MEDICAL_RECORD:</span> <span className="text-muted">id (PK), consultation_id (FK), encrypted_notes, aes_iv</span>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      </section>

      {/* Value Process Strip */}
      <div className="value-strip">
        <span><FileText size={15} color="#818cf8" /> Ingest PDF/DOCX</span>
        <ArrowRight size={14} className="arrow" />
        <span><Sparkles size={15} color="#818cf8" /> AI Deconstruction</span>
        <ArrowRight size={14} className="arrow" />
        <span><Layers size={15} color="#818cf8" /> 6 Architecture Patterns</span>
        <ArrowRight size={14} className="arrow" />
        <span><GitMerge size={15} color="#818cf8" /> 11 Mermaid Diagrams</span>
        <ArrowRight size={14} className="arrow" />
        <span><Download size={15} color="#818cf8" /> Executive PDF</span>
      </div>

      {/* Transformation Pipeline: How It Works */}
      <section className="section" id="how-it-works">
        <div className="section-header">
          <span className="badge badge-ai mb-2">Automated Engineering Pipeline</span>
          <h2>From Raw Concept to Complete System Architecture</h2>
          <p>Traditional software documentation takes weeks of manual requirements writing and diagram drawing. ProjectMind AI transforms that into seconds.</p>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))', gap: '1.5rem' }}>
          <div className="card">
            <span className="font-mono text-cyan-gradient" style={{ fontSize: '2rem', fontWeight: 800 }}>01</span>
            <h3 style={{ color: '#fff', margin: '0.75rem 0 0.5rem' }}>Upload or Paste</h3>
            <p className="text-sm text-secondary">Upload unformatted PDF, Word (.docx), or plain text specifications. Apache PDFBox and POI extract clean text automatically.</p>
          </div>

          <div className="card">
            <span className="font-mono text-accent" style={{ fontSize: '2rem', fontWeight: 800 }}>02</span>
            <h3 style={{ color: '#fff', margin: '0.75rem 0 0.5rem' }}>Neural Deconstruction</h3>
            <p className="text-sm text-secondary">Domain-aware AI classifies Functional vs Non-Functional requirements, identifies system actors, and isolates decoupled modules.</p>
          </div>

          <div className="card">
            <span className="font-mono text-cyan-gradient" style={{ fontSize: '2rem', fontWeight: 800 }}>03</span>
            <h3 style={{ color: '#fff', margin: '0.75rem 0 0.5rem' }}>Pattern Trade-Offs</h3>
            <p className="text-sm text-secondary">Compares 6 major architectures (Microservices, Monolith, Serverless, Cloud-Native, Event-Driven, SOA) with complexity and scalability scores.</p>
          </div>

          <div className="card">
            <span className="font-mono text-accent" style={{ fontSize: '2rem', fontWeight: 800 }}>04</span>
            <h3 style={{ color: '#fff', margin: '0.75rem 0 0.5rem' }}>11 Dynamic Diagrams</h3>
            <p className="text-sm text-secondary">Generates interactive Mermaid.js UML, DFD, Sequence, and ER diagrams with simple, detailed, and alternative complexity levels.</p>
          </div>
        </div>
      </section>

      {/* Problem vs Solution Split */}
      <section className="section">
        <div className="split-grid">
          <div className="split-card" style={{ borderColor: 'rgba(239, 68, 68, 0.25)', background: 'linear-gradient(180deg, rgba(239, 68, 68, 0.03) 0%, transparent 100%)' }}>
            <h3 style={{ color: '#f87171', marginBottom: '1.25rem', fontSize: '1.3rem' }}>The Old Way: Manual Documentation</h3>
            <ul>
              <li><span style={{ color: 'var(--error)' }}>✕</span> Hundreds of hours spent manually drafting SRS documents in Word</li>
              <li><span style={{ color: 'var(--error)' }}>✕</span> Incomplete or conflicting functional requirements that slip into production</li>
              <li><span style={{ color: 'var(--error)' }}>✕</span> Days wasted dragging boxes and lines in static drawing tools</li>
              <li><span style={{ color: 'var(--error)' }}>✕</span> Committing to a single architecture without evaluating performance trade-offs</li>
            </ul>
          </div>

          <div className="split-card" style={{ borderColor: 'rgba(16, 185, 129, 0.25)', background: 'linear-gradient(180deg, rgba(16, 185, 129, 0.03) 0%, transparent 100%)' }}>
            <h3 style={{ color: '#34d399', marginBottom: '1.25rem', fontSize: '1.3rem' }}>The ProjectMind Way: Instant Intelligence</h3>
            <ul>
              <li><span style={{ color: 'var(--success)' }}>✓</span> Instant extraction of requirements, actors, and relational databases</li>
              <li><span style={{ color: 'var(--success)' }}>✓</span> Clear categorization of Functional vs Non-Functional requirements</li>
              <li><span style={{ color: 'var(--success)' }}>✓</span> 11 interactive Mermaid UML and flow diagrams with live code editing</li>
              <li><span style={{ color: 'var(--success)' }}>✓</span> 6-pattern architectural comparison with complexity and scalability ratings</li>
            </ul>
          </div>
        </div>
      </section>

      {/* Bento Grid: Core Capabilities */}
      <section className="section" id="capabilities">
        <div className="section-header">
          <span className="badge badge-ai mb-2">Platform Capabilities</span>
          <h2>Engineered for Technical Architects & Engineering Teams</h2>
          <p>Everything you need to turn vague customer requirements into concrete system blueprints.</p>
        </div>

        <div className="bento-grid">
          <div className="bento-item bento-large card-glow">
            <Layout size={32} color="#818cf8" className="mb-3" />
            <h3 style={{ color: '#fff', fontSize: '1.35rem', marginBottom: '0.5rem' }}>Complete Engineering Blueprint</h3>
            <p className="text-secondary mb-4">
              Extract categorized requirements with priorities, mapped actors, decomposed modules, and normalized database schemas with data types in seconds.
            </p>
            <div style={{ display: 'flex', gap: '0.6rem', flexWrap: 'wrap' }}>
              <span className="badge badge-info">Functional Requirements</span>
              <span className="badge badge-info">Non-Functional Specs</span>
              <span className="badge badge-info">System Personas</span>
              <span className="badge badge-info">Database Normalization</span>
            </div>
          </div>

          <div className="bento-item" id="diagrams">
            <GitMerge size={30} color="#818cf8" className="mb-3" />
            <h3 style={{ color: '#fff', fontSize: '1.25rem', marginBottom: '0.5rem' }}>11 Diagram Types</h3>
            <p className="text-secondary text-sm">
              Use Case, Class, Sequence, Activity, DFD Level 0 & 1, ER Diagram, Component, Deployment, System Architecture, and Flowchart.
            </p>
          </div>

          <div className="bento-item" id="architecture">
            <Layers size={30} color="#06b6d4" className="mb-3" />
            <h3 style={{ color: '#fff', fontSize: '1.25rem', marginBottom: '0.5rem' }}>6 Architecture Patterns</h3>
            <p className="text-secondary text-sm">
              Monolithic, Modular Monolith, Microservices, Cloud-Native, Serverless, and Event-Driven with trade-off analysis.
            </p>
          </div>

          <div className="bento-item bento-large">
            <Code size={32} color="#06b6d4" className="mb-3" />
            <h3 style={{ color: '#fff', fontSize: '1.35rem', marginBottom: '0.5rem' }}>Diagram Studio with Live Code Editor</h3>
            <p className="text-secondary mb-4">
              Switch between Simple, Detailed, and Alternative variants. Edit raw Mermaid.js syntax directly with live synchronization, zoom controls, and fullscreen presentation mode.
            </p>
            <div className="flex-gap-2">
              <span className="badge badge-ai">3 Complexity Variants</span>
              <span className="badge badge-ai">Fullscreen Studio</span>
              <span className="badge badge-ai">Instant Regenerate</span>
            </div>
          </div>
        </div>
      </section>

      {/* Multi-Domain Support Section */}
      <section className="section" id="domains">
        <div className="section-header">
          <span className="badge badge-ai mb-2">Domain-Agnostic Intelligence</span>
          <h2>Tested Across Complex Industry Verticals</h2>
          <p>From HIPAA-regulated healthcare to microsecond algorithmic trading, ProjectMind AI understands domain boundaries.</p>
        </div>

        <div className="domain-strip-grid">
          <div className="domain-card">
            <ShieldCheck size={28} color="#10b981" style={{ margin: '0 auto 0.75rem' }} />
            <h4 style={{ color: '#fff', marginBottom: '0.25rem' }}>Healthcare & Telehealth</h4>
            <p className="text-xs text-muted">HIPAA, EMR records, WebRTC, e-prescriptions, AES-256 encryption.</p>
          </div>

          <div className="domain-card">
            <Activity size={28} color="#06b6d4" style={{ margin: '0 auto 0.75rem' }} />
            <h4 style={{ color: '#fff', marginBottom: '0.25rem' }}>FinTech & Arbitrage</h4>
            <p className="text-xs text-muted">Sub-millisecond order books, flash loans, Kafka feeds, circuit breakers.</p>
          </div>

          <div className="domain-card">
            <Workflow size={28} color="#818cf8" style={{ margin: '0 auto 0.75rem' }} />
            <h4 style={{ color: '#fff', marginBottom: '0.25rem' }}>Autonomous Drone IoT</h4>
            <p className="text-xs text-muted">MQTT telemetry streaming, GeoTIFF NDVI spectral analysis, edge gateways.</p>
          </div>

          <div className="domain-card">
            <Server size={28} color="#f59e0b" style={{ margin: '0 auto 0.75rem' }} />
            <h4 style={{ color: '#fff', marginBottom: '0.25rem' }}>E-Commerce & Supply Chain</h4>
            <p className="text-xs text-muted">Warehouse allocation, multi-carrier shipping, inventory sync, Stripe checkout.</p>
          </div>
        </div>
      </section>

      {/* Final Call to Action */}
      <section className="section">
        <div className="final-cta-card">
          <span className="badge badge-ai mb-3">Instant Architecture Workspace</span>
          <h2 style={{ fontSize: '2.5rem', marginBottom: '1rem', color: '#fff' }}>
            Ready to Transform Your Software Specifications?
          </h2>
          <p style={{ maxWidth: '600px', margin: '0 auto 2.25rem', fontSize: '1.05rem', color: '#cbd5e1' }}>
            Join software architects, developers, and product managers generating production blueprints in seconds.
          </p>
          <Link to={isAuthenticated ? "/dashboard/new" : "/signup"} className="btn-primary large">
            <span>Analyze Your Project Free</span>
            <ArrowRight size={18} />
          </Link>
        </div>
      </section>

      {/* Enterprise Footer */}
      <footer className="footer">
        <div className="footer-grid">
          <div>
            <div className="logo mb-3">
              <div className="logo-icon-wrap">
                <Cpu size={18} color="#818cf8" />
              </div>
              <span>ProjectMind<span className="text-gradient">AI</span></span>
            </div>
            <p className="text-xs text-secondary" style={{ maxWidth: '300px', lineHeight: '1.6' }}>
              The Next-Gen SaaS platform for automated software project analysis, architectural pattern comparison, and dynamic Mermaid UML documentation.
            </p>
            <div className="flex-gap-2 mt-4">
              <span className="badge badge-success text-xs">
                <span className="hero-pulse-dot" style={{ width: '6px', height: '6px' }}></span>
                All Systems Operational
              </span>
            </div>
          </div>

          <div className="footer-col">
            <h4>Architecture Engine</h4>
            <ul>
              <li><a href="#how-it-works">Transformation Flow</a></li>
              <li><a href="#architecture">6 Architecture Patterns</a></li>
              <li><a href="#diagrams">11 Diagram Types</a></li>
              <li><a href="#capabilities">Database Modeling</a></li>
            </ul>
          </div>

          <div className="footer-col">
            <h4>Diagram Studio</h4>
            <ul>
              <li><a href="#diagrams">Mermaid.js UML</a></li>
              <li><a href="#diagrams">Sequence & Activity</a></li>
              <li><a href="#diagrams">DFD Level 0 & 1</a></li>
              <li><a href="#diagrams">ER Relational Schema</a></li>
            </ul>
          </div>

          <div className="footer-col">
            <h4>Platform & Security</h4>
            <ul>
              <li><Link to="/login">Sign In</Link></li>
              <li><Link to="/signup">Register Account</Link></li>
              <li><a href="#domains">HIPAA Compliance</a></li>
              <li><a href="#domains">REST API Reference</a></li>
            </ul>
          </div>
        </div>

        <div className="footer-bottom">
          <span>&copy; {new Date().getFullYear()} ProjectMind AI Systems, Inc. All rights reserved.</span>
          <div className="flex-gap-4">
            <a href="#privacy">Privacy Policy</a>
            <a href="#terms">Terms of Service</a>
            <a href="#security">Security</a>
          </div>
        </div>
      </footer>
    </div>
  );
}

const ProtectedRoute = ({ children }) => {
  const { isAuthenticated, loading } = useAuth();
  
  if (loading) {
    return (
      <div className="dashboard-layout flex-center" style={{ minHeight: '100vh', color: '#fff' }}>
        <Sparkles className="spin mb-2" size={32} color="#818cf8" />
        <p>Loading architecture session...</p>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  return children;
};

function App() {
  return (
    <Router>
      <AuthProvider>
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/login" element={<Login />} />
          <Route path="/signup" element={<Signup />} />
          <Route path="/dashboard" element={<ProtectedRoute><Dashboard /></ProtectedRoute>} />
          <Route path="/dashboard/new" element={<ProtectedRoute><NewAnalysis /></ProtectedRoute>} />
          <Route path="/projects/:id" element={<ProtectedRoute><ProjectResult /></ProtectedRoute>} />
          <Route path="/ai-tools" element={<ProtectedRoute><AiTools /></ProtectedRoute>} />
          <Route path="/srs-generator" element={<ProtectedRoute><SrsGenerator /></ProtectedRoute>} />
          <Route path="/traceability" element={<ProtectedRoute><TraceabilityMatrix /></ProtectedRoute>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </Router>
  );
}

export default App;
