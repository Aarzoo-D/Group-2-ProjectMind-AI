import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axios';
import html2pdf from 'html2pdf.js';
import Sidebar from '../components/Sidebar';
import {
  FileText, Download, Loader2, AlertCircle, Printer, CheckCircle2, FileDown
} from 'lucide-react';

const DOC_TYPES = [
  { id: 'SRS', label: 'Software Requirement Specification (SRS)' },
  { id: 'PROPOSAL', label: 'Project Proposal' },
  { id: 'DESIGN', label: 'Software Design Document (SDD)' },
  { id: 'SYNOPSIS', label: 'Project Synopsis' },
  { id: 'TECHNICAL', label: 'Technical Documentation' },
  { id: 'REPORT', label: 'Comprehensive Project Report' },
  { id: 'TEST', label: 'Test Documentation & QA Plan' },
  { id: 'USER_MANUAL', label: 'User Manual' },
  { id: 'API', label: 'API Documentation' }
];

export default function SrsGenerator() {
  const [projects, setProjects] = useState([]);
  const [selectedProjectId, setSelectedProjectId] = useState('');
  const [docType, setDocType] = useState('SRS');
  const [fullData, setFullData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [downloadingDocx, setDownloadingDocx] = useState(false);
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
    const loadFull = async () => {
      try {
        setLoading(true);
        setError('');
        const res = await api.get(`/projects/${selectedProjectId}/full`);
        setFullData(res.data);
      } catch (err) {
        setError('Failed to load project specification data.');
      } finally {
        setLoading(false);
      }
    };
    loadFull();
  }, [selectedProjectId]);

  const handleExportPdf = () => {
    const el = document.getElementById('srs-preview-document');
    if (!el || !fullData) return;
    const safeName = (fullData.project?.name || 'Document').replace(/\s+/g, '_');
    html2pdf().set({
      margin: 0.5,
      filename: `${safeName}_${docType}.pdf`,
      image: { type: 'jpeg', quality: 0.98 },
      html2canvas: { scale: 2, useCORS: true },
      jsPDF: { unit: 'in', format: 'letter', orientation: 'portrait' }
    }).from(el).save();
  };

  const handleExportDocx = async () => {
    if (!selectedProjectId || !fullData) return;
    setDownloadingDocx(true);
    try {
      const res = await api.get(`/projects/${selectedProjectId}/export/docx?docType=${docType}`, {
        responseType: 'blob'
      });
      const url = URL.createObjectURL(new Blob([res.data]));
      const a = document.createElement('a');
      a.href = url;
      const safeName = (fullData.project?.name || 'Document').replace(/\s+/g, '_');
      a.download = `${safeName}_${docType}.docx`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
    } catch (err) {
      alert('Failed to generate DOCX: ' + (err.response?.data?.message || err.message));
    } finally {
      setDownloadingDocx(false);
    }
  };

  const parseJsonArr = (str) => {
    if (!str) return [];
    try {
      const parsed = JSON.parse(str);
      return Array.isArray(parsed) ? parsed : [String(parsed)];
    } catch {
      return [str];
    }
  };

  const project = fullData?.project;
  const analysis = fullData?.analysis;
  const reqs = analysis?.requirements || [];
  const functionalReqs = reqs.filter(r => r.type === 'FUNCTIONAL');
  const nonFunctionalReqs = reqs.filter(r => r.type === 'NON_FUNCTIONAL');
  const actors = analysis?.actors || [];
  const modules = analysis?.modules || [];
  const dbEntities = analysis?.dbEntities || [];
  const archs = analysis?.architectureOptions || [];
  const insights = analysis?.insights;

  return (
    <div className="dashboard-layout">
      <Sidebar />
      <main className="dashboard-content">
        <header className="dashboard-header">
          <div>
            <div className="flex-gap-2 mb-2">
              <span className="badge badge-ai"><FileText size={12} /> 9 Engineering Document Types</span>
            </div>
            <h1 style={{ fontSize: '2rem' }}>SRS & Document Generator</h1>
            <p>Generate formatted Software Requirement Specifications, Design Documents, Proposals, and Manuals with PDF & DOCX export.</p>
          </div>
          {fullData && (
            <div className="flex-gap-2">
              <button className="btn-secondary" onClick={handleExportDocx} disabled={downloadingDocx}>
                {downloadingDocx ? <Loader2 size={16} className="spin" /> : <FileDown size={16} />}
                <span>Export DOCX</span>
              </button>
              <button className="btn-primary" onClick={handleExportPdf}>
                <Download size={16} />
                <span>Export PDF</span>
              </button>
            </div>
          )}
        </header>

        {error && <div className="error-message mb-4">{error}</div>}

        {loading && !fullData ? (
          <div style={{ textAlign: 'center', padding: '4rem' }}>
            <Loader2 size={36} className="spin" color="#818cf8" style={{ margin: '0 auto 1rem' }} />
            <p className="text-secondary">Loading document studio...</p>
          </div>
        ) : projects.length === 0 ? (
          <div className="card" style={{ textAlign: 'center', padding: '4rem 2rem' }}>
            <AlertCircle size={40} color="#818cf8" style={{ margin: '0 auto 1rem' }} />
            <h3 style={{ color: '#fff', marginBottom: '0.5rem' }}>No Analyzed Projects Found</h3>
            <p className="text-secondary mb-4">Analyze a project first to generate formal SRS and engineering documents.</p>
            <Link to="/dashboard/new" className="btn-primary">Create New Analysis</Link>
          </div>
        ) : (
          <>
            <div className="card mb-6" style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'end' }}>
              <div style={{ flex: 1, minWidth: '240px' }}>
                <label className="text-xs text-muted block mb-1">Project Blueprint</label>
                <select value={selectedProjectId} onChange={(e) => setSelectedProjectId(e.target.value)}>
                  {projects.map(p => (
                    <option key={p.id} value={p.id}>{p.name}</option>
                  ))}
                </select>
              </div>
              <div style={{ flex: 1, minWidth: '260px' }}>
                <label className="text-xs text-muted block mb-1">Document Type</label>
                <select value={docType} onChange={(e) => setDocType(e.target.value)}>
                  {DOC_TYPES.map(d => (
                    <option key={d.id} value={d.id}>{d.label}</option>
                  ))}
                </select>
              </div>
            </div>

            {project && analysis && (
              <div
                id="srs-preview-document"
                style={{
                  background: '#ffffff',
                  color: '#0f172a',
                  borderRadius: 'var(--radius-lg)',
                  padding: '3rem',
                  maxWidth: '960px',
                  margin: '0 auto',
                  lineHeight: 1.7
                }}
              >
                <div style={{ borderBottom: '2px solid #4f46e5', paddingBottom: '1.5rem', marginBottom: '2rem' }}>
                  <div style={{ fontSize: '0.85rem', color: '#4f46e5', fontWeight: 700, textTransform: 'uppercase' }}>
                    {DOC_TYPES.find(d => d.id === docType)?.label}
                  </div>
                  <h1 style={{ fontSize: '2rem', color: '#0f172a', margin: '0.4rem 0' }}>{project.name}</h1>
                  <div style={{ fontSize: '0.9rem', color: '#475569' }}>
                    Domain: <strong>{project.domain || 'General Software'}</strong> | Status: <strong>{project.status}</strong> | Generated: {new Date().toLocaleDateString()}
                  </div>
                </div>

                <h2 style={{ fontSize: '1.2rem', color: '#1e293b', borderBottom: '1px solid #e2e8f0', paddingBottom: '0.35rem' }}>Table of Contents</h2>
                <ol style={{ color: '#334155', fontSize: '0.92rem', marginBottom: '2rem' }}>
                  <li>Introduction, Purpose & Scope</li>
                  <li>Overall Description & User Classes (Actors)</li>
                  <li>Functional Requirements ({functionalReqs.length})</li>
                  <li>Non-Functional Requirements ({nonFunctionalReqs.length})</li>
                  <li>System Modules & Features ({modules.length})</li>
                  <li>Database Requirements & Schema ({dbEntities.length})</li>
                  <li>Architecture & External Interfaces ({archs.length})</li>
                  <li>Risks, Constraints & Assumptions</li>
                </ol>

                <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>1. Introduction, Purpose & Scope</h2>
                <p style={{ color: '#334155' }}>
                  <strong>Project Purpose:</strong> {project.description || `This document explains how ${project.name} works in simple, clear English so developers, students, and stakeholders can understand every feature.`}
                </p>
                <p style={{ color: '#334155' }}>
                  <strong>Project Scope:</strong> Covers {functionalReqs.length} functional requirements, {nonFunctionalReqs.length} quality rules, {actors.length} user roles, {modules.length} modules, and {dbEntities.length} database tables for the <strong>{project.domain || 'Software'}</strong> domain.
                </p>

                <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>2. User Classes & System Actors</h2>
                <ul>
                  {actors.map((a, idx) => (
                    <li key={idx}><strong>{a.name}:</strong> {a.description}</li>
                  ))}
                </ul>

                <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>3. Functional Requirements</h2>
                <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.88rem', marginBottom: '1.5rem' }}>
                  <thead>
                    <tr style={{ background: '#f1f5f9', textAlign: 'left' }}>
                      <th style={{ padding: '8px', border: '1px solid #cbd5e1' }}>ID</th>
                      <th style={{ padding: '8px', border: '1px solid #cbd5e1' }}>Description</th>
                      <th style={{ padding: '8px', border: '1px solid #cbd5e1' }}>Module</th>
                      <th style={{ padding: '8px', border: '1px solid #cbd5e1' }}>Priority</th>
                      <th style={{ padding: '8px', border: '1px solid #cbd5e1' }}>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {functionalReqs.map((r, i) => (
                      <tr key={r.id || i}>
                        <td style={{ padding: '8px', border: '1px solid #cbd5e1', fontWeight: 600 }}>FR-{i + 1}</td>
                        <td style={{ padding: '8px', border: '1px solid #cbd5e1' }}>{r.description}</td>
                        <td style={{ padding: '8px', border: '1px solid #cbd5e1' }}>{r.relatedModule || 'Core'}</td>
                        <td style={{ padding: '8px', border: '1px solid #cbd5e1' }}>{r.priority || 'MEDIUM'}</td>
                        <td style={{ padding: '8px', border: '1px solid #cbd5e1' }}>{r.status || 'DRAFT'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>

                <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>4. Non-Functional Requirements</h2>
                <ul>
                  {nonFunctionalReqs.map((r, i) => (
                    <li key={r.id || i}><strong>[NFR-{i + 1} | {r.category || 'QUALITY'}]:</strong> {r.description}</li>
                  ))}
                </ul>

                <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>5. System Modules</h2>
                <ul>
                  {modules.map((m, i) => (
                    <li key={m.id || i}><strong>{m.name}:</strong> {m.purpose}</li>
                  ))}
                </ul>

                <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>6. Database Requirements</h2>
                <ul>
                  {dbEntities.map((e, i) => (
                    <li key={e.id || i}><strong>{e.name}:</strong> {e.description} ({parseJsonArr(e.attributesJson).join(', ')})</li>
                  ))}
                </ul>

                <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>7. Architecture & Technology Recommendations</h2>
                <ul>
                  {archs.map((a, i) => (
                    <li key={a.id || i}><strong>{a.type}</strong> (Complexity: {a.complexity}, Scalability: {a.scalability}) — {a.description}</li>
                  ))}
                </ul>

                {insights && (
                  <>
                    <h2 style={{ fontSize: '1.25rem', color: '#1e293b', marginTop: '1.5rem' }}>8. Risks, Tech Stack & Effort Estimation</h2>
                    <p><strong>Recommended Stack:</strong> {parseJsonArr(insights.techStackJson).join(', ')}</p>
                    <p><strong>Identified Risks:</strong> {parseJsonArr(insights.risksJson).join(' | ')}</p>
                    <p><strong>Estimated Effort:</strong> {insights.effortEstimationJson || 'N/A'}</p>
                  </>
                )}
              </div>
            )}
          </>
        )}
      </main>
    </div>
  );
}

