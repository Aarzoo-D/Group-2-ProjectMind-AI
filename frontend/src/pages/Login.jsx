import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Cpu, ArrowRight, Eye, EyeOff, Loader2, AlertCircle, CheckCircle2, ShieldCheck, Sparkles, X } from 'lucide-react';

export default function Login() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [rememberMe, setRememberMe] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [infoMessage, setInfoMessage] = useState('');
  
  const { login, loading } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  useEffect(() => {
    // Check for session expired redirect
    const params = new URLSearchParams(location.search);
    if (params.get('expired') === 'true') {
      setInfoMessage('Your session has expired. Please log in again to continue.');
    }

    // Check for remembered email
    const savedEmail = localStorage.getItem('pm_remembered_email');
    if (savedEmail) {
      setEmail(savedEmail);
      setRememberMe(true);
    }
  }, [location]);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setInfoMessage('');

    const trimmedEmail = email.trim();
    if (!trimmedEmail || !password) {
      setError('Please provide both email and password.');
      return;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(trimmedEmail)) {
      setError('Invalid email format. Please enter a valid email address.');
      return;
    }

    try {
      await login(trimmedEmail, password);
      
      if (rememberMe) {
        localStorage.setItem('pm_remembered_email', trimmedEmail);
      } else {
        localStorage.removeItem('pm_remembered_email');
      }

      navigate('/dashboard');
    } catch (err) {
      if (!err.response) {
        setError('Network/server error: Unable to connect to authentication server. Please check that the backend is running.');
      } else {
        const msg = err.response?.data?.message || 'Invalid email or password. Please verify your credentials.';
        setError(msg);
      }
    }
  };

  const handleQuickFill = (demoEmail, demoPass) => {
    setEmail(demoEmail);
    setPassword(demoPass);
    setError('');
  };

  return (
    <div className="auth-container">
      <div className="bg-grid"></div>
      <div className="bg-aurora-glow"></div>
      
      <div className="auth-card card-glow">
        {/* Logo */}
        <div style={{ display: 'flex', justifyContent: 'center', marginBottom: '1.75rem' }}>
          <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', textDecoration: 'none' }}>
            <div className="logo-icon-wrap">
              <Cpu size={22} color="#818cf8" />
            </div>
            <span style={{ fontSize: '1.35rem', fontWeight: 800, color: '#fff', letterSpacing: '-0.02em' }}>
              ProjectMind<span className="text-gradient">AI</span>
            </span>
          </Link>
        </div>

        <h2 style={{ textAlign: 'center', marginBottom: '0.4rem', fontSize: '1.75rem', color: '#fff' }}>Welcome back</h2>
        <p className="text-center text-secondary mb-6 text-sm" style={{ textAlign: 'center' }}>
          Log in to your software architecture workspace
        </p>

        {/* Info Banner */}
        {infoMessage && (
          <div style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            padding: '0.85rem 1rem',
            background: 'var(--info-bg)',
            border: '1px solid rgba(6, 182, 212, 0.35)',
            borderRadius: 'var(--radius-md)',
            color: '#38bdf8',
            fontSize: '0.85rem',
            marginBottom: '1.25rem'
          }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <ShieldCheck size={16} />
              <span>{infoMessage}</span>
            </div>
            <button 
              type="button" 
              onClick={() => setInfoMessage('')} 
              style={{ background: 'none', border: 'none', color: '#38bdf8', cursor: 'pointer', padding: 0 }}
            >
              <X size={14} />
            </button>
          </div>
        )}

        {/* Error Alert */}
        {error && (
          <div style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            padding: '0.85rem 1rem',
            background: 'var(--error-bg)',
            border: '1px solid rgba(239, 68, 68, 0.35)',
            borderRadius: 'var(--radius-md)',
            color: 'var(--error)',
            fontSize: '0.85rem',
            marginBottom: '1.25rem'
          }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <AlertCircle size={16} style={{ flexShrink: 0 }} />
              <span>{error}</span>
            </div>
            <button 
              type="button" 
              onClick={() => setError('')} 
              style={{ background: 'none', border: 'none', color: 'var(--error)', cursor: 'pointer', padding: 0 }}
            >
              <X size={14} />
            </button>
          </div>
        )}

        <form onSubmit={handleLogin} noValidate>
          <div className="form-group">
            <label>Work Email</label>
            <input 
              type="email" 
              placeholder="architect@company.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required 
              autoFocus
            />
          </div>

          <div className="form-group" style={{ position: 'relative' }}>
            <div className="flex-between">
              <label>Password</label>
            </div>
            <div style={{ position: 'relative' }}>
              <input 
                type={showPassword ? 'text' : 'password'} 
                placeholder="Enter your password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required 
                style={{ paddingRight: '2.5rem' }}
              />
              <button 
                type="button" 
                onClick={() => setShowPassword(!showPassword)}
                style={{
                  position: 'absolute',
                  right: '12px',
                  top: '50%',
                  transform: 'translateY(-50%)',
                  background: 'none',
                  border: 'none',
                  color: 'var(--text-muted)',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  padding: '4px'
                }}
                tabIndex="-1"
                aria-label={showPassword ? 'Hide password' : 'Show password'}
              >
                {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
              </button>
            </div>
          </div>

          <div className="flex-between" style={{ marginBottom: '1.5rem', fontSize: '0.85rem' }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', cursor: 'pointer', userSelect: 'none', color: 'var(--text-secondary)' }}>
              <input 
                type="checkbox" 
                checked={rememberMe} 
                onChange={(e) => setRememberMe(e.target.checked)}
                style={{ width: '16px', height: '16px', accentColor: 'var(--accent-primary)', cursor: 'pointer' }}
              />
              Remember my email
            </label>
          </div>

          <button 
            type="submit" 
            className="btn-primary full-width" 
            disabled={loading}
            style={{ height: '46px', fontSize: '0.975rem', fontWeight: 600 }}
          >
            {loading ? (
              <>
                <Loader2 className="spin" size={18} />
                <span>Authenticating...</span>
              </>
            ) : (
              <>
                <span>Sign In to Architecture Studio</span>
                <ArrowRight size={16} />
              </>
            )}
          </button>
        </form>

        {/* Quick-fill for Demo / Evaluator */}
        <div style={{
          marginTop: '1.75rem',
          padding: '1rem',
          background: 'rgba(7, 11, 22, 0.7)',
          border: '1px dashed var(--border-glass)',
          borderRadius: 'var(--radius-md)',
          textAlign: 'center'
        }}>
          <p className="text-xs text-muted mb-2" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '0.35rem' }}>
            <Sparkles size={13} color="#818cf8" /> Evaluator 1-Click Credentials
          </p>
          <div style={{ display: 'flex', gap: '0.5rem', justifyContent: 'center', flexWrap: 'wrap' }}>
            <button 
              type="button" 
              onClick={() => handleQuickFill('demo@projectmind.ai', 'Password123!')}
              className="pill-btn"
              style={{ fontSize: '0.75rem', padding: '0.35rem 0.75rem' }}
            >
              Demo: demo@projectmind.ai
            </button>
            <button 
              type="button" 
              onClick={() => { setEmail('aarzoodadhore230942@acropolis.in'); setError(''); }}
              className="pill-btn"
              style={{ fontSize: '0.75rem', padding: '0.35rem 0.75rem' }}
            >
              Fill: aarzoodadhore230942@acropolis.in
            </button>
          </div>
        </div>

        <p className="text-xs text-secondary mt-6" style={{ textAlign: 'center' }}>
          Don't have an account yet?{' '}
          <Link to="/signup" style={{ color: 'var(--accent-primary)', fontWeight: 600 }}>Create account</Link>
        </p>
      </div>
    </div>
  );
}
