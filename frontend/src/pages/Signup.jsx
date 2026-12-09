import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Cpu, ArrowRight, Eye, EyeOff, Loader2, AlertCircle, CheckCircle2, ShieldCheck, X } from 'lucide-react';

export default function Signup() {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [agreedToTerms, setAgreedToTerms] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  
  const { register, loading } = useAuth();
  const navigate = useNavigate();

  // Password strength calculation
  const getPasswordStrength = (pass) => {
    if (!pass) return { score: 0, label: '', color: 'transparent' };
    let score = 0;
    if (pass.length >= 8) score += 1;
    if (/[A-Z]/.test(pass) && /[a-z]/.test(pass)) score += 1;
    if (/[0-9]/.test(pass)) score += 1;
    if (/[^A-Za-z0-9]/.test(pass)) score += 1;

    switch (score) {
      case 1: return { score: 25, label: 'Weak', color: '#ef4444' };
      case 2: return { score: 50, label: 'Fair', color: '#f59e0b' };
      case 3: return { score: 75, label: 'Good', color: '#3b82f6' };
      case 4: return { score: 100, label: 'Strong', color: '#10b981' };
      default: return { score: 15, label: 'Too short', color: '#ef4444' };
    }
  };

  const strength = getPasswordStrength(password);
  const passwordsMatch = password && confirmPassword ? password === confirmPassword : true;

  const handleSignup = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    const trimmedName = name.trim();
    const trimmedEmail = email.trim();

    if (!trimmedName || !trimmedEmail || !password) {
      setError('Please fill out all required fields.');
      return;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(trimmedEmail)) {
      setError('Invalid email format. Please enter a valid email address.');
      return;
    }

    if (password.length < 6) {
      setError('Password does not meet requirements. Password must be at least 6 characters long.');
      return;
    }

    if (password !== confirmPassword) {
      setError('Passwords do not match. Please verify both fields.');
      return;
    }

    if (!agreedToTerms) {
      setError('Please agree to the Terms of Service to create an account.');
      return;
    }

    try {
      await register(trimmedName, trimmedEmail, password);
      setSuccess('User registered successfully! Redirecting to login...');
      setTimeout(() => {
        navigate('/login');
      }, 1400);
    } catch (err) {
      if (!err.response) {
        setError('Network/server error: Unable to connect to the registration server. Please verify your connection.');
      } else if (err.response.status === 409) {
        setError('Email already registered. Please proceed to the login page.');
      } else {
        const msg = err.response?.data?.message || 'Registration failed. Email may already be in use.';
        setError(msg);
      }
    }
  };

  return (
    <div className="auth-container">
      <div className="bg-grid"></div>
      <div className="bg-aurora-glow"></div>
      
      <div className="auth-card card-glow" style={{ maxWidth: '480px' }}>
        {/* Logo */}
        <div style={{ display: 'flex', justifyContent: 'center', marginBottom: '1.5rem' }}>
          <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', textDecoration: 'none' }}>
            <div className="logo-icon-wrap">
              <Cpu size={22} color="#818cf8" />
            </div>
            <span style={{ fontSize: '1.35rem', fontWeight: 800, color: '#fff', letterSpacing: '-0.02em' }}>
              ProjectMind<span className="text-gradient">AI</span>
            </span>
          </Link>
        </div>

        <h2 style={{ textAlign: 'center', marginBottom: '0.4rem', fontSize: '1.75rem', color: '#fff' }}>Create your account</h2>
        <p className="text-center text-secondary mb-6 text-sm" style={{ textAlign: 'center' }}>
          Start generating production software architecture blueprints
        </p>

        {/* Success Alert */}
        {success && (
          <div style={{
            display: 'flex',
            alignItems: 'center',
            gap: '0.5rem',
            padding: '0.85rem 1rem',
            background: 'var(--success-bg)',
            border: '1px solid rgba(16, 185, 129, 0.35)',
            borderRadius: 'var(--radius-md)',
            color: 'var(--success)',
            fontSize: '0.85rem',
            marginBottom: '1.25rem'
          }}>
            <CheckCircle2 size={16} />
            <span>{success}</span>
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

        <form onSubmit={handleSignup} noValidate>
          <div className="form-group">
            <label>Full Name</label>
            <input 
              type="text" 
              placeholder="e.g. Alex Morgan"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required 
              autoFocus
            />
          </div>

          <div className="form-group">
            <label>Work Email</label>
            <input 
              type="email" 
              placeholder="alex@company.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required 
            />
          </div>

          <div className="form-group" style={{ position: 'relative' }}>
            <label>Password</label>
            <div style={{ position: 'relative' }}>
              <input 
                type={showPassword ? 'text' : 'password'} 
                placeholder="At least 8 characters"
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
              >
                {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
              </button>
            </div>

            {/* Password Strength Indicator */}
            {password && (
              <div style={{ marginTop: '0.5rem' }}>
                <div style={{
                  height: '4px',
                  width: '100%',
                  background: 'rgba(255,255,255,0.08)',
                  borderRadius: 'var(--radius-pill)',
                  overflow: 'hidden'
                }}>
                  <div style={{
                    height: '100%',
                    width: `${strength.score}%`,
                    background: strength.color,
                    transition: 'width 0.3s ease, background 0.3s ease'
                  }}></div>
                </div>
                <div className="flex-between mt-2" style={{ fontSize: '0.75rem' }}>
                  <span className="text-muted">Password Strength</span>
                  <span style={{ color: strength.color, fontWeight: 700 }}>{strength.label}</span>
                </div>
              </div>
            )}
          </div>

          <div className="form-group" style={{ position: 'relative' }}>
            <label>Confirm Password</label>
            <div style={{ position: 'relative' }}>
              <input 
                type={showConfirmPassword ? 'text' : 'password'} 
                placeholder="Repeat your password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required 
                style={{ 
                  paddingRight: '2.5rem',
                  borderColor: (!passwordsMatch && confirmPassword) ? 'var(--error)' : 'var(--border-subtle)'
                }}
              />
              <button 
                type="button" 
                onClick={() => setShowConfirmPassword(!showConfirmPassword)}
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
              >
                {showConfirmPassword ? <EyeOff size={16} /> : <Eye size={16} />}
              </button>
            </div>
            {!passwordsMatch && confirmPassword && (
              <p style={{ color: 'var(--error)', fontSize: '0.75rem', marginTop: '0.35rem' }}>
                Passwords do not match
              </p>
            )}
          </div>

          <div style={{ marginBottom: '1.5rem', fontSize: '0.85rem' }}>
            <label style={{ display: 'flex', alignItems: 'flex-start', gap: '0.5rem', cursor: 'pointer', color: 'var(--text-secondary)' }}>
              <input 
                type="checkbox" 
                checked={agreedToTerms} 
                onChange={(e) => setAgreedToTerms(e.target.checked)}
                style={{ width: '16px', height: '16px', marginTop: '2px', accentColor: 'var(--accent-primary)', cursor: 'pointer' }}
              />
              <span>I agree to the Terms of Service, Privacy Policy, and automated specification analysis terms.</span>
            </label>
          </div>

          <button 
            type="submit" 
            className="btn-primary full-width" 
            disabled={loading || !passwordsMatch}
            style={{ height: '46px', fontSize: '0.975rem', fontWeight: 600 }}
          >
            {loading ? (
              <>
                <Loader2 className="spin" size={18} />
                <span>Creating Account...</span>
              </>
            ) : (
              <>
                <span>Create Architecture Account</span>
                <ArrowRight size={16} />
              </>
            )}
          </button>
        </form>

        <p className="text-xs text-secondary mt-6" style={{ textAlign: 'center' }}>
          Already registered?{' '}
          <Link to="/login" style={{ color: 'var(--accent-primary)', fontWeight: 600 }}>Log in here</Link>
        </p>
      </div>
    </div>
  );
}
