import React, { useState, useRef } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import api from '../api/axios';
import { 
  UploadCloud, CheckCircle2, Loader2, FileText, Cpu, 
  LayoutGrid, ArrowRight, Sparkles, AlertCircle, X, ChevronLeft,
  FileCode, Layers, ShieldCheck, Zap, Bot, Activity, Check
} from 'lucide-react';

export default function NewAnalysis() {
  const [step, setStep] = useState(1); // 1: Input Form, 2: AI Pipeline Execution
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [selectedDomain, setSelectedDomain] = useState('AUTO');
  const [customDomain, setCustomDomain] = useState('');
  const [file, setFile] = useState(null);
  const [textInput, setTextInput] = useState('');
  const [inputType, setInputType] = useState('text'); // default to 'text' for easy immediate testing
  const [isDragOver, setIsDragOver] = useState(false);
  const [error, setError] = useState('');
  const [progressSteps, setProgressSteps] = useState([]);
  
  const fileInputRef = useRef(null);
  const navigate = useNavigate();

  // Pre-configured real-world specification templates for instant testing
  const sampleTemplates = [
    {
      id: 'hms',
      label: 'Healthcare & Telemedicine',
      domainBadge: 'HIPAA & Telehealth',
      name: 'Cloud-Native Hospital Management & Telemedicine System',
      description: 'HIPAA-compliant telemedicine platform with real-time video doctor consultations, electronic health records (EHR), automated pharmacy fulfillment, and multi-tenant hospital department management.',
      text: 
`1. Functional Requirements:
   - Patient Registration & Telehealth: Patients must register via biometric or OTP authentication, search doctors by clinical specialty, check calendar availability, and book encrypted WebRTC video consultations.
   - Electronic Medical Records (EMR): Doctors must view clinical history, record real-time vitals, annotate diagnosis logs, and generate digitally signed electronic prescriptions.
   - Hospital Administration & Billing: System administrators must manage hospital ward allocations, ICU bed availability, generate insurance claim invoices, and review HIPAA audit access logs.
   - Automated Pharmacy Dispatch: Prescriptions are automatically dispatched to the affiliated pharmacy fulfillment center for inventory verification and courier tracking.
   - Notification Subsystem: Automated SMS and email notifications must trigger 24 hours and 1 hour before scheduled telemedicine sessions.

2. Non-Functional Requirements:
   - High Security: All patient health information (PHI) at rest must be encrypted with AES-256; in transit with TLS 1.3.
   - High Availability: The platform must achieve 99.95% uptime with multi-region database failover.
   - Low Latency: Doctor availability search queries must return within 250 milliseconds under concurrent loads of 10,000 requests/sec.
   - HIPAA Compliance: All database read and write access on medical records must log immutable audit events.

3. System Actors:
   - Patient, Attending Physician, Hospital Administrator, Pharmacy Dispenser, Insurance Claim Verifier, Audit Officer.

4. Core Modules:
   - Patient Telehealth Portal, Doctor Clinical Console, Billing & Insurance Module, E-Prescription & Pharmacy Dispatcher, Immutable Audit Engine.`
    },
    {
      id: 'smartagri',
      label: 'SmartAgri Drone IoT',
      domainBadge: 'Precision IoT',
      name: 'Autonomous Agricultural Drone Fleet & Soil Telemetry Platform',
      description: 'Precision agriculture SaaS for autonomous drone flight path orchestration, multispectral crop health NDVI indexing, and soil moisture sensor IoT streaming.',
      text:
`1. Functional Requirements:
   - Drone Fleet Mission Planning: Agronomists can design GPS polygonal flight waypoints, schedule automated launch sequences, and calibrate multispectral cameras.
   - Telemetry Ingestion: Edge base stations ingest high-frequency sensor telemetry (altitude, battery voltage, GPS coordinates, wind shear) via MQTT broker.
   - Multispectral Image Stitching: Ingest aerial GeoTIFF images, apply orthomosaic stitching, and compute Normalized Difference Vegetation Index (NDVI) crop stress heatmaps.
   - Precision Irrigation Dispatch: Integrate with automated field sprinkler valves to trigger targeted water and fertilizer spraying when soil moisture drops below threshold.
   - Farmer Alerting: Dispatch push notifications and WhatsApp alerts when crop disease or drought risk is detected.

2. Non-Functional Requirements:
   - Telemetry Throughput: Platform must process up to 50,000 MQTT telemetry messages per second with latency under 50 milliseconds.
   - Resilient Offline Sync: Drone edge controllers must buffer flight telemetry during cellular dropouts and sync automatically upon reconnection.
   - High Durability: Raster imagery and orthomosaics must be stored in geo-redundant S3 buckets with lifecycle tiering.

3. System Actors:
   - Commercial Farmer, Drone Pilot / Operator, Agronomy Specialist, Automated Irrigation Actuator, Edge Gateway.

4. Core Modules:
   - Mission Flight Planner, Real-Time MQTT Telemetry Pipeline, NDVI Spectral Analytics Engine, Smart Irrigation Control, Alert & Report Generator.`
    },
    {
      id: 'fintech',
      label: 'FinTech Arbitrage Engine',
      domainBadge: 'High-Frequency Trading',
      name: 'Ultra-Low Latency Crypto & Foreign Exchange Arbitrage Gateway',
      description: 'High-frequency algorithmic trading engine executing cross-exchange triangular arbitrage, flash loan liquidity routing, and real-time risk hedging.',
      text:
`1. Functional Requirements:
   - Order Book Aggregation: Stream Level-2 and Level-3 order books from Binance, Coinbase, and Kraken via WebSocket feeds into memory cache.
   - Triangular Arbitrage Detection: Bellman-Ford negative-cycle detection engine scanning triangular currency pairs for profitable price spreads.
   - Flash Loan Execution: Assemble automated smart contract flash loan transactions on Ethereum and Arbitrum to execute collateral-free multi-hop arbitrage.
   - Hedging & Slippage Control: Real-time calculation of liquidity depth to guarantee slippage does not exceed 0.05% of net profit.
   - Kill-Switch & Risk Management: Circuit-breaker automatically freezes trade routing if rolling 5-minute drawdown exceeds 1.5%.

2. Non-Functional Requirements:
   - Sub-Millisecond Execution: End-to-end latency from market tick ingestion to order transmission must be less than 850 microseconds.
   - Strict Concurrency & Memory Safety: Thread-safe lockless ring buffers with zero garbage-collection pauses.
   - Zero Data Loss: Dual-write trade audit logs to Apache Kafka and TimescaleDB with microsecond timestamps.

3. System Actors:
   - Quantitative Trader, Risk Management Officer, Exchange WebSocket Feeds, Flash Loan Smart Contract, System Circuit Breaker.

4. Core Modules:
   - High-Speed Market Data Ingestion, Cross-Exchange Spread Analyzer, Flash Loan Smart Contract Router, Risk & Position Guard, Analytics Telemetry.`
    }
  ];

  const loadTemplate = (tmpl) => {
    setName(tmpl.name);
    setDescription(tmpl.description);
    setTextInput(tmpl.text);
    setInputType('text');
    setError('');
  };

  const handleFileChange = (selectedFile) => {
    if (!selectedFile) return;
    
    // Check file extension
    const validExtensions = ['.pdf', '.docx', '.txt'];
    const fileName = selectedFile.name.toLowerCase();
    const isValid = validExtensions.some(ext => fileName.endsWith(ext));
    
    if (!isValid) {
      setError('Invalid file format. Please upload a PDF, DOCX, or TXT specification file.');
      return;
    }
    
    // Check file size (max 25MB)
    if (selectedFile.size > 25 * 1024 * 1024) {
      setError('File size exceeds the 25MB limit. Please upload a smaller document.');
      return;
    }

    setFile(selectedFile);
    setError('');
    
    // Auto-populate project name if empty
    if (!name) {
      const cleanName = selectedFile.name.replace(/\.[^/.]+$/, '').replace(/[-_]/g, ' ');
      setName(cleanName);
    }
  };

  const handleDragOver = (e) => {
    e.preventDefault();
    setIsDragOver(true);
  };

  const handleDragLeave = (e) => {
    e.preventDefault();
    setIsDragOver(false);
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setIsDragOver(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      handleFileChange(e.dataTransfer.files[0]);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    
    if (!name.trim()) {
      setError('Please provide a project name.');
      return;
    }

    if (inputType === 'file' && !file) {
      setError('Please select or drop a PDF, DOCX, or TXT specification document.');
      return;
    }

    if (inputType === 'text' && !textInput.trim()) {
      setError('Please enter or paste your specification requirements.');
      return;
    }

    setError('');
    setStep(2);
    
    // Multi-stage progress visualizer
    setProgressSteps([
      { id: 1, title: 'Document Ingestion & Text Extraction (Apache PDFBox / POI)', status: 'loading' }
    ]);

    try {
      let extractedText = textInput;
      let projectId = null;

      const effectiveDomain = selectedDomain === 'CUSTOM' ? customDomain.trim() : selectedDomain;

      if (inputType === 'file') {
        const formData = new FormData();
        formData.append('file', file);
        formData.append('name', name.trim());
        if (description) formData.append('description', description.trim());
        if (effectiveDomain && effectiveDomain !== 'AUTO') formData.append('domain', effectiveDomain);

        const uploadRes = await api.post('/projects/upload', formData);

        projectId = uploadRes.data.projectId;
        extractedText = uploadRes.data.extractedText;
      } else {
        const blob = new Blob([textInput], { type: 'text/plain' });
        const formData = new FormData();
        formData.append('file', blob, 'specification.txt');
        formData.append('name', name.trim());
        if (description) formData.append('description', description.trim());
        if (effectiveDomain && effectiveDomain !== 'AUTO') formData.append('domain', effectiveDomain);

        const uploadRes = await api.post('/projects/upload', formData);
        projectId = uploadRes.data.projectId;
        extractedText = uploadRes.data.extractedText;
      }

      // Step 1 done, trigger Step 2
      setProgressSteps([
        { id: 1, title: 'Document Ingestion & Text Extraction (Apache PDFBox / POI)', status: 'done' },
        { id: 2, title: 'Deconstructing Functional & Non-Functional Requirements & Personas', status: 'loading' }
      ]);

      await new Promise(r => setTimeout(r, 600));

      // Trigger Step 3
      setProgressSteps([
        { id: 1, title: 'Document Ingestion & Text Extraction (Apache PDFBox / POI)', status: 'done' },
        { id: 2, title: 'Requirements & Actors Parsed', status: 'done' },
        { id: 3, title: 'Synthesizing 6 Architecture Patterns & Relational Schema', status: 'loading' }
      ]);

      // Call Backend AI Analysis
      await api.post(`/projects/${projectId}/analyze`, { extractedText });

      // Trigger Step 4
      setProgressSteps([
        { id: 1, title: 'Document Ingestion & Text Extraction (Apache PDFBox / POI)', status: 'done' },
        { id: 2, title: 'Requirements & Actors Parsed', status: 'done' },
        { id: 3, title: 'Architecture Patterns & Relational Schema Mapped', status: 'done' },
        { id: 4, title: 'Compiling 11 Interactive Mermaid UML Diagrams & Risk Matrix', status: 'done' },
        { id: 5, title: 'Architecture Studio Ready! Redirecting to Workspace...', status: 'done' }
      ]);

      setTimeout(() => {
        navigate(`/projects/${projectId}`);
      }, 700);

    } catch (err) {
      console.error('Analysis error:', err);
      const errMsg = err.response?.data?.error || err.response?.data?.message || err.message || 'Analysis pipeline encountered an unexpected error.';
      setError(errMsg);
      setStep(1);
    }
  };

  return (
    <div className="dashboard-layout">
      {/* Sidebar Navigation */}
      <aside className="sidebar">
        <div>
          <div className="sidebar-logo">
            <Link to="/dashboard" style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', textDecoration: 'none' }}>
              <ChevronLeft size={18} color="var(--text-secondary)" />
              <div className="logo-icon-wrap">
                <Cpu size={18} color="#818cf8" />
              </div>
              <span style={{ fontSize: '1.05rem', fontWeight: 700, color: '#fff' }}>Workspace</span>
            </Link>
          </div>

          <nav className="sidebar-nav">
            <Link to="/dashboard" className="nav-item">
              <LayoutGrid size={18} />
              <span>Blueprints Workspace</span>
            </Link>
            <Link to="/dashboard/new" className="nav-item active">
              <Sparkles size={18} />
              <span>New Analysis</span>
            </Link>
          </nav>
        </div>
      </aside>

      {/* Main Content Area */}
      <main className="dashboard-content">
        <header className="dashboard-header">
          <div>
            <div className="flex-gap-2 mb-2">
              <span className="badge badge-ai" style={{ fontSize: '0.75rem' }}>
                <Bot size={13} /> Automated Architecture Pipeline
              </span>
            </div>
            <h1 style={{ fontSize: '2.1rem' }}>Create New Architecture Analysis</h1>
            <p>Upload a specification document or paste requirements to generate complete system architecture blueprints.</p>
          </div>
        </header>

        {step === 1 ? (
          <div style={{ maxWidth: '920px', margin: '0 auto' }}>
            {/* Quick-Load Sample Template Strip */}
            <div className="card mb-6 card-glow" style={{ background: 'linear-gradient(135deg, rgba(13, 18, 36, 0.9) 0%, rgba(99, 102, 241, 0.1) 100%)' }}>
              <div className="flex-between mb-2">
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
                  <Zap size={18} color="#818cf8" />
                  <span style={{ fontWeight: 700, color: '#fff', fontSize: '1rem' }}>Instant Evaluation Templates</span>
                </div>
                <span className="badge badge-ai" style={{ fontSize: '0.7rem' }}>1-Click Load</span>
              </div>
              <p className="text-sm text-secondary mb-3">
                Select any verified production specification below to automatically populate the title, domain context, and requirements:
              </p>

              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: '0.75rem' }}>
                {sampleTemplates.map(tmpl => (
                  <button
                    key={tmpl.id}
                    type="button"
                    onClick={() => loadTemplate(tmpl)}
                    className="card"
                    style={{
                      padding: '1rem',
                      background: 'rgba(7, 11, 22, 0.7)',
                      borderColor: 'rgba(99, 102, 241, 0.25)',
                      textAlign: 'left',
                      cursor: 'pointer',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: '0.35rem'
                    }}
                  >
                    <div className="flex-between">
                      <span style={{ color: '#fff', fontWeight: 600, fontSize: '0.9rem' }}>{tmpl.label}</span>
                      <ArrowRight size={14} color="#818cf8" />
                    </div>
                    <span className="text-xs text-muted">{tmpl.domainBadge}</span>
                  </button>
                ))}
              </div>
            </div>

            {/* Error Message Alert */}
            {error && (
              <div className="error-message mb-4 flex-between">
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                  <AlertCircle size={16} />
                  <span>{error}</span>
                </div>
                <button type="button" onClick={() => setError('')} style={{ background: 'none', border: 'none', color: 'var(--error)', cursor: 'pointer' }}>
                  <X size={14} />
                </button>
              </div>
            )}

            {/* Main Form */}
            <div className="card">
              <form onSubmit={handleSubmit}>
                <div className="form-group">
                  <label>Project Title *</label>
                  <input 
                    type="text" 
                    value={name} 
                    onChange={e => setName(e.target.value)} 
                    required 
                    placeholder="e.g. Distributed E-Commerce Fulfillment & Inventory Engine"
                    style={{ fontSize: '1rem', padding: '0.85rem 1.15rem' }}
                  />
                </div>

                <div className="form-group">
                  <label>Project Overview & Context (Optional)</label>
                  <textarea 
                    value={description} 
                    onChange={e => setDescription(e.target.value)} 
                    rows="2" 
                    placeholder="Brief background on objectives, target users, or architectural requirements..."
                  ></textarea>
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: selectedDomain === 'CUSTOM' ? '1fr 1fr' : '1fr', gap: '1rem', marginBottom: '1rem' }}>
                  <div className="form-group" style={{ marginBottom: 0 }}>
                    <label>Industry Domain (30+ Supported or Auto-Detect)</label>
                    <select value={selectedDomain} onChange={e => setSelectedDomain(e.target.value)}>
                      <option value="AUTO">Auto-Detect via Semantic AI</option>
                      <option value="Healthcare">Healthcare</option>
                      <option value="Education">Education</option>
                      <option value="E-Commerce">E-Commerce</option>
                      <option value="Banking & Finance">Banking and Finance</option>
                      <option value="Insurance">Insurance</option>
                      <option value="HR & Payroll">HR and Payroll</option>
                      <option value="Logistics">Logistics</option>
                      <option value="Agriculture">Agriculture</option>
                      <option value="Real Estate">Real Estate</option>
                      <option value="Government">Government</option>
                      <option value="Social Networking">Social Networking</option>
                      <option value="Entertainment">Entertainment</option>
                      <option value="Cloud Computing">Cloud Computing</option>
                      <option value="Artificial Intelligence">Artificial Intelligence</option>
                      <option value="Machine Learning">Machine Learning</option>
                      <option value="Cybersecurity">Cybersecurity</option>
                      <option value="SaaS">SaaS</option>
                      <option value="Travel & Hospitality">Travel and Hospitality</option>
                      <option value="Manufacturing">Manufacturing</option>
                      <option value="Retail">Retail</option>
                      <option value="Transportation">Transportation</option>
                      <option value="Food Delivery">Food Delivery</option>
                      <option value="Inventory Management">Inventory Management</option>
                      <option value="Hospital Management">Hospital Management</option>
                      <option value="Library Management">Library Management</option>
                      <option value="Agriculture IoT">Agriculture IoT</option>
                      <option value="Smart City">Smart City</option>
                      <option value="Environmental Monitoring">Environmental Monitoring</option>
                      <option value="Research & Scientific Systems">Research and Scientific Systems</option>
                      <option value="CUSTOM">Custom / Other Domain...</option>
                    </select>
                  </div>
                  {selectedDomain === 'CUSTOM' && (
                    <div className="form-group" style={{ marginBottom: 0 }}>
                      <label>Specify Custom Domain *</label>
                      <input
                        type="text"
                        value={customDomain}
                        onChange={e => setCustomDomain(e.target.value)}
                        placeholder="e.g. Quantum Telemetry, Maritime Fleet..."
                        required
                      />
                    </div>
                  )}
                </div>

                {/* Input Mode Selector */}
                <div style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem' }}>
                  <button 
                    type="button" 
                    className={`btn-secondary ${inputType === 'text' ? 'active' : ''}`}
                    onClick={() => setInputType('text')}
                    style={{ 
                      flex: 1, 
                      borderColor: inputType === 'text' ? 'var(--accent-primary)' : 'var(--border-subtle)',
                      background: inputType === 'text' ? 'rgba(99, 102, 241, 0.16)' : 'var(--bg-glass-card)'
                    }}
                  >
                    <FileText size={18} />
                    <span>Paste Requirement Text</span>
                  </button>

                  <button 
                    type="button" 
                    className={`btn-secondary ${inputType === 'file' ? 'active' : ''}`}
                    onClick={() => setInputType('file')}
                    style={{ 
                      flex: 1, 
                      borderColor: inputType === 'file' ? 'var(--accent-primary)' : 'var(--border-subtle)',
                      background: inputType === 'file' ? 'rgba(99, 102, 241, 0.16)' : 'var(--bg-glass-card)'
                    }}
                  >
                    <UploadCloud size={18} />
                    <span>Upload Specification File</span>
                  </button>
                </div>

                {/* File Dropzone or Text Editor */}
                {inputType === 'file' ? (
                  <div>
                    <div 
                      onDragOver={handleDragOver}
                      onDragLeave={handleDragLeave}
                      onDrop={handleDrop}
                      onClick={() => fileInputRef.current?.click()}
                      style={{
                        border: isDragOver ? '2px dashed var(--accent-primary)' : '2px dashed var(--border-glass)',
                        borderRadius: 'var(--radius-lg)',
                        padding: '3.5rem 2rem',
                        textAlign: 'center',
                        background: isDragOver ? 'rgba(99, 102, 241, 0.1)' : 'rgba(7, 11, 22, 0.6)',
                        cursor: 'pointer',
                        transition: 'var(--transition)'
                      }}
                    >
                      <UploadCloud size={52} color="#818cf8" style={{ margin: '0 auto 1rem' }} />
                      <h3 style={{ fontSize: '1.2rem', marginBottom: '0.4rem', color: '#fff' }}>
                        {isDragOver ? 'Drop file here' : 'Click or Drag & Drop Specification File'}
                      </h3>
                      <p className="text-sm text-secondary mb-3">
                        Accepts PDF (.pdf), Microsoft Word (.docx), or Plain Text (.txt)
                      </p>
                      <span className="badge badge-info mb-2">Max file size: 25MB • Apache PDFBox Ingestion</span>
                      
                      <input 
                        ref={fileInputRef}
                        type="file" 
                        onChange={e => handleFileChange(e.target.files[0])} 
                        accept=".pdf,.docx,.txt"
                        style={{ display: 'none' }}
                      />
                    </div>

                    {file && (
                      <div className="card mt-4 flex-between" style={{ padding: '0.9rem 1.4rem', background: 'rgba(13, 18, 36, 0.8)' }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
                          <FileCode size={24} color="#818cf8" />
                          <div>
                            <p style={{ color: '#fff', fontWeight: 600, fontSize: '0.95rem' }}>{file.name}</p>
                            <p className="text-xs text-muted">{(file.size / 1024).toFixed(1)} KB • Ready for extraction</p>
                          </div>
                        </div>
                        <button 
                          type="button" 
                          onClick={() => setFile(null)} 
                          className="btn-ghost" 
                          style={{ color: 'var(--error)', padding: '4px' }}
                        >
                          <X size={18} />
                        </button>
                      </div>
                    )}
                  </div>
                ) : (
                  <div className="form-group">
                    <label>Software Requirement Specification *</label>
                    <textarea 
                      value={textInput} 
                      onChange={e => setTextInput(e.target.value)} 
                      rows="14" 
                      placeholder="Paste functional requirements, non-functional requirements, system actors, modules, or domain notes here..." 
                      required
                      style={{ fontFamily: 'var(--font-mono)', fontSize: '0.9rem', lineHeight: '1.6' }}
                    ></textarea>
                  </div>
                )}

                <button 
                  type="submit" 
                  className="btn-primary full-width mt-6 large" 
                  style={{ height: '52px', fontSize: '1.05rem', fontWeight: 700 }}
                >
                  <Sparkles size={20} />
                  <span>Execute AI Architecture Analysis</span>
                  <ArrowRight size={18} />
                </button>
              </form>
            </div>
          </div>
        ) : (
          /* Multi-Stage Real-Time Execution Modal/Screen */
          <div className="card card-glow" style={{ maxWidth: '720px', margin: '4rem auto', textAlign: 'center', padding: '4rem 3rem' }}>
            <div style={{
              width: '80px',
              height: '80px',
              borderRadius: '50%',
              background: 'linear-gradient(135deg, rgba(99, 102, 241, 0.2) 0%, rgba(6, 182, 212, 0.1) 100%)',
              border: '1px solid rgba(99, 102, 241, 0.4)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              margin: '0 auto 1.75rem',
              boxShadow: '0 0 30px rgba(99, 102, 241, 0.3)'
            }}>
              <Loader2 size={40} className="spin" color="#818cf8" />
            </div>

            <h2 style={{ fontSize: '1.75rem', marginBottom: '0.5rem', color: '#fff' }}>AI Architecture Engine In Progress</h2>
            <p className="text-secondary mb-6" style={{ maxWidth: '520px', margin: '0 auto 2.25rem' }}>
              Deconstructing requirements, comparing 6 architectural patterns, synthesizing entity schemas, and rendering Mermaid UML diagrams...
            </p>

            <div style={{ display: 'flex', flexDirection: 'column', gap: '0.95rem', textAlign: 'left' }}>
              {progressSteps.map(stepItem => (
                <div 
                  key={stepItem.id} 
                  className="flex-between card" 
                  style={{ 
                    padding: '1rem 1.4rem', 
                    background: stepItem.status === 'done' ? 'rgba(16, 185, 129, 0.06)' : 'rgba(13, 18, 36, 0.8)',
                    borderColor: stepItem.status === 'done' ? 'rgba(16, 185, 129, 0.35)' : 'var(--border-subtle)'
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.85rem' }}>
                    {stepItem.status === 'done' ? (
                      <CheckCircle2 size={20} color="var(--success)" />
                    ) : (
                      <Loader2 size={20} className="spin" color="var(--accent-primary)" />
                    )}
                    <span style={{ fontSize: '0.925rem', color: stepItem.status === 'done' ? '#fff' : 'var(--text-secondary)', fontWeight: stepItem.status === 'done' ? 600 : 400 }}>
                      {stepItem.title}
                    </span>
                  </div>
                  {stepItem.status === 'done' && <span className="badge badge-success">Completed</span>}
                </div>
              ))}
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
